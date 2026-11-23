package cl.therionlabs.espacios.ui.calendario


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DiaCalendario(val fecha: LocalDate, val reservas: List<SolicitudDetalle>)

data class CalendarioUiState(
    val inicioSemana: LocalDate,
    val dias: List<DiaCalendario> = emptyList(),
) {
    val finSemana: LocalDate get() = inicioSemana.plusDays(5)
}

internal val ESTADOS_VISIBLES = setOf(
    EstadoSolicitud.PENDIENTE,
    EstadoSolicitud.CONFIRMADA,
    EstadoSolicitud.EN_USO,
    EstadoSolicitud.EN_CONFLICTO,
    EstadoSolicitud.CANCELACION_SOLICITADA,
)

fun lunesDe(fecha: LocalDate): LocalDate =
    fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

class CalendarioViewModel(
    private val repo: GestionSolicitudesRepository,
    private val relatorId: Long? = null,
): ViewModel() {

    private val inicioSemana = MutableStateFlow(lunesDe(LocalDate.now()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<CalendarioUiState> = inicioSemana
        .flatMapLatest { lunes ->
            repo.observarTodas().map { lista -> armarSemana(lunes, lista) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarioUiState(lunesDe(
            LocalDate.now())))

    fun semanaAnterior() = inicioSemana.update { it.minusWeeks(1) }

    fun semanaSiguiente() = inicioSemana.update { it.plusWeeks(1) }

    fun irAHoy() {
        inicioSemana.value = lunesDe(LocalDate.now())
    }

    private fun armarSemana(lunes: LocalDate, lista: List<SolicitudDetalle>): CalendarioUiState {
        val visibles = lista.filter {
            it.solicitud.estado in ESTADOS_VISIBLES && (relatorId == null || it.solicitud.relatorId == relatorId)
        }
        val dias = (0L..5L).map { i ->
            val fecha = lunes.plusDays(i)
            DiaCalendario(fecha, visibles.filter { it.solicitud.fecha == fecha.toString()})
        }
        return CalendarioUiState(lunes, dias)
    }

    companion object{
        fun factory(repo: GestionSolicitudesRepository, relatorId: Long? = null) = viewModelFactory {
            initializer { CalendarioViewModel(repo,relatorId) }
        }
    }
}