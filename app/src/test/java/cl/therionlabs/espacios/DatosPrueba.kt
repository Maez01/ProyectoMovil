package cl.therionlabs.espacios

import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.remote.dto.EspacioDto
import cl.therionlabs.espacios.data.remote.dto.SolicitudDto
import cl.therionlabs.espacios.data.remote.dto.aDetalle
import cl.therionlabs.espacios.domain.EstadoSolicitud
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

// Objetos de prueba reutilizables para todas las clases de test

fun espacio(
    id: Long,
    codigo: String,
    zona: String = "CTI",
    activo: Boolean = true,
) = EspacioEntity(
    id = id,
    codigo = codigo,
    zona = zona,
    capacidad = 30,
    tieneProyector = true,
    cantidadComputadores = 0,
    tieneClimatizacion = true,
    activo = activo,
)

fun espacioDto(id: Long?, codigo: String, activo: Boolean = true) =
    EspacioDto(id, codigo, "CTI", 30, true, 0, true, activo)

fun solicitudDto(
    id: Long,
    inicio: Int,
    fin: Int,
    estado: EstadoSolicitud? = EstadoSolicitud.PENDIENTE,
    relatorNombre: String? = "Relator Demo Uno",
) = SolicitudDto(
    id = id,
    espacio = espacioDto(1, "SALA-1"),
    relatorId = 3,
    relatorNombre = relatorNombre,
    fecha = "2026-12-04",
    moduloInicio = inicio,
    moduloFin = fin,
    actividad = "Actividad $id",
    estado = estado,
    motivo = null,
    gestionadaPorId = null,
    fotoAntes = null,
    fotoDespues = null,
)

fun detalle(id: Long, inicio: Int, fin: Int, estado: EstadoSolicitud): SolicitudDetalle =
    solicitudDto(id, inicio, fin, estado).aDetalle()

// Simula una respuesta de error del backend, ej. 409 {"mensaje": "..."}
fun errorHttp(codigo: Int, mensaje: String? = null): HttpException {
    val json = if (mensaje != null) """{"mensaje":"$mensaje"}""" else ""
    val cuerpo = json.toResponseBody("application/json".toMediaType())
    return HttpException(Response.error<Any>(codigo, cuerpo))
}