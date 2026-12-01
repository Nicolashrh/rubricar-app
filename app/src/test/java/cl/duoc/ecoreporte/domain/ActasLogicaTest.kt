package cl.duoc.ecoreporte.domain

import cl.duoc.ecoreporte.data.remote.Acta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActasLogicaTest {

    @Test
    fun parsearIdActa_aceptaUnNumeroPositivo() {
        assertEquals(15L, parsearIdActa("15"))
    }

    @Test
    fun parsearIdActa_ignoraEspaciosAlrededor() {
        assertEquals(7L, parsearIdActa(" 7 "))
    }

    @Test
    fun parsearIdActa_rechazaCeroNegativosTextoYVacio() {
        assertNull(parsearIdActa("0"))
        assertNull(parsearIdActa("-3"))
        assertNull(parsearIdActa("abc"))
        assertNull(parsearIdActa(""))
    }

    @Test
    fun parsearNota_aceptaPuntoYComaDecimal() {
        assertEquals(5.5, parsearNota("5.5")!!, 0.0001)
        assertEquals(5.5, parsearNota("5,5")!!, 0.0001)
    }

    @Test
    fun parsearNota_aceptaLosLimitesDeLaEscala() {
        assertEquals(1.0, parsearNota("1.0")!!, 0.0001)
        assertEquals(7.0, parsearNota("7")!!, 0.0001)
    }

    @Test
    fun parsearNota_rechazaFueraDeRangoYTexto() {
        assertNull(parsearNota("0.9"))
        assertNull(parsearNota("7.1"))
        assertNull(parsearNota("abc"))
        assertNull(parsearNota(""))
    }

    @Test
    fun resumen_incluyeFolioEvaluadoYNota() {
        val acta = Acta(1, "ACTA-1", "Cap. Morales", "Instructor", "Individual", "Alumno Pérez", 6.2, "26/11/2026")
        val texto = acta.resumen()
        assertTrue(texto.contains("ACTA-1"))
        assertTrue(texto.contains("Alumno Pérez"))
        assertTrue(texto.contains("6.2"))
    }

    @Test
    fun resumen_muestraGuionSiElIdAunNoExiste() {
        val acta = Acta(null, "ACTA-1", "Cap. Morales", "Instructor", "Individual", "Alumno", 6.2, "26/11/2026")
        assertTrue(acta.resumen().startsWith("ID: -"))
    }
}
