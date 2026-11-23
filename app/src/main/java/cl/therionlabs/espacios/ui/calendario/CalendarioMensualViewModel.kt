package cl.therionlabs.espacios.ui.calendario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class CalendarioMensualUiState(
    val mes: YearMonth,
    val diaSeleccionado: LocalDate,
    val reservasPorDia: Map<LocalDate, List<SolicitudDetalle>> = emptyMap(),
) {
    val reservasDelDia: List<SolicitudDetalle> get() = reservasPorDia[diaSeleccionado].orEmpty()
}

// Agrupa por día las reservas visibles del mes, ordenadas por hora de inicio
fun agruparPorDia(mes: YearMonth, lista: List<SolicitudDetalle>): Map<LocalDate, List<SolicitudDetalle>> =
    lista
        .filter { it.solicitud.estado in ESTADOS_VISIBLES }
        .mapNotNull { detalle ->
            val fecha = runCatching { LocalDate.parse(detalle.solicitud.fecha) }.getOrNull()
            if (fecha != null && YearMonth.from(fecha) == mes) fecha to detalle else null
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, reservas) -> reservas.sortedBy { it.solicitud.moduloInicio } }

class CalendarioMensualViewModel(private val repo: GestionSolicitudesRepository) : ViewModel() {

    private val mes = MutableStateFlow(YearMonth.now())
    private val diaSeleccionado = MutableStateFlow(LocalDate.now())

    // Cada vez que cambia el mes se vuelven a pedir las solicitudes al backend
    @OptIn(ExperimentalCoroutinesApi::class)
    private val reservasDelMes = mes.flatMapLatest { m ->
        repo.observarTodas().map { lista -> agruparPorDia(m, lista) }
    }

    val estado: StateFlow<CalendarioMensualUiState> =
        combine(mes, diaSeleccionado, reservasDelMes) { m, dia, porDia ->
            CalendarioMensualUiState(m, dia, porDia)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CalendarioMensualUiState(YearMonth.now(), LocalDate.now()),
        )

    fun mesAnterior() = cambiarMes(mes.value.minusMonths(1))

    fun mesSiguiente() = cambiarMes(mes.value.plusMonths(1))

    fun irAHoy() {
        mes.value = YearMonth.now()
        diaSeleccionado.value = LocalDate.now()
    }

    fun seleccionarDia(fecha: LocalDate) {
        diaSeleccionado.value = fecha
    }

    // Al cambiar de mes se selecciona el día 1 (o hoy, si es el mes actual)
    private fun cambiarMes(nuevo: YearMonth) {
        mes.value = nuevo
        diaSeleccionado.value = if (nuevo == YearMonth.now()) LocalDate.now() else nuevo.atDay(1)
    }

    companion object {
        fun factory(repo: GestionSolicitudesRepository) = viewModelFactory {
            initializer { CalendarioMensualViewModel(repo) }
        }
    }
}