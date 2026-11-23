package cl.therionlabs.espacios.di
import android.content.Context
import cl.therionlabs.espacios.data.local.AppDatabase
import cl.therionlabs.espacios.data.local.DatosSemilla
import cl.therionlabs.espacios.data.remote.RetrofitCliente
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.GestionUsuariosRepository
import cl.therionlabs.espacios.data.repository.UsuarioRepository
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.data.repository.FeriadoRepository

class AppContainer(context: Context){

    private val db = AppDatabase.obtener(context)

    val usuarioRepository = UsuarioRepository(RetrofitCliente.usuariosApi)

    val relatorRepository = RelatorRepository(RetrofitCliente.reservasApi)
    val espacioRepository = EspacioRepository(RetrofitCliente.reservasApi)
    val gestionSolicitudesRepository = GestionSolicitudesRepository(RetrofitCliente.reservasApi)
    val gestionUsuariosRepository = GestionUsuariosRepository(RetrofitCliente.usuariosApi)
    val feriadoRepository = FeriadoRepository(RetrofitCliente.feriadosApi)

    suspend fun  prepararDatos() = DatosSemilla.poblarSiVacia(db)
}