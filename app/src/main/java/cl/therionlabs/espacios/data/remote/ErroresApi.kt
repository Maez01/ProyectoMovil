package cl.therionlabs.espacios.data.remote

import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException

// Convierte cualquier error de red o del backend en un mensaje para el usuario
fun mensajeDeError(e: Throwable): String = when (e) {
    is HttpException -> when (e.code()) {
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión"
        403 -> leerMensaje(e) ?: "No tienes permiso para hacer esto"
        else -> leerMensaje(e) ?: "Error del servidor (${e.code()})"
    }
    is IOException -> "No se pudo conectar con el servidor"
    else -> "Ocurrió un error inesperado"
}

// El backend responde los errores como {"mensaje": "..."}
fun leerMensaje(e: HttpException): String? {
    return try {
        val cuerpo = e.response()?.errorBody()?.string() ?: return null
        JsonParser.parseString(cuerpo).asJsonObject.get("mensaje")?.asString
    } catch (ex: Exception) {
        null
    }
}