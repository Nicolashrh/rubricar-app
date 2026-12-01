package cl.duoc.ecoreporte.domain

import cl.duoc.ecoreporte.data.remote.Acta

/** Convierte el texto del campo ID en un número válido (> 0). Devuelve null si no sirve. */
fun parsearIdActa(texto: String): Long? =
    texto.trim().toLongOrNull()?.takeIf { it > 0 }

/** Convierte el texto de la nota (acepta coma o punto) y exige la escala chilena 1.0 a 7.0. */
fun parsearNota(texto: String): Double? =
    texto.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 1.0..7.0 }

/** Resumen legible de un acta para mostrar en pantalla. */
fun Acta.resumen(): String =
    "ID: ${id ?: "-"}\nFolio: $folio\nEvaluado: $evaluado\nNota: $nota\nFecha: $fecha"
