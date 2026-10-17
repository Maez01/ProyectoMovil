package cl.therionlabs.espacios.di
import android.content.Context
import cl.therionlabs.espacios.data.local.AppDatabase
import cl.therionlabs.espacios.data.local.DatosSemilla
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.data.repository.UsuarioRepository

class AppContainer(context: Context){

    private val db = AppDatabase.obtener(context)

    val usuarioRepository = UsuarioRepository(db.usuarioDao())
    val solicitudRepository = SolicitudRepository(db)
    val relatorRepository = RelatorRepository(db)

    suspend fun  prepararDatos() = DatosSemilla.poblarSiVacia(db)
}