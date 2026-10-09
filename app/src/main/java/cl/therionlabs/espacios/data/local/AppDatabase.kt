package cl.therionlabs.espacios.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cl.therionlabs.espacios.data.local.dao.EspacioDao
import cl.therionlabs.espacios.data.local.dao.SolicitudDao
import cl.therionlabs.espacios.data.local.dao.UsuarioDao
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity

@Database(
    entities = [UsuarioEntity::class, EspacioEntity::class, SolicitudEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun espacioDao(): EspacioDao
    abstract fun solicitudDao(): SolicitudDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "therionlabs_espacios.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}

