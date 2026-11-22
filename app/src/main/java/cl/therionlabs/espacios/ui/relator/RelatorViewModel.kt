package cl.therionlabs.espacios.ui.relator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.Equipo
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.SolicitudRepository
import cl.therionlabs.espacios.data.remote.mensajeDeError
import cl.therionlabs.espacios.domain.ModulosHorarios
import cl.therionlabs.espacios.domain.ValidadorReserva
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.io.File
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.domain.VentanaUso

// ---------- Estado de cada pantalla ----------
// Formulario de búsqueda
data class BusquedaUiState(
    val fecha: LocalDate? = null,
    val moduloInicio: Int? = null,
    val horas: Int = 1,
    val capacidadTexto: String = "",
    val zona: String? = null,
    val equipos: Set<Equipo> = emptySet(),
    val errorFecha: String? = null,
    val errorModulos: String? = null,
    val errorCapacidad: String? = null,
    val cargando: Boolean = false,
    val resultados: List<EspacioEntity>? = null,
) {

    val horarioTexto: String?
        get() = moduloInicio?.let { ModulosHorarios.rango(it, ModulosHorarios.moduloFin(it, horas)) }
}

// Disponibilidad por módulo de un espacio
data class DisponibilidadUiState(
    val espacio: EspacioEntity? = null,
    val fecha: LocalDate = LocalDate.now(),
    val ocupados: Set<Int> = emptySet(),
)

// Formulario de nueva solicitud
data class SolicitudFormState(
    val espacio: EspacioEntity? = null,
    val actividad: String = "",
    val errorActividad: String? = null,
    val enviando: Boolean = false,
    val enviada: Boolean = false,
)

class RelatorViewModel(
    private val solicitudRepo: SolicitudRepository,
    private val relatorRepo: RelatorRepository,
    private val relatorId: Long,
) : ViewModel() {

    private val _busqueda = MutableStateFlow(BusquedaUiState())
    val busqueda: StateFlow<BusquedaUiState> = _busqueda.asStateFlow()

    private val _disponibilidad = MutableStateFlow(DisponibilidadUiState())
    val disponibilidad: StateFlow<DisponibilidadUiState> = _disponibilidad.asStateFlow()

    private val _formulario = MutableStateFlow(SolicitudFormState())
    val formulario: StateFlow<SolicitudFormState> = _formulario.asStateFlow()

    // Mensajes que la pantalla muestra
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()


    val zonas: StateFlow<List<String>> = relatorRepo.observarZonas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    //solicitudes del relator
    val misSolicitudes: StateFlow<List<SolicitudDetalle>?> = relatorRepo.observarMias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    // ---------- Búsqueda de espacios----------

    fun mostrarMensaje(texto: String) {
        _mensaje.value = texto
    }

    fun cambiarFecha(fecha: LocalDate) = _busqueda.update {
        it.copy(fecha = fecha, errorFecha = ValidadorReserva.validarFecha(fecha))
    }

    fun cambiarModulo(modulo: Int) = _busqueda.update {
        it.copy(moduloInicio = modulo, errorModulos = ValidadorReserva.validarModulos(modulo, it.horas))
    }

    fun cambiarHoras(horas: Int) = _busqueda.update {
        val nuevas = horas.coerceIn(1, 10)
        it.copy(
            horas = nuevas,
            errorModulos = if (it.moduloInicio == null) null
            else ValidadorReserva.validarModulos(it.moduloInicio, nuevas),
        )
    }

    fun cambiarCapacidad(texto: String) = _busqueda.update {
        it.copy(capacidadTexto = texto, errorCapacidad = ValidadorReserva.validarCapacidad(texto))
    }

    fun cambiarZona(zona: String?) = _busqueda.update { it.copy(zona = zona) }

    fun alternarEquipo(equipo: Equipo) = _busqueda.update {
        it.copy(equipos = if (equipo in it.equipos) it.equipos - equipo else it.equipos + equipo)
    }

    fun buscar() {
        val estado = _busqueda.value
        val errorFecha = ValidadorReserva.validarFecha(estado.fecha)
        val errorModulos = ValidadorReserva.validarModulos(estado.moduloInicio, estado.horas)
        val errorCapacidad = ValidadorReserva.validarCapacidad(estado.capacidadTexto)
        _busqueda.update {
            it.copy(errorFecha = errorFecha, errorModulos = errorModulos, errorCapacidad = errorCapacidad)
        }
        if (errorFecha != null || errorModulos != null || errorCapacidad != null) return

        val fecha = estado.fecha ?: return
        val inicio = estado.moduloInicio ?: return
        viewModelScope.launch {
            _busqueda.update { it.copy(cargando = true) }
            try {
                val lista = relatorRepo.buscarDisponibles(
                    fecha = fecha,
                    moduloInicio = inicio,
                    moduloFin = ModulosHorarios.moduloFin(inicio, estado.horas),
                    capacidadMinima = estado.capacidadTexto.toIntOrNull(),
                    zona = estado.zona,
                    equipos = estado.equipos,
                )
                _busqueda.update { it.copy(cargando = false, resultados = lista) }
            } catch (e: Exception) {
                _busqueda.update { it.copy(cargando = false) }
                _mensaje.value = mensajeDeError(e)
            }
        }
    }

    // ---------- Disponibilidad por módulo ----------

    fun abrirDisponibilidad(espacio: EspacioEntity) {
        cargarDisponibilidad(espacio, _busqueda.value.fecha ?: LocalDate.now())
    }

    fun moverDia(dias: Long) {
        val actual = _disponibilidad.value
        val espacio = actual.espacio ?: return
        cargarDisponibilidad(espacio, actual.fecha.plusDays(dias))
    }

    private fun cargarDisponibilidad(espacio: EspacioEntity, fecha: LocalDate) {
        if (fecha.isBefore(LocalDate.now())) {
            _mensaje.value = "Elige una fecha desde hoy en adelante"
            return
        }
        viewModelScope.launch {
            try {
                val ocupados = relatorRepo.modulosOcupados(espacio.id, fecha)
                _disponibilidad.value = DisponibilidadUiState(espacio, fecha, ocupados)
            } catch (e: Exception) {
                _mensaje.value = mensajeDeError(e)
            }
        }
    }

    // ---------- nueva solicitud, cancelar y fotos  ----------

    fun prepararSolicitud(espacio: EspacioEntity) {
        _formulario.value = SolicitudFormState(espacio = espacio)
    }

    fun cambiarActividad(texto: String) = _formulario.update {
        it.copy(actividad = texto, errorActividad = ValidadorReserva.validarActividad(texto))
    }

    fun enviarSolicitud() {
        val form = _formulario.value
        val busqueda = _busqueda.value
        val espacio = form.espacio ?: return
        val fecha = busqueda.fecha ?: return
        val inicio = busqueda.moduloInicio ?: return

        val errorActividad = ValidadorReserva.validarActividad(form.actividad)
        if (errorActividad != null) {
            _formulario.update { it.copy(errorActividad = errorActividad) }
            return
        }
        // Se vuelve a validar el horario
        val errorHorario = ValidadorReserva.validarFecha(fecha)
            ?: ValidadorReserva.validarModulos(inicio, busqueda.horas)
        if (errorHorario != null) {
            _mensaje.value = errorHorario
            return
        }

        viewModelScope.launch {
            _formulario.update { it.copy(enviando = true) }
            val resultado = relatorRepo.crear(
                espacioId = espacio.id,
                fecha = fecha,
                moduloInicio = inicio,
                moduloFin = ModulosHorarios.moduloFin(inicio, busqueda.horas),
                actividad = form.actividad,
            )
            when (resultado) {
                is Resultado.Exito -> _formulario.update { it.copy(enviando = false, enviada = true) }
                is Resultado.Error -> {
                    _formulario.update { it.copy(enviando = false) }
                    _mensaje.value = resultado.mensaje
                }
            }
        }
    }

    // ---------- Mis solicitudes: cancelar ----------

    fun cancelar(solicitud: SolicitudEntity) {
        val fecha = LocalDate.parse(solicitud.fecha)
        val esConfirmada = solicitud.estado == EstadoSolicitud.CONFIRMADA
        if (!ValidadorReserva.puedeCancelar(solicitud.estado, fecha, solicitud.moduloInicio)) {
            _mensaje.value = if (esConfirmada) {
                "Faltan menos de 24 horas: escribe al coordinador de tu área para cancelar"
            } else {
                "Esta solicitud ya no se puede cancelar"
            }
            return
        }
        viewModelScope.launch {
            _mensaje.value = when (val resultado = relatorRepo.cancelar(solicitud.id)) {
                is Resultado.Exito ->
                    if (esConfirmada) "Solicitud de cancelación enviada al coordinador" else "Solicitud cancelada"
                is Resultado.Error -> resultado.mensaje
            }
        }
    }

    // ---------- Confirmación de uso y fotos ----------

    // Se llama al tocar "Confirmar uso", ANTES de abrir la cámara
    fun puedeAbrirCamaraUso(solicitud: SolicitudEntity): Boolean {
        val fecha = LocalDate.parse(solicitud.fecha)
        return when (ValidadorReserva.ventanaUso(fecha, solicitud.moduloInicio)) {
            VentanaUso.ABIERTA -> true
            VentanaUso.ANTES -> {
                _mensaje.value = "Aún no puedes confirmar: se habilita a la hora de inicio"
                false
            }
            VentanaUso.VENCIDA -> {
                // El backend la marca como No utilizada; se recarga para ver el estado nuevo
                _mensaje.value = "El plazo de 15 minutos venció. La reserva quedará como No utilizada"
                relatorRepo.recargar()
                false
            }
        }
    }

    // Se llama cuando la cámara devolvió la foto inicial
    // Se llama cuando la cámara devolvió la foto inicial: se sube al backend
    fun fotoInicialTomada(solicitud: SolicitudEntity, ruta: String) {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = relatorRepo.confirmarUso(solicitud.id, File(ruta))) {
                is Resultado.Exito -> "Uso confirmado. Recuerda tomar la foto al terminar"
                is Resultado.Error -> resultado.mensaje
            }
        }
    }

    // Se llama cuando la cámara devolvió la foto de término: se sube al backend
    fun fotoFinalTomada(solicitud: SolicitudEntity, ruta: String) {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = relatorRepo.registrarFotoDespues(solicitud.id, File(ruta))) {
                is Resultado.Exito -> "Foto de término guardada"
                is Resultado.Error -> resultado.mensaje
            }
        }
    }

    // Para las miniaturas: descarga la foto desde el servidor
    suspend fun descargarFoto(solicitudId: Long, momento: String): ByteArray? =
        relatorRepo.descargarFoto(solicitudId, momento)

    companion object {
        fun factory(
            solicitudRepo: SolicitudRepository,
            relatorRepo: RelatorRepository,
            relatorId: Long,
        ) = viewModelFactory {
            initializer { RelatorViewModel(solicitudRepo, relatorRepo, relatorId) }
        }
    }
}