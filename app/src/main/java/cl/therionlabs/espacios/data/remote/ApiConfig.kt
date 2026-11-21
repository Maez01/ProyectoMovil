package cl.therionlabs.espacios.data.remote

object ApiConfig {
    // Emulador: 10.0.2.2 es el "localhost" del PC.
    // Celular físico: cambiar por la IP del PC en la red (ipconfig → IPv4), ej. http://192.168.1.20:8082/
    const val URL_RESERVAS = "http://10.0.2.2:8082/"
    const val URL_USUARIOS = "http://10.0.2.2:8081/"
}