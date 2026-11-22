package cl.therionlabs.espacios.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.domain.DetectorConflictos
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class ResumenAdmin(
    val pendientes: Int = 0,
    val enConflicto: Int = 0,
    val noUtilizadas: Int = 0,
    val reservasHoy: Int = 0,
    val porRevisar: List<SolicitudDetalle> = emptyList(),
)

class AdminViewModel(repo: GestionSolicitudesRepository) : ViewModel() {

    val resumen: StateFlow<ResumenAdmin> = repo.observarTodas()
        .map { lista -> calcularResumen(lista, LocalDate.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenAdmin())

    private fun calcularResumen(lista: List<SolicitudDetalle>, hoy: LocalDate): ResumenAdmin{
        val pendientes = lista.filter { it.solicitud.estado == EstadoSolicitud.PENDIENTE }
        val coincidencias = DetectorConflictos.contarCoincidencias(pendientes.map {it.solicitud})
        val pendientesQueChocan = coincidencias.count {it.value > 0}
        val marcadasEnConflicto = lista.count {it.solicitud.estado == EstadoSolicitud.EN_CONFLICTO }

        return ResumenAdmin(
            pendientes = pendientes.size,
            enConflicto = pendientesQueChocan + marcadasEnConflicto,
            noUtilizadas = lista.count {it.solicitud.estado == EstadoSolicitud.NO_UTILIZADA},
            reservasHoy = lista.count {it.solicitud.fecha == hoy.toString() && it.solicitud.estado.ocupaEspacio },
            porRevisar = pendientes.take(3),
        )
    }

    companion object {
        fun factory(repo: GestionSolicitudesRepository) = viewModelFactory {
            initializer { AdminViewModel(repo) }
        }
    }
}