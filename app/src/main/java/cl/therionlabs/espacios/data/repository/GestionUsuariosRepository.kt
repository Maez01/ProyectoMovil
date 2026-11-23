package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.remote.UsuariosApi
import cl.therionlabs.espacios.data.remote.dto.UsuarioRequest
import cl.therionlabs.espacios.data.remote.dto.aApi
import cl.therionlabs.espacios.data.remote.dto.aEntidad
import cl.therionlabs.espacios.data.remote.mensajeDeError
import cl.therionlabs.espacios.domain.Rol
import kotlin.coroutines.cancellation.CancellationException

// Lo que el administrador escribe en el formulario de usuario
data class DatosUsuario(
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: Rol,
    val activo: Boolean,
)

// Respuesta de cada operación: éxito con el dato, o error con el mensaje para mostrar
sealed interface Respuesta<out T> {
    data class Exito<T>(val dato: T) : Respuesta<T>
    data class Error(val mensaje: String) : Respuesta<Nothing>
}

// CRUD de usuarios del administrador contra usuarios-service
class GestionUsuariosRepository(private val api: UsuariosApi) {

    suspend fun listar(): Respuesta<List<UsuarioEntity>> = ejecutar {
        api.listarUsuarios().map { it.aEntidad() }
    }

    suspend fun crear(datos: DatosUsuario): Respuesta<UsuarioEntity> = ejecutar {
        api.crearUsuario(datos.aRequest()).aEntidad()
    }

    suspend fun actualizar(id: Long, datos: DatosUsuario): Respuesta<UsuarioEntity> = ejecutar {
        api.actualizarUsuario(id, datos.aRequest()).aEntidad()
    }

    suspend fun cambiarActivo(id: Long, activo: Boolean): Respuesta<UsuarioEntity> = ejecutar {
        api.cambiarActivoUsuario(id, activo).aEntidad()
    }

    suspend fun eliminar(id: Long): Respuesta<Unit> = ejecutar {
        api.eliminarUsuario(id)
    }

    // Clave vacía = null (al editar, el backend mantiene la contraseña actual)
    private fun DatosUsuario.aRequest() = UsuarioRequest(
        nombre = nombre.trim(),
        correo = correo.trim().lowercase(),
        clave = clave.ifBlank { null },
        rol = rol.aApi(),
        activo = activo,
    )

    // Convierte cualquier error (401, 409 correo repetido, sin red...) en un mensaje para el usuario
    private suspend fun <T> ejecutar(accion: suspend () -> T): Respuesta<T> =
        try {
            Respuesta.Exito(accion())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Respuesta.Error(mensajeDeError(e))
        }
}