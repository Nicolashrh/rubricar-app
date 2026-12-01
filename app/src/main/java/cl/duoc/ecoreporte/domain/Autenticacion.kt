package cl.duoc.ecoreporte.domain

import java.security.MessageDigest

/**
 * Lógica pura de autenticación: no depende de Android ni de Room,
 * por eso se puede probar con JUnit en el computador.
 */

/** La clave nunca se guarda en texto plano: se almacena su huella SHA-256. */
fun hashClave(clave: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(clave.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

/** Resultados posibles de registrarse o iniciar sesión. La UI solo decide qué mensaje mostrar. */
sealed interface ResultadoAuth {
    data class Exito(val nombre: String, val rol: String) : ResultadoAuth
    data object RutYaRegistrado : ResultadoAuth
    data object UsuarioNoExiste : ResultadoAuth
    data object ClaveIncorrecta : ResultadoAuth
    data object RolNoAutorizado : ResultadoAuth
}
