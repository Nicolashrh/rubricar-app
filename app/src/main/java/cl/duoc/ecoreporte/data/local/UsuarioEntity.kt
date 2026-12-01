package cl.duoc.ecoreporte.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Fila de la tabla "usuarios" en SQLite. El RUT (sin puntos ni guion) es la clave primaria. */
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val rut: String,
    val nombre: String,
    val claveHash: String,
    val rol: String
)
