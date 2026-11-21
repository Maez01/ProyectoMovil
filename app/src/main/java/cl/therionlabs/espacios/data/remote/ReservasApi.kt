package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.data.remote.dto.EspacioDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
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
}