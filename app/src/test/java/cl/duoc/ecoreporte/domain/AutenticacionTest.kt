package cl.duoc.ecoreporte.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AutenticacionTest {

    @Test
    fun hashClave_esDeterministico() {
        assertEquals(hashClave("1234"), hashClave("1234"))
    }

    @Test
    fun hashClave_clavesDistintasDanHuellasDistintas() {
        assertNotEquals(hashClave("1234"), hashClave("1235"))
    }

    @Test
    fun hashClave_devuelveSha256Conocido() {
        // SHA-256 de "1234"
        assertEquals(
            "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4",
            hashClave("1234")
        )
    }

    @Test
    fun hashClave_tiene64CaracteresHexadecimales() {
        assertEquals(64, hashClave("cualquier clave").length)
    }
}
