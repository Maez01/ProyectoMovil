package cl.therionlabs.espacios.data.remote

import cl.therionlabs.espacios.errorHttp
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class ErroresApiTest {

    @Test
    fun error401_sesionExpirada() {
        assertEquals("Tu sesión expiró. Vuelve a iniciar sesión", mensajeDeError(errorHttp(401)))
    }

    @Test
    fun error403_sinPermiso() {
        assertEquals("No tienes permiso para hacer esto", mensajeDeError(errorHttp(403)))
    }

    @Test
    fun errorConMensajeDelBackend_loUsa() {
        val e = errorHttp(409, "Ya existe un espacio con el código CTI-101")
        assertEquals("Ya existe un espacio con el código CTI-101", mensajeDeError(e))
    }

    @Test
    fun errorSinCuerpo_mensajeGenerico() {
        assertEquals("Error del servidor (500)", mensajeDeError(errorHttp(500)))
    }

    @Test
    fun sinConexion() {
        assertEquals("No se pudo conectar con el servidor", mensajeDeError(IOException("timeout")))
    }

    @Test
    fun otroError() {
        assertEquals("Ocurrió un error inesperado", mensajeDeError(IllegalStateException()))
    }
}