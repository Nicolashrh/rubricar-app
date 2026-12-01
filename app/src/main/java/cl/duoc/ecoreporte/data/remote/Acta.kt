package cl.duoc.ecoreporte.data.remote

/**
 * Modelo de un acta. Gson lo convierte desde/hacia el JSON del microservicio.
 * Los nombres de los campos deben coincidir con los de la entidad Acta de Spring Boot.
 * El id es null al crear (lo asigna la base de datos del microservicio).
 */
data class Acta(
    val id: Long? = null,
    val folio: String,
    val evaluador: String,
    val rol: String,
    val modalidad: String,
    val evaluado: String,
    val nota: Double,
    val fecha: String
)
