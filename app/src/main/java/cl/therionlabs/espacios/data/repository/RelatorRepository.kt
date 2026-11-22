package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.comoParteFoto
import cl.therionlabs.espacios.data.remote.dto.NuevaSolicitudRequest
import cl.therionlabs.espacios.data.remote.dto.aDetalle
import cl.therionlabs.espacios.data.remote.dto.aEntidad
import cl.therionlabs.espacios.data.remote.mensajeDeError
import cl.therionlabs.espacios.domain.ValidadorReserva
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.io.File
import java.time.LocalDate
// Filtros de equipo que ofrece la búsqueda
enum class Equipo(val etiqueta: String) {
    PROYECTOR("Proyector"),
    COMPUTADORES("Computadores"),
    CLIMATIZACION("Climatización"),
}

// Todo lo del relator viene de reservas-service (ya no usa Room)
class RelatorRepository(private val api: ReservasApi) {


    // Zonas de las salas activas (para el filtro de la búsqueda)
    fun observarZonas(): Flow<List<String>> =
        flow { emit(espaciosActivos().map { it.zona }.distinct().sorted()) }
            .catch { emit(emptyList()) }

    // Espacios activos que cumplen los filtros y no tienen una reserva que ocupe la sala
    suspend fun buscarDisponibles(
        fecha: LocalDate,
        moduloInicio: Int,
        moduloFin: Int,
        capacidadMinima: Int?,
        zona: String?,
        equipos: Set<Equipo>,
    ): List<EspacioEntity> {
        val ocupadas = api.ocupadas(fecha.toString())
        return espaciosActivos().filter { espacio ->
            val cumpleCapacidad = capacidadMinima == null || espacio.capacidad >= capacidadMinima
            val cumpleZona = zona == null || espacio.zona == zona
            val cumpleEquipo = equipos.all { equipo ->
                when (equipo) {
                    Equipo.PROYECTOR -> espacio.tieneProyector
                    Equipo.COMPUTADORES -> espacio.cantidadComputadores > 0
                    Equipo.CLIMATIZACION -> espacio.tieneClimatizacion
                }
            }
            val estaLibre = ocupadas.none {
                it.espacioId == espacio.id &&
                        ValidadorReserva.seCruzan(moduloInicio, moduloFin, it.moduloInicio, it.moduloFin)
            }
            cumpleCapacidad && cumpleZona && cumpleEquipo && estaLibre
        }
    }

    // Números de módulo ocupados de un espacio en una fecha
    suspend fun modulosOcupados(espacioId: Long, fecha: LocalDate): Set<Int> =
        api.ocupadas(fecha.toString(), espacioId)
            .flatMap { it.moduloInicio..it.moduloFin }
            .toSet()

    private suspend fun espaciosActivos(): List<EspacioEntity> =
        api.listarEspacios().filter { it.activo }.map { it.aEntidad() }

    // ---------- Fotos ----------

    // Sube la foto de inicio: el backend revisa la ventana de 15 minutos y deja la reserva EN_USO
    suspend fun confirmarUso(solicitudId: Long, foto: File): Resultado = ejecutar {
        api.confirmarUso(solicitudId, foto.comoParteFoto())
        Resultado.Exito()
    }

    // Sube la foto de término (solo una vez, con la reserva en uso)
    suspend fun registrarFotoDespues(solicitudId: Long, foto: File): Resultado = ejecutar {
        api.subirFotoDespues(solicitudId, foto.comoParteFoto())
        Resultado.Exito()
    }

    // Bytes de una foto guardada en el servidor ("antes" o "despues"); null si no se pudo descargar
    suspend fun descargarFoto(solicitudId: Long, momento: String): ByteArray? =
        try {
            api.descargarFoto(solicitudId, momento).bytes()
        } catch (e: Exception) {
            null
        }

    // ---------- Solicitudes del relator (backend) ----------

    // Cada vez que cambia este número se vuelve a pedir "Mis solicitudes" al backend
    private val recargas = MutableStateFlow(0)

    fun recargar() {
        recargas.value++
    }

    // El backend sabe quién es el relator por el token: no hace falta mandarle el id
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observarMias(): Flow<List<SolicitudDetalle>> =
        recargas.flatMapLatest {
            flow { emit(api.misSolicitudes().map { it.aDetalle() }) }
                .catch { emit(emptyList()) }
        }

    suspend fun crear(
        espacioId: Long,
        fecha: LocalDate,
        moduloInicio: Int,
        moduloFin: Int,
        actividad: String,
    ): Resultado = ejecutar {
        api.crearSolicitud(
            NuevaSolicitudRequest(espacioId, fecha.toString(), moduloInicio, moduloFin, actividad.trim())
        )
        Resultado.Exito()
    }

    // Pendiente o en espera: queda CANCELADA. Confirmada: queda esperando al coordinador
    suspend fun cancelar(solicitudId: Long): Resultado = ejecutar {
        api.cancelarSolicitud(solicitudId)
        Resultado.Exito()
    }

    // Ejecuta la llamada; si sale bien recarga la lista, si falla devuelve el mensaje de error
    private suspend fun ejecutar(accion: suspend () -> Resultado): Resultado =
        try {
            accion().also { recargar() }
        } catch (e: Exception) {
            Resultado.Error(mensajeDeError(e))
        }
}