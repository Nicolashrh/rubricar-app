package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.data.local.UsuarioDao
import cl.duoc.ecoreporte.data.local.UsuarioEntity
import cl.duoc.ecoreporte.domain.ResultadoAuth
import cl.duoc.ecoreporte.domain.hashClave

/**
 * Reglas de registro e inicio de sesión sobre Room.
 * Recibe el DAO por constructor para poder probarlo con un DAO falso (sin Android).
 */
class AuthRepository(private val dao: UsuarioDao) {

    suspend fun registrar(rut: String, nombre: String, clave: String, rol: String): ResultadoAuth {
        if (dao.buscarPorRut(rut) != null) return ResultadoAuth.RutYaRegistrado
        dao.insertar(UsuarioEntity(rut, nombre, hashClave(clave), rol))
        return ResultadoAuth.Exito(nombre, rol)
    }

    suspend fun iniciarSesion(rut: String, clave: String, rolSeleccionado: String): ResultadoAuth {
        val usuario = dao.buscarPorRut(rut) ?: return ResultadoAuth.UsuarioNoExiste
        if (usuario.claveHash != hashClave(clave)) return ResultadoAuth.ClaveIncorrecta
        if (usuario.rol != rolSeleccionado) return ResultadoAuth.RolNoAutorizado
        return ResultadoAuth.Exito(usuario.nombre, usuario.rol)
    }
}
