package cl.therionlabs.espacios.data.repository

import androidx.room.withTransaction
import cl.therionlabs.espacios.data.local.AppDatabase
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.domain.DetectorConflictos
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
sealed interface Resultado{
    data class Exito(val enConflicto: List<SolicitudEntity> = emptyList()): Resultado
    data class Error(val mensaje: String): Resultado
}

class SolicitudRepository(private val db: AppDatabase){
    private val dao = db.solicitudDao()

    fun observarTodas(): Flow<List<SolicitudDetalle>> = dao.observarTodas()

    fun observarPorEstado(estado: EstadoSolicitud): Flow<List<SolicitudDetalle>> =
        dao.observarPorEstado(estado)

    fun observarPorRelator(relatorId: Long): Flow<List<SolicitudDetalle>> =
        dao.observarPorRelator(relatorId)

    fun observarEntreFechas(desde: LocalDate, hasta: LocalDate): Flow<List<SolicitudDetalle>> =
        dao.observarEntreFechas(desde.toString(), hasta.toString())

    fun observarPendientesConCoincidencias(): Flow<List<Pair<SolicitudDetalle, Int>>> =
        dao.observarPorEstado(EstadoSolicitud.PENDIENTE).map { lista ->
            val conteo = DetectorConflictos.contarCoincidencias(lista.map{it.solicitud})
            lista.map { detalle -> detalle to (conteo[detalle.solicitud.id] ?: 0) }
        }

    suspend fun crear(solicitud: SolicitudEntity): Resultado = db.withTransaction {
        val delDia = dao.obtenerPorEspacioYFecha(solicitud.espacioId,solicitud.fecha)
        if (DetectorConflictos.existeTope(solicitud, delDia)){
            Resultado.Error("El espacio esta ocupado en este horario")
        }else{
            dao.insertar(solicitud.copy(estado = EstadoSolicitud.PENDIENTE))
            Resultado.Exito()
        }
    }

    suspend fun cancelar(solicitudId: Long, relatorId: Long): Resultado{
        val solicitud = dao.obtenerPorId(solicitudId)
            ?: return Resultado.Error("La solicitud no existe")
        if (solicitud.relatorId != relatorId) {
            return Resultado.Error("Solo puedes cancelar tus propias solicitudes")
        }
        if(solicitud.estado!= EstadoSolicitud.PENDIENTE && solicitud.estado != EstadoSolicitud.CONFIRMADA){
            return Resultado.Error("esta solicitud ya no se puede cancelar")
        }
        dao.actualizar(solicitud.copy(estado = EstadoSolicitud.CANCELADA))
        return Resultado.Exito()
    }

    suspend fun confirmar(solicitudId: Long, gestorId: Long): Resultado = db.withTransaction {
        val solicitud = dao.obtenerPorId(solicitudId)
            ?: return@withTransaction Resultado.Error("La solicitud no existe")
        if(solicitud.estado != EstadoSolicitud.PENDIENTE && solicitud.estado != EstadoSolicitud.EN_CONFLICTO){
            return@withTransaction Resultado.Error("Solo se pueden confirmar solicitudes pendientes o en conflicto")
        }
        val delDia = dao.obtenerPorEspacioYFecha(solicitud.espacioId, solicitud.fecha)
        if(DetectorConflictos.existeTope(solicitud, delDia)){
            return@withTransaction Resultado.Error("El espacio ya está confirmado para otra solicitud en ese horario")
        }
        dao.actualizar(solicitud.copy(estado = EstadoSolicitud.CONFIRMADA, gestionadaPorId = gestorId))
        Resultado.Exito(enConflicto = DetectorConflictos.pendientesEnConflicto(solicitud,delDia))
    }

    suspend fun rechazar(solicitudId: Long, gestorId: Long, motivo: String): Resultado{
        if(motivo.isBlank()) return Resultado.Error("Debes ingresar el motivo del rechazo")
        val solicitud = dao.obtenerPorId(solicitudId)
            ?: return Resultado.Error("la solicitud no existe")
        if(solicitud.estado != EstadoSolicitud.PENDIENTE && solicitud.estado != EstadoSolicitud.EN_CONFLICTO){
            return Resultado.Error("Esta solicitud ya fue gestionada")
        }
        dao.actualizar(
            solicitud.copy(estado = EstadoSolicitud.RECHAZADA, motivo = motivo.trim(), gestionadaPorId = gestorId)
        )
        return Resultado.Exito()
    }

    suspend fun  resolverConflictos(conflictos: List<SolicitudEntity>, gestorId: Long, rechazar: Boolean){
        val actualizadas = conflictos.map {
            if (rechazar){
                it.copy(
                    estado = EstadoSolicitud.RECHAZADA,
                    motivo = "Espacio asignado a otra solicitud",
                    gestionadaPorId = gestorId,
                )
            }else{
                it.copy(estado = EstadoSolicitud.EN_CONFLICTO)
            }
        }
        dao.actualizarTodas(actualizadas)
    }
}