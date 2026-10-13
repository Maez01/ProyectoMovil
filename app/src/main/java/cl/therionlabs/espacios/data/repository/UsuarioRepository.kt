package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.dao.UsuarioDao
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
sealed interface ResultadoLogin{
    data class Exito(val usuario: UsuarioEntity): ResultadoLogin
    data class Error(val mensaje: String): ResultadoLogin
}

class UsuarioRepository(private val dao: UsuarioDao){

    private val _usuarioActual = MutableStateFlow<UsuarioEntity?>(null)
    val usuarioActual: StateFlow<UsuarioEntity?> = _usuarioActual.asStateFlow()

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin{
        val usuario = dao.buscarPorCorreo(correo.trim().lowercase())
        return when{
            usuario == null || usuario.contrasena!=contrasena ->
                ResultadoLogin.Error("Correo o contraseña incorrecta")
            !usuario.activo->
                ResultadoLogin.Error("Tu usuario esta inactivo")
            else -> {
                _usuarioActual.value = usuario
                ResultadoLogin.Exito(usuario)


            }
        }
    }

    fun cerrarSesion(){
        _usuarioActual.value = null
    }
}
