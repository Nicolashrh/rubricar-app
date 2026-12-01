package cl.duoc.ecoreporte.domain

import cl.duoc.ecoreporte.data.remote.Feriado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FeriadosLogicaTest {

    private val feriados = listOf(
        Feriado("2026-01-01", "Año Nuevo", "New Year's Day"),
        Feriado("2026-12-25", "Navidad", "Christmas Day"),
        Feriado("2026-12-08", "Inmaculada Concepción", "Immaculate Conception")
    )

    @Test
    fun buscarFeriadoDeHoy_devuelveElFeriadoCuandoLaFechaCoincide() {
        val resultado = buscarFeriadoDeHoy(feriados, "2026-12-25")
        assertNotNull(resultado)
        assertEquals("Navidad", resultado!!.localName)
    }

    @Test
    fun buscarFeriadoDeHoy_devuelveNullSiNoEsFeriado() {
        assertNull(buscarFeriadoDeHoy(feriados, "2026-11-17"))
    }

    @Test
    fun buscarProximoFeriado_devuelveElMasCercanoAunqueLaListaVengaDesordenada() {
        val resultado = buscarProximoFeriado(feriados, "2026-11-17")
        assertEquals("2026-12-08", resultado!!.date)
    }

    @Test
    fun buscarProximoFeriado_noIncluyeElDiaDeHoy() {
        val resultado = buscarProximoFeriado(feriados, "2026-12-08")
        assertEquals("2026-12-25", resultado!!.date)
    }

    @Test
    fun buscarProximoFeriado_devuelveNullSiNoQuedanFeriados() {
        assertNull(buscarProximoFeriado(feriados, "2026-12-25"))
    }

    @Test
    fun formatearFecha_convierteDeIsoADiaMesAnio() {
        assertEquals("08/12/2026", formatearFecha("2026-12-08"))
    }

    @Test
    fun formatearFecha_dejaIgualUnFormatoInesperado() {
        assertEquals("texto", formatearFecha("texto"))
    }
}
