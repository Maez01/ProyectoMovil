package cl.therionlabs.espacios.data.remote.dto

import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.domain.Rol

// Cuerpo de POST /api/usuarios/login
data class LoginRequest(val correo: String, val clave: String)

// Respuesta del login: el JWT + los datos del usuario
data class LoginResponse(val token: String, val usuario: UsuarioDto)

// Mismo formato JSON que UsuarioDto de usuarios-service (nunca trae la contraseña)
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val activo: Boolean,
)

// El backend usa "ADMIN" y la app ADMINISTRADOR
fun rolDesdeApi(rol: String): Rol = when (rol) {
    "ADMIN" -> Rol.ADMINISTRADOR
    "COORDINADOR" -> Rol.COORDINADOR
    else -> Rol.RELATOR
}

// Al revés, para cuando el admin cree o edite usuarios
fun Rol.aApi(): String = if (this == Rol.ADMINISTRADOR) "ADMIN" else name

// La UI sigue usando UsuarioEntity (la contraseña nunca llega a la app)
fun UsuarioDto.aEntidad() = UsuarioEntity(
    id = id,
    nombre = nombre,
    correo = correo,
    contrasena = "",
    rol = rolDesdeApi(rol),
    activo = activo,
)
data class UsuarioRequest(
    val nombre: String,
    val correo: String,
    val clave: String?,
    val rol: String,
    val activo: Boolean?,
)