package cl.duoc.ecoreporte.data.remote

/**
 * Modelo de un feriado. Gson convierte el JSON de la API en este objeto.
 * Solo declaramos los campos que usamos; Gson ignora el resto del JSON
 * (countryCode, global, counties, types...).
 */
data class Feriado(
    val date: String,       // formato "yyyy-MM-dd", por ejemplo "2026-12-08"
    val localName: String,  // nombre en español, por ejemplo "Inmaculada Concepción"
    val name: String        // nombre en inglés
)
