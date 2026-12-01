package cl.duoc.ecoreporte.data

import cl.duoc.ecoreporte.data.local.UsuarioDao
import cl.duoc.ecoreporte.data.local.UsuarioEntity

/** DAO falso en memoria. Solo existe en test/, nunca en la aplicación. */
class FakeUsuarioDao : UsuarioDao {
    val usuarios = mutableMapOf<String, UsuarioEntity>()
    var consultas = 0

    override suspend fun insertar(usuario: UsuarioEntity) {
        usuarios[usuario.rut] = usuario
    }

    override suspend fun buscarPorRut(rut: String): UsuarioEntity? {
        consultas++
        return usuarios[rut]
    }

    override suspend fun contar(): Int = usuarios.size
}
