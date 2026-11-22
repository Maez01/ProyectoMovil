package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.data.remote.dto.BloqueOcupadoDto
import cl.therionlabs.espacios.data.remote.dto.EspacioDto
import cl.therionlabs.espacios.data.remote.dto.MotivoRequest
import cl.therionlabs.espacios.data.remote.dto.NuevaSolicitudRequest
import cl.therionlabs.espacios.data.remote.dto.ResultadoConfirmacionDto
import cl.therionlabs.espacios.data.remote.dto.SolicitudDto
import cl.therionlabs.espacios.domain.EstadoSolicitud
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints de reservas-service (puerto 8082)
interface ReservasApi {

    // ---------- Espacios ----------

    @GET("api/espacios")
    suspend fun listarEspacios(): List<EspacioDto>

    @GET("api/espacios/{id}")
    suspend fun obtenerEspacio(@Path("id") id: Long): EspacioDto

    @POST("api/espacios")
    suspend fun crearEspacio(@Body espacio: EspacioDto): EspacioDto

    @PUT("api/espacios/{id}")
    suspend fun actualizarEspacio(@Path("id") id: Long, @Body espacio: EspacioDto): EspacioDto

    @PATCH("api/espacios/{id}/activo")
    suspend fun cambiarActivoEspacio(@Path("id") id: Long, @Query("valor") valor: Boolean): EspacioDto

    // ---------- Solicitudes (coordinador / administrador) ----------

    @GET("api/solicitudes")
    suspend fun listarSolicitudes(@Query("estado") estado: EstadoSolicitud? = null): List<SolicitudDto>

    @PUT("api/solicitudes/{id}/confirmar")
    suspend fun confirmarSolicitud(@Path("id") id: Long): ResultadoConfirmacionDto

    @PUT("api/solicitudes/{id}/resolver-conflictos")
    suspend fun resolverConflictos(@Path("id") id: Long, @Query("rechazar") rechazar: Boolean): List<SolicitudDto>

    @PUT("api/solicitudes/{id}/rechazar")
    suspend fun rechazarSolicitud(@Path("id") id: Long, @Body cuerpo: MotivoRequest): SolicitudDto

    @PUT("api/solicitudes/{id}/aprobar-cancelacion")
    suspend fun aprobarCancelacion(@Path("id") id: Long): SolicitudDto

    @PUT("api/solicitudes/{id}/rechazar-cancelacion")
    suspend fun rechazarCancelacion(@Path("id") id: Long): SolicitudDto

    @PUT("api/solicitudes/{id}/cancelar-por-gestor")
    suspend fun cancelarPorGestor(@Path("id") id: Long, @Body cuerpo: MotivoRequest): SolicitudDto

    // ---------- Relator ----------

    @POST("api/solicitudes")
    suspend fun crearSolicitud(@Body cuerpo: NuevaSolicitudRequest): SolicitudDto

    @GET("api/solicitudes/mias")
    suspend fun misSolicitudes(): List<SolicitudDto>

    // Sin espacioId: todas las salas del día. Con espacioId: solo esa sala
    @GET("api/solicitudes/ocupadas")
    suspend fun ocupadas(
        @Query("fecha") fecha: String,
        @Query("espacioId") espacioId: Long? = null,
    ): List<BloqueOcupadoDto>

    @PUT("api/solicitudes/{id}/cancelar")
    suspend fun cancelarSolicitud(@Path("id") id: Long): SolicitudDto

    @Multipart
    @POST("api/solicitudes/{id}/confirmar-uso")
    suspend fun confirmarUso(@Path("id") id: Long, @Part foto: MultipartBody.Part): SolicitudDto

    @Multipart
    @POST("api/solicitudes/{id}/foto-despues")
    suspend fun subirFotoDespues(@Path("id") id: Long, @Part foto: MultipartBody.Part): SolicitudDto

    // Devuelve los bytes de la imagen ("antes" o "despues")
    @GET("api/solicitudes/{id}/foto/{momento}")
    suspend fun descargarFoto(@Path("id") id: Long, @Path("momento") momento: String): ResponseBody
}