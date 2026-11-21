package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.data.remote.dto.LoginRequest
import cl.therionlabs.espacios.data.remote.dto.LoginResponse
import retrofit2.http.Body
import retrofit2.http.POST

// Endpoints de usuarios-service (pasan por el gateway, puerto 8080)
interface UsuariosApi {

    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse
}