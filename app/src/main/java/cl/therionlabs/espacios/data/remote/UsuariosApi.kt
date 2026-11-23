package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.data.remote.dto.LoginRequest
import cl.therionlabs.espacios.data.remote.dto.LoginResponse
import cl.therionlabs.espacios.data.remote.dto.UsuarioDto
import cl.therionlabs.espacios.data.remote.dto.UsuarioRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints de usuarios-service (pasan por el gateway, puerto 8080)
interface UsuariosApi {

    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse

    // ---------- Administración de usuarios (solo ADMIN) ----------

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body datos: UsuarioRequest): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body datos: UsuarioRequest): UsuarioDto

    @PATCH("api/usuarios/{id}/activo")
    suspend fun cambiarActivoUsuario(@Path("id") id: Long, @Query("valor") valor: Boolean): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long)
}