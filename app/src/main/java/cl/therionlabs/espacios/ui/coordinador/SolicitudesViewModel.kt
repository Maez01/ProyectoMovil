package cl.therionlabs.espacios.ui.coordinador

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.DetectorConflictos
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SolicitudesViewModel(
    private val repo: SolicitudRepository,
    private val gestorId: Long,
) : ViewModel() {

    // ---------- Estado ----------

    // Chip seleccionado
    private val _filtro = MutableStateFlow(EstadoSolicitud.PENDIENTE)
    val filtro: StateFlow<EstadoSolicitud> = _filtro.asStateFlow()

    // Lista que se vuelve a consultar cada vez que cambia el filtro
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<SolicitudItem>> = _filtro
        .flatMapLatest { estado -> observarItems(estado) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Diálogo de rechazo (null = cerrado)
    private val _rechazo = MutableStateFlow<RechazoUiState?>(null)
    val rechazo: StateFlow<RechazoUiState?> = _rechazo.asStateFlow()

    // Aviso de conflicto después de confirmar (null = cerrado)
    private val _conflicto = MutableStateFlow<ConflictoUiState?>(null)
    val conflicto: StateFlow<ConflictoUiState?> = _conflicto.asStateFlow()

    // Mensaje corto que la pantalla muestra como Toast
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private fun observarItems(estado: EstadoSolicitud): Flow<List<SolicitudItem>> =
        when (estado) {
            EstadoSolicitud.PENDIENTE ->
                repo.observarPendientesConCoincidencias()
                    .map { lista -> lista.map { (detalle, n) -> SolicitudItem(detalle, n) } }

            // En conflicto: además se revisa si el espacio ya quedó libre (p. ej. el relator canceló)
            EstadoSolicitud.EN_CONFLICTO ->
                combine(repo.observarPorEstado(estado), repo.observarTodas()) { enConflicto, todas ->
                    val reservas = todas.map { it.solicitud }
                    enConflicto.map { detalle ->
                        SolicitudItem(
                            detalle = detalle,
                            superpuestas = 0,
                            espacioLibre = !DetectorConflictos.existeTope(detalle.solicitud, reservas),
                        )
                    }
                }

            else ->
                repo.observarPorEstado(estado)
                    .map { lista -> lista.map { SolicitudItem(it, 0) } }
        }

    // ---------- Acciones ----------

    fun cambiarFiltro(estado: EstadoSolicitud) {
        _filtro.value = estado
    }

    fun confirmar(item: SolicitudItem) {
        viewModelScope.launch {
            val r = try {
                repo.confirmar(item.detalle.solicitud.id, gestorId)
            } catch (e: Exception) {
                Log.e("SolicitudesVM", "Error al confirmar", e)
                Resultado.Error("Error al confirmar: ${e.message}")
            }
            when (r) {
                is Resultado.Exito -> {
                    if (r.enConflicto.isEmpty()) {
                        _mensaje.value = "Solicitud confirmada"
                    } else {
                        _conflicto.value = ConflictoUiState(item, r.enConflicto)
                    }
                }
                is Resultado.Error -> _mensaje.value = r.mensaje
            }
        }
    }

    // rechazar = true -> se rechazan; false -> quedan marcadas "En conflicto"
    fun resolverConflicto(rechazar: Boolean) {
        val actual = _conflicto.value ?: return
        _conflicto.value = null
        viewModelScope.launch {
            repo.resolverConflictos(actual.enConflicto, gestorId, rechazar)
            val n = actual.enConflicto.size
            _mensaje.value = if (rechazar) {
                "Confirmada. $n solicitud(es) rechazadas por tope de horario"
            } else {
                "Confirmada. $n solicitud(es) quedaron en espera"
            }
        }
    }

    fun abrirRechazo(item: SolicitudItem) {
        _rechazo.value = RechazoUiState(item)
    }

    // Al escribir se borra el error del motivo
    fun cambiarMotivo(texto: String) {
        _rechazo.update { it?.copy(motivo = texto, error = null) }
    }

    fun cancelarRechazo() {
        _rechazo.value = null
    }

    fun enviarRechazo() {
        val actual = _rechazo.value ?: return
        viewModelScope.launch {
            when (val r = repo.rechazar(actual.item.detalle.solicitud.id, gestorId, actual.motivo)) {
                is Resultado.Exito -> {
                    _rechazo.value = null
                    _mensaje.value = "Solicitud rechazada"
                }
                is Resultado.Error -> _mensaje.value = r.mensaje
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    companion object {
        fun factory(repo: SolicitudRepository, gestorId: Long) = viewModelFactory {
            initializer { SolicitudesViewModel(repo, gestorId) }
        }
    }
}
