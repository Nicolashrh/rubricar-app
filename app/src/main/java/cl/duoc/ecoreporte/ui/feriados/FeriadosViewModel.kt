package cl.duoc.ecoreporte.ui.feriados

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.ecoreporte.data.FeriadosRepository
import cl.duoc.ecoreporte.data.remote.Feriado
import cl.duoc.ecoreporte.domain.buscarFeriadoDeHoy
import cl.duoc.ecoreporte.domain.buscarProximoFeriado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Los 3 estados posibles de la pantalla. La UI solo dibuja según cuál esté activo. */
sealed interface FeriadosUiState {
    data object Cargando : FeriadosUiState
    data class Exito(val deHoy: Feriado?, val proximo: Feriado?) : FeriadosUiState
    data class Error(val mensaje: String) : FeriadosUiState
}

/**
 * El ViewModel guarda el estado y sobrevive a rotaciones de pantalla.
 * La UI observa [estado]; cuando cambia, Compose redibuja solo.
 */
class FeriadosViewModel(
    private val repositorio: FeriadosRepository = FeriadosRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<FeriadosUiState>(FeriadosUiState.Cargando)
    val estado: StateFlow<FeriadosUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar(hoy: String = fechaDeHoy()) {
        _estado.value = FeriadosUiState.Cargando
        val anio = hoy.take(4).toInt()

        viewModelScope.launch {
            repositorio.obtenerFeriadosChile(anio)
                .onSuccess { lista ->
                    _estado.value = FeriadosUiState.Exito(
                        deHoy = buscarFeriadoDeHoy(lista, hoy),
                        proximo = buscarProximoFeriado(lista, hoy)
                    )
                }
                .onFailure { error ->
                    _estado.value = FeriadosUiState.Error(mensajeDeError(error))
                }
        }
    }

    private fun fechaDeHoy(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // Mensajes distintos según el tipo de fallo, para que el usuario sepa qué ocurrió.
    private fun mensajeDeError(error: Throwable): String = when (error) {
        is IOException -> "Sin conexión a internet. Revise su red."
        is HttpException -> "El servicio de feriados respondió con error ${error.code()}."
        else -> "No se pudieron obtener los feriados."
    }
}
