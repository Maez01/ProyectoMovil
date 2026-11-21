package cl.therionlabs.espacios.data.remote

// Guarda el token JWT de la sesión. El interceptor lo agrega a cada petición.
object SesionApi {
    // TEMPORAL: token de coordinador generado en jwt.io (el mismo de Postman),
    // hasta que el login use usuarios-service. Ahí: al iniciar sesión → SesionApi.token = respuesta.token
    // y al cerrar sesión → SesionApi.token = null
    @Volatile
    var token: String? = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxIiwicm9sIjoiQ09PUkRJTkFET1IiLCJub21icmUiOiJGZWxpcGUgVmVyYSIsImV4cCI6MTg5MzQ1NjAwMH0.QbXJqB_pW6HHVRgRQnCz6DvdAjabiy0E9v3JPUYV9sg"
}