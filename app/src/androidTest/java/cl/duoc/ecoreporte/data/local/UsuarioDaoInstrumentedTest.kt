package cl.duoc.ecoreporte.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.ecoreporte.domain.hashClave
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de integración: SQLite real en emulador o dispositivo (BD temporal en memoria). */
@RunWith(AndroidJUnit4::class)
class UsuarioDaoInstrumentedTest {
    private lateinit var db: EcoDatabase
    private lateinit var dao: UsuarioDao

    @Before
    fun preparar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, EcoDatabase::class.java)
            .addCallback(CargaInicialUsuarios)
            .build()
        dao = db.usuarioDao()
    }

    @After
    fun cerrar() {
        db.close()
    }

    @Test
    fun hayDosUsuariosDeDemostracionPrecargados() = runBlocking {
        assertEquals(2, dao.contar())
    }

    @Test
    fun encuentraAlInstructorDeDemostracion() = runBlocking {
        val u = dao.buscarPorRut("111111111")
        assertEquals("Capitán Morales", u?.nombre)
        assertEquals("Instructor", u?.rol)
        assertEquals(hashClave("1234"), u?.claveHash)
    }

    @Test
    fun encuentraAlDocenteDeDemostracion() = runBlocking {
        assertEquals("Docente", dao.buscarPorRut("222222222")?.rol)
    }

    @Test
    fun insertaYLuegoEncuentraUnUsuarioNuevo() = runBlocking {
        dao.insertar(UsuarioEntity("123456785", "Capitán Rojas", hashClave("abcd"), "Instructor"))
        assertEquals("Capitán Rojas", dao.buscarPorRut("123456785")?.nombre)
        assertEquals(3, dao.contar())
    }

    @Test
    fun rutInexistenteDevuelveNull() = runBlocking {
        assertNull(dao.buscarPorRut("999999999"))
    }

    @Test
    fun insertarUnRutRepetidoLanzaExcepcion() = runBlocking {
        try {
            dao.insertar(UsuarioEntity("111111111", "Intruso", hashClave("x"), "Instructor"))
            fail("Debía lanzar SQLiteConstraintException")
        } catch (e: SQLiteConstraintException) {
            assertEquals(2, dao.contar())
        }
    }
}
