package cl.therionlabs.espacios.ui.coordinador

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.domain.DetectorConflictos
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SolicitudesViewModel(
    private val repo: GestionSolicitudesRepository,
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

            // En espera: además se revisa si el espacio ya quedó libre (p. ej. se canceló la confirmada)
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

    // ---------- Confirmar y conflictos ----------

    fun cambiarFiltro(estado: EstadoSolicitud) {
        _filtro.value = estado
    }

    fun confirmar(item: SolicitudItem) {
        viewModelScope.launch {
            when (val r = repo.confirmar(item.detalle.solicitud.id)) {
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

    // rechazar = true -> se rechazan; false -> quedan "En espera"
    fun resolverConflicto(rechazar: Boolean) {
        val actual = _conflicto.value ?: return
        _conflicto.value = null
        viewModelScope.launch {
            val n = actual.enConflicto.size
            _mensaje.value = when (val r = repo.resolverConflictos(actual.confirmada.detalle.solicitud.id, rechazar)) {
                is Resultado.Exito ->
                    if (rechazar) "Confirmada. $n solicitud(es) rechazadas por tope de horario"
                    else "Confirmada. $n solicitud(es) quedaron en espera"
                is Resultado.Error -> r.mensaje
            }
        }
    }

    // ---------- Rechazo con motivo ----------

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
            when (val r = repo.rechazar(actual.item.detalle.solicitud.id, actual.motivo)) {
                is Resultado.Exito -> {
                    _rechazo.value = null
                    _mensaje.value = "Solicitud rechazada"
                }
                is Resultado.Error -> _mensaje.value = r.mensaje
            }
        }
    }

    // ---------- Cancelaciones pedidas por el relator ----------

    fun aprobarCancelacion(item: SolicitudItem) {
        viewModelScope.launch {
            _mensaje.value = when (val r = repo.aprobarCancelacion(item.detalle.solicitud.id)) {
                is Resultado.Exito -> "Cancelación aprobada: ${item.detalle.espacio.codigo} quedó libre"
                is Resultado.Error -> r.mensaje
            }
        }
    }

    fun rechazarCancelacion(item: SolicitudItem) {
        viewModelScope.launch {
            _mensaje.value = when (val r = repo.rechazarCancelacion(item.detalle.solicitud.id)) {
                is Resultado.Exito -> "Cancelación rechazada: la reserva sigue confirmada"
                is Resultado.Error -> r.mensaje
            }
        }
    }

    // ---------- Cancelar una reserva confirmada (emergencia) ----------

    // Diálogo de cancelación (null = cerrado). Mismo formato que el rechazo: solicitud + motivo
    private val _cancelacion = MutableStateFlow<RechazoUiState?>(null)
    val cancelacion: StateFlow<RechazoUiState?> = _cancelacion.asStateFlow()

    fun abrirCancelacion(item: SolicitudItem) {
        _cancelacion.value = RechazoUiState(item)
    }

    fun cambiarMotivoCancelacion(texto: String) {
        _cancelacion.update { it?.copy(motivo = texto, error = null) }
    }

    fun cerrarCancelacion() {
        _cancelacion.value = null
    }

    fun enviarCancelacion() {
        val actual = _cancelacion.value ?: return
        viewModelScope.launch {
            when (val r = repo.cancelarPorGestor(actual.item.detalle.solicitud.id, actual.motivo)) {
                is Resultado.Exito -> {
                    _cancelacion.value = null
                    _mensaje.value = "Reserva cancelada: ${actual.item.detalle.espacio.codigo} quedó libre"
                }
                // El error (ej. motivo vacío) se muestra dentro del diálogo
                is Resultado.Error -> _cancelacion.update { it?.copy(error = r.mensaje) }
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    // ---------- Fotos ----------

    // Para las miniaturas de inicio y término de las reservas en uso
    suspend fun descargarFoto(solicitudId: Long, momento: String): ByteArray? =
        repo.descargarFoto(solicitudId, momento)

    companion object {
        fun factory(repo: GestionSolicitudesRepository) = viewModelFactory {
            initializer { SolicitudesViewModel(repo) }
        }
    }
}