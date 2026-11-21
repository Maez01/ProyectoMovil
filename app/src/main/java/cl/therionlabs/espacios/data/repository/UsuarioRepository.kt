package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.remote.SesionApi
import cl.therionlabs.espacios.data.remote.UsuariosApi
import cl.therionlabs.espacios.data.remote.dto.LoginRequest
import cl.therionlabs.espacios.data.remote.dto.aEntidad
import cl.therionlabs.espacios.data.remote.leerMensaje
import cl.therionlabs.espacios.data.remote.mensajeDeError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import kotlin.coroutines.cancellation.CancellationException

sealed interface ResultadoLogin {
    data class Exito(val usuario: UsuarioEntity) : ResultadoLogin
    data class Error(val mensaje: String) : ResultadoLogin
}

class UsuarioRepository(private val api: UsuariosApi) {

    private val _usuarioActual = MutableStateFlow<UsuarioEntity?>(null)
    val usuarioActual: StateFlow<UsuarioEntity?> = _usuarioActual.asStateFlow()

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin {
        return try {
            val respuesta = api.login(LoginRequest(correo.trim().lowercase(), contrasena))
            val usuario = respuesta.usuario.aEntidad()
            // Desde aquí el interceptor manda este token en cada petición
            SesionApi.token = respuesta.token
            _usuarioActual.value = usuario
            ResultadoLogin.Exito(usuario)
        } catch (e: HttpException) {
            // En el login, 401 = clave mala o cuenta desactivada (no "sesión expirada")
            val mensaje = if (e.code() == 401) {
                leerMensaje(e) ?: "Correo o contraseña incorrectos"
            } else {
                mensajeDeError(e)
            }
            ResultadoLogin.Error(mensaje)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin conexión, backend apagado, etc.
            ResultadoLogin.Error(mensajeDeError(e))
        }
    }

    fun cerrarSesion() {
        SesionApi.token = null
        _usuarioActual.value = null
    }
}