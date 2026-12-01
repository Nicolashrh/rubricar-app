package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.data.remote.Feriado
import cl.duoc.ecoreporte.data.remote.FeriadosApi
import cl.duoc.ecoreporte.data.remote.RetrofitClient
import kotlin.coroutines.cancellation.CancellationException

/**
 * El repositorio es la única puerta de entrada a los datos.
 * La pantalla no sabe si vienen de internet, del microservicio o de Room.
 * Devuelve Result: o trae la lista, o trae el error, sin lanzar excepciones hacia la UI.
 */
class FeriadosRepository(
    private val api: FeriadosApi = RetrofitClient.feriadosApi
) {
    suspend fun obtenerFeriadosChile(anio: Int): Result<List<Feriado>> =
        try {
            Result.success(api.obtenerFeriados(anio, "CL"))
        } catch (e: CancellationException) {
            throw e // si la pantalla se cierra, la corrutina debe cancelarse, no tratarse como error
        } catch (e: Exception) {
            Result.failure(e)
        }
}
