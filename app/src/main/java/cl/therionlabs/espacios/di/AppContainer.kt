package cl.therionlabs.espacios.di
import android.content.Context
import cl.therionlabs.espacios.data.local.AppDatabase
import cl.therionlabs.espacios.data.local.DatosSemilla
import cl.therionlabs.espacios.data.remote.RetrofitCliente
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.data.repository.UsuarioRepository
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository

class AppContainer(context: Context){

    private val db = AppDatabase.obtener(context)

    val usuarioRepository = UsuarioRepository(RetrofitCliente.usuariosApi)
    val solicitudRepository = SolicitudRepository(db)
    val relatorRepository = RelatorRepository(db, RetrofitCliente.reservasApi)
    val espacioRepository = EspacioRepository(RetrofitCliente.reservasApi)
    val gestionSolicitudesRepository = GestionSolicitudesRepository(RetrofitCliente.reservasApi)

    suspend fun  prepararDatos() = DatosSemilla.poblarSiVacia(db)
}