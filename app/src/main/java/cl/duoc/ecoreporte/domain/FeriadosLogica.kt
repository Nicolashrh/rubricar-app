package cl.duoc.ecoreporte.domain

import cl.duoc.ecoreporte.data.remote.Feriado

/*
 * Funciones puras (sin Android ni internet): reciben datos y devuelven un resultado.
 * Por eso son fáciles de probar con pruebas unitarias.
 *
 * Las fechas están en formato ISO "yyyy-MM-dd". En ese formato, comparar los textos
 * equivale a comparar las fechas ("2026-12-08" > "2026-11-17"), así no necesitamos
 * java.time, que en minSdk 24 requeriría configuración extra.
 */

/** Devuelve el feriado que cae exactamente en la fecha [hoy], o null si no hay. */
fun buscarFeriadoDeHoy(feriados: List<Feriado>, hoy: String): Feriado? =
    feriados.firstOrNull { it.date == hoy }

/** Devuelve el primer feriado posterior a [hoy], o null si no quedan. */
fun buscarProximoFeriado(feriados: List<Feriado>, hoy: String): Feriado? =
    feriados.filter { it.date > hoy }.minByOrNull { it.date }

/** Convierte "2026-12-08" en "08/12/2026". Si el formato no es el esperado, lo deja igual. */
fun formatearFecha(iso: String): String {
    val partes = iso.split("-")
    return if (partes.size == 3) "${partes[2]}/${partes[1]}/${partes[0]}" else iso
}
