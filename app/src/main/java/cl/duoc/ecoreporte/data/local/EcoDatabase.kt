package cl.duoc.ecoreporte.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.ecoreporte.domain.hashClave

@Database(entities = [UsuarioEntity::class], version = 1, exportSchema = false)
abstract class EcoDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
}

/**
 * Se ejecuta una sola vez, cuando SQLite crea el archivo de la base de datos.
 * Inserta los 2 usuarios de demostración (antes estaban escritos a mano en el login).
 */
object CargaInicialUsuarios : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        val usuarios = listOf(
            UsuarioEntity("111111111", "Capitán Morales", hashClave("1234"), "Instructor"),
            UsuarioEntity("222222222", "Docente Soto", hashClave("1234"), "Docente")
        )
        for (u in usuarios) {
            db.execSQL(
                "INSERT INTO usuarios (rut, nombre, claveHash, rol) VALUES (?, ?, ?, ?)",
                arrayOf(u.rut, u.nombre, u.claveHash, u.rol)
            )
        }
    }
}

/** Única instancia de la base de datos para toda la app (singleton). */
object BaseDeDatos {
    @Volatile
    private var instancia: EcoDatabase? = null

    fun obtener(context: Context): EcoDatabase =
        instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                EcoDatabase::class.java,
                "ecoreporte.db"
            )
                .addCallback(CargaInicialUsuarios)
                .build()
                .also { instancia = it }
        }
}
