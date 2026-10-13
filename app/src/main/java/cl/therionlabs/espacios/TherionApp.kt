package cl.therionlabs.espacios

import android.app.Application
import cl.therionlabs.espacios.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TherionApp: Application() {
    lateinit var container: AppContainer
    private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        scope.launch { container.prepararDatos() }
    }
}