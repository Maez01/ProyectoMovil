package cl.therionlabs.espacios.data.remote.dto

import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.Rol

// Mismo formato JSON que la entidad Solicitud de reservas-service (el espacio viene anidado)
data class SolicitudDto(
    val id: Long,
    val espacio: EspacioDto,
    val relatorId: Long,
    val relatorNombre: String?,
    val fecha: String,
    val moduloInicio: Int,
    val moduloFin: Int,
    val actividad: String,
    val estado: EstadoSolicitud?,
    val motivo: String?,
    val gestionadaPorId: Long?,
    val fotoAntes: String?,
    val fotoDespues: String?,
)

// Respuesta de PUT /confirmar: la solicitud confirmada + las pendientes que chocan con ella
data class ResultadoConfirmacionDto(
    val solicitud: SolicitudDto,
    val enConflicto: List<SolicitudDto>,
)

// Cuerpo para rechazar o cancelar: {"motivo": "..."}
data class MotivoRequest(val motivo: String)

// Cuerpo para POST /api/solicitudes (el relator lo saca el backend del token)
data class NuevaSolicitudRequest(
    val espacioId: Long,
    val fecha: String,
    val moduloInicio: Int,
    val moduloFin: Int,
    val actividad: String,
)

// Respuesta de GET /ocupadas: solo cuándo está ocupada la sala, sin quién ni para qué
data class BloqueOcupadoDto(
    val espacioId: Long,
    val fecha: String,
    val moduloInicio: Int,
    val moduloFin: Int,
)

fun SolicitudDto.aEntidad() = SolicitudEntity(
    id = id,
    espacioId = espacio.id ?: 0L,
    relatorId = relatorId,
    fecha = fecha,
    moduloInicio = moduloInicio,
    moduloFin = moduloFin,
    actividad = actividad,
    // Estado que la app no conoce: se muestra como cancelada (no ocupa espacio ni tiene acciones)
    estado = estado ?: EstadoSolicitud.CANCELADA,
    motivo = motivo,
    gestionadaPorId = gestionadaPorId,
    fotoAntes = fotoAntes,
    fotoDespues = fotoDespues,
)

// La UI usa SolicitudDetalle (solicitud + espacio + relator).
// Del relator el backend solo manda id y nombre, que es lo que muestran las tarjetas.
fun SolicitudDto.aDetalle() = SolicitudDetalle(
    solicitud = aEntidad(),
    espacio = espacio.aEntidad(),
    relator = UsuarioEntity(
        id = relatorId,
        nombre = relatorNombre ?: "Relator $relatorId",
        correo = "",
        contrasena = "",
        rol = Rol.RELATOR,
    ),
)