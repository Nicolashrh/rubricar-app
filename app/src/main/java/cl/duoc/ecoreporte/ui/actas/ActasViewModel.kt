package cl.duoc.ecoreporte.ui.actas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.ecoreporte.data.ActasRepository
import cl.duoc.ecoreporte.data.remote.Acta
import cl.duoc.ecoreporte.domain.resumen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** Estados de la tarjeta de actas. La UI solo dibuja según cuál esté activo. */
sealed interface ActasUiState {
    data object Inactivo : ActasUiState
    data object Cargando : ActasUiState
    data class Exito(val titulo: String, val detalle: String) : ActasUiState
    data class Lista(val actas: List<Acta>) : ActasUiState
    data class Error(val mensaje: String) : ActasUiState
}

/**
 * MVVM: el ViewModel guarda el estado y habla con el repositorio.
 * La pantalla observa [estado] y se redibuja sola cuando cambia.
 */
class ActasViewModel(
    private val repositorio: ActasRepository = ActasRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<ActasUiState>(ActasUiState.Inactivo)
    val estado: StateFlow<ActasUiState> = _estado.asStateFlow()

    // Acta emitida cuyo envío al microservicio falló (por ejemplo, servidor apagado). Permite reintentar.
    private val _pendiente = MutableStateFlow<Acta?>(null)
    val pendiente: StateFlow<Acta?> = _pendiente.asStateFlow()

    /** POST: persiste el acta en el microservicio. Se llama al emitir el acta en la rúbrica. */
    fun enviar(acta: Acta) {
        _estado.value = ActasUiState.Cargando
        viewModelScope.launch {
            repositorio.crearActa(acta)
                .onSuccess {
                    _pendiente.value = null
                    _estado.value = ActasUiState.Exito("Acta guardada en el microservicio (POST)", it.resumen())
                }
                .onFailure {
                    _pendiente.value = acta
                    _estado.value = ActasUiState.Error(mensajeDeError(it))
                }
        }
    }

    fun listar() = ejecutar {
        repositorio.listarActas().fold(
            onSuccess = { ActasUiState.Lista(it) },
            onFailure = { ActasUiState.Error(mensajeDeError(it)) }
        )
    }

    fun consultar(id: Long) = ejecutar {
        repositorio.consultarActa(id).fold(
            onSuccess = { ActasUiState.Exito("Acta encontrada (GET)", it.resumen()) },
            onFailure = { ActasUiState.Error(mensajeDeError(it)) }
        )
    }

    fun actualizarNota(id: Long, nota: Double) = ejecutar {
        repositorio.actualizarNota(id, nota).fold(
            onSuccess = { ActasUiState.Exito("Nota actualizada (PUT)", it.resumen()) },
            onFailure = { ActasUiState.Error(mensajeDeError(it)) }
        )
    }

    fun eliminar(id: Long) = ejecutar {
        repositorio.eliminarActa(id).fold(
            onSuccess = { ActasUiState.Exito("Acta eliminada (DELETE)", "El microservicio eliminó el acta $id.") },
            onFailure = { ActasUiState.Error(mensajeDeError(it)) }
        )
    }

    private fun ejecutar(bloque: suspend () -> ActasUiState) {
        _estado.value = ActasUiState.Cargando
        viewModelScope.launch { _estado.value = bloque() }
    }

    // Mensajes distintos según el tipo de fallo, para que el usuario sepa qué ocurrió.
    private fun mensajeDeError(error: Throwable): String = when {
        error is IOException -> "No se pudo conectar al microservicio. ¿Está encendido?"
        error is HttpException && error.code() == 404 -> "No se encontró el acta solicitada (404)."
        error is HttpException && error.code() == 409 -> "Ya existe un acta con ese folio (409)."
        error is HttpException && error.code() == 400 -> "El microservicio rechazó los datos (400)."
        error is HttpException -> "El microservicio respondió con error ${error.code()}."
        else -> "Ocurrió un error inesperado."
    }
}
