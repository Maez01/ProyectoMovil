package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.data.remote.dto.FeriadoDto
import retrofit2.http.GET
import retrofit2.http.Path


interface FeriadosApi {

    @GET("api/v3/PublicHolidays/{anio}/CL")
    suspend fun feriados(@Path("anio") anio: Int): List<FeriadoDto>
}