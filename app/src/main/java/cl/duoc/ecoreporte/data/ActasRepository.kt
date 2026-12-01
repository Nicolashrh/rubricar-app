package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.data.remote.Acta
import cl.duoc.ecoreporte.data.remote.ActasApi
import cl.duoc.ecoreporte.data.remote.ActasClient
import retrofit2.HttpException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Única puerta de entrada al microservicio de actas.
 * Devuelve Result: o trae el dato, o trae el error. La UI nunca recibe excepciones.
 */
class ActasRepository(
    private val api: ActasApi = ActasClient.api
) {
    suspend fun crearActa(acta: Acta): Result<Acta> = llamar { api.crear(acta) }

    suspend fun listarActas(): Result<List<Acta>> = llamar { api.listar() }

    suspend fun consultarActa(id: Long): Result<Acta> = llamar { api.obtener(id) }

    /** Actualiza solo la nota: primero lee el acta (GET) y luego la reemplaza (PUT) con la nota nueva. */
    suspend fun actualizarNota(id: Long, nota: Double): Result<Acta> = llamar {
        val actual = api.obtener(id)
        api.actualizar(id, actual.copy(nota = nota))
    }

    suspend fun eliminarActa(id: Long): Result<Unit> = llamar {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> =
        try {
            Result.success(bloque())
        } catch (e: CancellationException) {
            throw e // si la pantalla se cierra, la corrutina debe cancelarse, no tratarse como error
        } catch (e: Exception) {
            Result.failure(e)
        }
}
