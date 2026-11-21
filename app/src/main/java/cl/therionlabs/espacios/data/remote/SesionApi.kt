package cl.therionlabs.espacios.data.remote

// Guarda el token JWT de la sesión. El interceptor lo agrega a cada petición.
object SesionApi {
    // Se llena al iniciar sesión (UsuarioRepository) y se borra al cerrar sesión
    @Volatile
    var token: String? = null
}