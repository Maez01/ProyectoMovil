package cl.therionlabs.espacios.domain

import cl.therionlabs.espacios.data.local.entity.SolicitudEntity

object DetectorConflictos {

    fun seCruzan(a: SolicitudEntity, b: SolicitudEntity): Boolean =
        a.id != b.id &&
                a.espacioId == b.espacioId &&
                a.fecha == b.fecha &&
                a.moduloInicio <= b.moduloFin &&
                a.moduloFin >= b.moduloInicio

    fun existeTope(solicitud: SolicitudEntity, otras: List<SolicitudEntity>): Boolean =
        otras.any {it.estado.ocupaEspacio && seCruzan(solicitud, it) }

    fun pendientesEnConflicto(solicitud: SolicitudEntity, otras: List<SolicitudEntity>): List<SolicitudEntity> =
        otras.filter { it.estado == EstadoSolicitud.PENDIENTE && seCruzan(solicitud, it) }

    fun contarCoincidencias(pendientes: List<SolicitudEntity>): Map<Long, Int> =
        pendientes.associate { solicitud ->
              solicitud.id to pendientes.count {seCruzan(solicitud, it)}
        }
}