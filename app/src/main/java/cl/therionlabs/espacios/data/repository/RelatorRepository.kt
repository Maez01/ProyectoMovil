package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.AppDatabase
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.ValidadorReserva
import cl.therionlabs.espacios.domain.VentanaUso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

// Filtros de equipo que ofrece la búsqueda
enum class Equipo(val etiqueta: String) {
    PROYECTOR("Proyector"),
    COMPUTADORES("Computadores"),
    CLIMATIZACION("Climatización"),
}

class RelatorRepository(private val db: AppDatabase) {

    private val espacioDao = db.espacioDao()
    private val solicitudDao = db.solicitudDao()

    fun observarZonas(): Flow<List<String>> = espacioDao.observarZonas()

    // Espacios activos que cumplen los filtros y no tienen una reserva confirmada
    suspend fun buscarDisponibles(
        fecha: LocalDate,
        moduloInicio: Int,
        moduloFin: Int,
        capacidadMinima: Int?,
        zona: String?,
        equipos: Set<Equipo>,
    ): List<EspacioEntity> {
        val ocupadas = solicitudDao.obtenerOcupadasEnFecha(fecha.toString())
        val activos = espacioDao.observarActivos().first()
        return activos.filter { espacio ->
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

    // números de módulo ocupados de un espacio en una fecha
    suspend fun modulosOcupados(espacioId: Long, fecha: LocalDate): Set<Int> =
        solicitudDao.obtenerOcupadasEnFecha(fecha.toString())
            .filter { it.espacioId == espacioId }
            .flatMap { it.moduloInicio..it.moduloFin }
            .toSet()

    // confirma el uso y guarda la foto inicial
    suspend fun confirmarUso(solicitudId: Long, relatorId: Long, rutaFoto: String): Resultado {
        val solicitud = solicitudDao.obtenerPorId(solicitudId)
            ?: return Resultado.Error("La solicitud no existe")
        if (solicitud.relatorId != relatorId) {
            return Resultado.Error("Solo puedes confirmar tus propias reservas")
        }
        if (solicitud.estado != EstadoSolicitud.CONFIRMADA) {
            return Resultado.Error("Solo se puede confirmar el uso de una reserva confirmada")
        }
        return when (ValidadorReserva.ventanaUso(LocalDate.parse(solicitud.fecha), solicitud.moduloInicio)) {
            VentanaUso.ANTES ->
                Resultado.Error("Aún no puedes confirmar: se habilita a la hora de inicio")
            VentanaUso.VENCIDA -> {
                solicitudDao.actualizar(solicitud.copy(estado = EstadoSolicitud.NO_UTILIZADA))
                Resultado.Error("El plazo de 15 minutos venció. La reserva quedó No utilizada")
            }
            VentanaUso.ABIERTA -> {
                solicitudDao.actualizar(solicitud.copy(estado = EstadoSolicitud.EN_USO, fotoAntes = rutaFoto))
                Resultado.Exito()
            }
        }
    }

    // guarda la foto de término
    suspend fun registrarFotoDespues(solicitudId: Long, relatorId: Long, rutaFoto: String): Resultado {
        val solicitud = solicitudDao.obtenerPorId(solicitudId)
            ?: return Resultado.Error("La solicitud no existe")
        if (solicitud.relatorId != relatorId) {
            return Resultado.Error("Solo puedes subir fotos de tus propias reservas")
        }
        if (!ValidadorReserva.puedeSubirFotoDespues(solicitud.estado, solicitud.fotoAntes, solicitud.fotoDespues)) {
            return Resultado.Error("Esta reserva no admite foto de término")
        }
        solicitudDao.actualizar(solicitud.copy(fotoDespues = rutaFoto))
        return Resultado.Exito()
    }
}