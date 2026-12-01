package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.domain.ResultadoAuth
import cl.duoc.ecoreporte.domain.hashClave
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AuthRepositoryTest {

    @Test
    fun registrar_guardaElUsuarioYDevuelveExito() = runBlocking {
        // Arrange
        val dao = FakeUsuarioDao()
        val repo = AuthRepository(dao)
        // Act
        val resultado = repo.registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        // Assert
        assertEquals(ResultadoAuth.Exito("Capitán Rojas", "Instructor"), resultado)
        assertEquals(1, dao.contar())
    }

    @Test
    fun registrar_noGuardaLaClaveEnTextoPlano() = runBlocking {
        val dao = FakeUsuarioDao()
        AuthRepository(dao).registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        val guardado = dao.usuarios["123456785"]!!
        assertNotEquals("abcd", guardado.claveHash)
        assertEquals(hashClave("abcd"), guardado.claveHash)
    }

    @Test
    fun registrar_rechazaUnRutQueYaExiste() = runBlocking {
        val repo = AuthRepository(FakeUsuarioDao())
        repo.registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        val resultado = repo.registrar("123456785", "Otro Nombre", "9999", "Docente")
        assertEquals(ResultadoAuth.RutYaRegistrado, resultado)
    }

    @Test
    fun iniciarSesion_conCredencialesCorrectasDevuelveExito() = runBlocking {
        val repo = AuthRepository(FakeUsuarioDao())
        repo.registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        val resultado = repo.iniciarSesion("123456785", "abcd", "Instructor")
        assertEquals(ResultadoAuth.Exito("Capitán Rojas", "Instructor"), resultado)
    }

    @Test
    fun iniciarSesion_conClaveIncorrecta() = runBlocking {
        val repo = AuthRepository(FakeUsuarioDao())
        repo.registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        assertEquals(ResultadoAuth.ClaveIncorrecta, repo.iniciarSesion("123456785", "xxxx", "Instructor"))
    }

    @Test
    fun iniciarSesion_conRolDistintoAlRegistrado() = runBlocking {
        val repo = AuthRepository(FakeUsuarioDao())
        repo.registrar("123456785", "Capitán Rojas", "abcd", "Instructor")
        assertEquals(ResultadoAuth.RolNoAutorizado, repo.iniciarSesion("123456785", "abcd", "Docente"))
    }

    @Test
    fun iniciarSesion_conRutInexistente() = runBlocking {
        val repo = AuthRepository(FakeUsuarioDao())
        assertEquals(ResultadoAuth.UsuarioNoExiste, repo.iniciarSesion("999999999", "abcd", "Instructor"))
    }
}
