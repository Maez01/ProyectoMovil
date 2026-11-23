package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.dto.MotivoRequest
import cl.therionlabs.espacios.data.remote.dto.aDetalle
import cl.therionlabs.espacios.data.remote.dto.aEntidad
import cl.therionlabs.espacios.data.remote.mensajeDeError
import cl.therionlabs.espacios.domain.DetectorConflictos
import cl.therionlabs.espacios.domain.EstadoSolicitud
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

// Solicitudes que gestionan el coordinador y el administrador, desde reservas-service.
// El gestor (quién confirma o rechaza) lo saca el backend del token.
class GestionSolicitudesRepository(private val api: ReservasApi) {

    // Cada vez que cambia este número se vuelven a pedir las listas al backend
    private val recargas = MutableStateFlow(0)

    fun recargar() {
        recargas.value++
    }

    // ---------- Consultas ----------

    fun observarTodas(): Flow<List<SolicitudDetalle>> = observar(null)

    fun observarPorEstado(estado: EstadoSolicitud): Flow<List<SolicitudDetalle>> = observar(estado)

    // Pendientes con cuántas otras pendientes chocan (para la etiqueta "Coincide con N")
    fun observarPendientesConCoincidencias(): Flow<List<Pair<SolicitudDetalle, Int>>> =
        observar(EstadoSolicitud.PENDIENTE).map { lista ->
            val conteo = DetectorConflictos.contarCoincidencias(lista.map { it.solicitud })
            lista.map { detalle -> detalle to (conteo[detalle.solicitud.id] ?: 0) }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observar(estado: EstadoSolicitud?): Flow<List<SolicitudDetalle>> =
        recargas.flatMapLatest {
            flow { emit(api.listarSolicitudes(estado).map { it.aDetalle() }) }
                .catch { emit(emptyList()) }
        }

    // ---------- Acciones ----------

    suspend fun confirmar(solicitudId: Long): Resultado = ejecutar {
        val r = api.confirmarSolicitud(solicitudId)
        Resultado.Exito(enConflicto = r.enConflicto.map { it.aEntidad() })
    }

    // rechazar = true -> se rechazan las que chocan; false -> quedan "En espera"
    suspend fun resolverConflictos(idConfirmada: Long, rechazar: Boolean): Resultado = ejecutar {
        api.resolverConflictos(idConfirmada, rechazar)
        Resultado.Exito()
    }

    suspend fun rechazar(solicitudId: Long, motivo: String): Resultado {
        if (motivo.isBlank()) return Resultado.Error("Debes ingresar el motivo del rechazo")
        return ejecutar {
            api.rechazarSolicitud(solicitudId, MotivoRequest(motivo.trim()))
            Resultado.Exito()
        }
    }

    suspend fun aprobarCancelacion(solicitudId: Long): Resultado = ejecutar {
        api.aprobarCancelacion(solicitudId)
        Resultado.Exito()
    }

    suspend fun rechazarCancelacion(solicitudId: Long): Resultado = ejecutar {
        api.rechazarCancelacion(solicitudId)
        Resultado.Exito()
    }

    suspend fun cancelarPorGestor(solicitudId: Long, motivo: String): Resultado {
        if (motivo.isBlank()) return Resultado.Error("Debes ingresar el motivo de la cancelación")
        return ejecutar {
            api.cancelarPorGestor(solicitudId, MotivoRequest(motivo.trim()))
            Resultado.Exito()
        }
    }

    // ---------- Fotos ----------

    // Bytes de la foto de inicio o término ("antes" o "despues"); null si no se pudo descargar
    suspend fun descargarFoto(solicitudId: Long, momento: String): ByteArray? =
        try {
            api.descargarFoto(solicitudId, momento).bytes()
        } catch (e: Exception) {
            null
        }

    // Ejecuta la llamada; si sale bien recarga las listas, si falla devuelve el mensaje de error
    private suspend fun ejecutar(accion: suspend () -> Resultado): Resultado =
        try {
            accion().also { recargar() }
        } catch (e: Exception) {
            Resultado.Error(mensajeDeError(e))
        }
}