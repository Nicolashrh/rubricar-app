package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.data.remote.Acta
import cl.duoc.ecoreporte.data.remote.ActasApi
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Microservicio falso en memoria: imita las respuestas de Spring Boot (404, 409)
 * para probar el repositorio SIN servidor ni internet. Solo existe en test/.
 */
class FakeActasApi : ActasApi {
    val actas = mutableMapOf<Long, Acta>()
    private var siguienteId = 1L
    var excepcion: Exception? = null

    private fun http(codigo: Int) = HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    override suspend fun listar(): List<Acta> {
        excepcion?.let { throw it }
        return actas.values.toList()
    }

    override suspend fun obtener(id: Long): Acta {
        excepcion?.let { throw it }
        return actas[id] ?: throw http(404)
    }

    override suspend fun crear(acta: Acta): Acta {
        excepcion?.let { throw it }
        if (actas.values.any { it.folio == acta.folio }) throw http(409)
        val guardada = acta.copy(id = siguienteId++)
        actas[guardada.id!!] = guardada
        return guardada
    }

    override suspend fun actualizar(id: Long, acta: Acta): Acta {
        excepcion?.let { throw it }
        if (id !in actas) throw http(404)
        val actualizada = acta.copy(id = id)
        actas[id] = actualizada
        return actualizada
    }

    override suspend fun eliminar(id: Long): Response<Unit> {
        excepcion?.let { throw it }
        return if (actas.remove(id) != null) Response.success(Unit)
        else Response.error(404, "".toResponseBody(null))
    }
}

class ActasRepositoryTest {

    private fun acta(folio: String = "ACTA-1", nota: Double = 5.0) =
        Acta(null, folio, "Cap. Morales", "Instructor", "Individual", "Alumno Pérez", nota, "26/11/2026 10:00:00")

    @Test
    fun crearActa_devuelveElActaConIdAsignado() = runBlocking {
        val repo = ActasRepository(FakeActasApi())
        val resultado = repo.crearActa(acta())

        assertTrue(resultado.isSuccess)
        assertNotNull(resultado.getOrNull()!!.id)
    }

    @Test
    fun crearActa_conFolioRepetidoFallaConHttp409() = runBlocking {
        val repo = ActasRepository(FakeActasApi())
        repo.crearActa(acta("ACTA-1"))
        val resultado = repo.crearActa(acta("ACTA-1"))

        assertTrue(resultado.isFailure)
        assertEquals(409, (resultado.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun listarActas_devuelveTodasLasGuardadas() = runBlocking {
        val repo = ActasRepository(FakeActasApi())
        repo.crearActa(acta("ACTA-1"))
        repo.crearActa(acta("ACTA-2"))

        assertEquals(2, repo.listarActas().getOrNull()!!.size)
    }

    @Test
    fun consultarActa_inexistenteFallaConHttp404() = runBlocking {
        val resultado = ActasRepository(FakeActasApi()).consultarActa(99)

        assertTrue(resultado.isFailure)
        assertEquals(404, (resultado.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun actualizarNota_cambiaSoloLaNotaYConservaElResto() = runBlocking {
        val repo = ActasRepository(FakeActasApi())
        val creada = repo.crearActa(acta("ACTA-1", 5.0)).getOrNull()!!

        val actualizada = repo.actualizarNota(creada.id!!, 6.5).getOrNull()!!

        assertEquals(6.5, actualizada.nota, 0.0001)
        assertEquals("ACTA-1", actualizada.folio)
        assertEquals("Alumno Pérez", actualizada.evaluado)
    }

    @Test
    fun eliminarActa_existenteEsExitoYLuegoYaNoExiste() = runBlocking {
        val repo = ActasRepository(FakeActasApi())
        val id = repo.crearActa(acta()).getOrNull()!!.id!!

        assertTrue(repo.eliminarActa(id).isSuccess)
        assertTrue(repo.consultarActa(id).isFailure)
    }

    @Test
    fun eliminarActa_inexistenteFallaConHttp404() = runBlocking {
        val resultado = ActasRepository(FakeActasApi()).eliminarActa(42)

        assertTrue(resultado.isFailure)
        assertEquals(404, (resultado.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun sinConexion_devuelveFalloEnLugarDeLanzarExcepcion() = runBlocking {
        val api = FakeActasApi().apply { excepcion = IOException("sin red") }
        val resultado = ActasRepository(api).listarActas()

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull() is IOException)
    }
}
