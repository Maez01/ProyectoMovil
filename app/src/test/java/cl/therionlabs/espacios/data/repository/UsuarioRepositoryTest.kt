package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.remote.SesionApi
import cl.therionlabs.espacios.data.remote.UsuariosApi
import cl.therionlabs.espacios.data.remote.dto.LoginRequest
import cl.therionlabs.espacios.data.remote.dto.LoginResponse
import cl.therionlabs.espacios.data.remote.dto.UsuarioDto
import cl.therionlabs.espacios.data.remote.dto.aApi
import cl.therionlabs.espacios.data.remote.dto.rolDesdeApi
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UsuarioRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repo = UsuarioRepository(api)

    private val adminDto = UsuarioDto(1, "Administrador Demo", "admin@duocuc.cl", "ADMIN", true)

    // SesionApi es global: se limpia después de cada prueba
    @After
    fun limpiar() {
        SesionApi.token = null
    }

    @Test
    fun login_correcto_guardaTokenYUsuario() = runTest {
        coEvery { api.login(LoginRequest("admin@duocuc.cl", "admin123")) } returns LoginResponse("token-jwt", adminDto)

        // El correo se envía sin espacios y en minúsculas
        val resultado = repo.iniciarSesion("  Admin@DuocUC.cl ", "admin123")

        assertTrue(resultado is ResultadoLogin.Exito)
        val usuario = (resultado as ResultadoLogin.Exito).usuario
        assertEquals(1L, usuario.id)
        assertEquals(Rol.ADMINISTRADOR, usuario.rol)
        assertEquals("", usuario.contrasena) // la contraseña nunca llega a la app
        assertEquals("token-jwt", SesionApi.token)
        assertEquals(usuario, repo.usuarioActual.value)
    }

    @Test
    fun login_401_muestraElMensajeDelBackend() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401, "Tu cuenta está desactivada")

        val resultado = repo.iniciarSesion("inactivo@duocuc.cl", "relator123")

        assertEquals(ResultadoLogin.Error("Tu cuenta está desactivada"), resultado)
        assertNull(SesionApi.token)
        assertNull(repo.usuarioActual.value)
    }

    @Test
    fun login_401_sinMensaje_usaTextoPorDefecto() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401)

        assertEquals(ResultadoLogin.Error("Correo o contraseña incorrectos"), repo.iniciarSesion("a@b.cl", "x"))
    }

    @Test
    fun login_otroErrorHttp_usaMensajeDeError() = runTest {
        coEvery { api.login(any()) } throws errorHttp(500, "Falla interna")

        assertEquals(ResultadoLogin.Error("Falla interna"), repo.iniciarSesion("a@b.cl", "x"))
    }

    @Test
    fun login_sinConexion_avisaQueNoHayServidor() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        assertEquals(ResultadoLogin.Error("No se pudo conectar con el servidor"), repo.iniciarSesion("a@b.cl", "x"))
    }

    @Test
    fun cerrarSesion_borraTokenYUsuario() = runTest {
        coEvery { api.login(any()) } returns LoginResponse("token-jwt", adminDto)
        repo.iniciarSesion("admin@duocuc.cl", "admin123")

        repo.cerrarSesion()

        assertNull(SesionApi.token)
        assertNull(repo.usuarioActual.value)
        coVerify(exactly = 1) { api.login(any()) }
    }

    @Test
    fun roles_seTraducenEntreBackendYApp() {
        assertEquals(Rol.ADMINISTRADOR, rolDesdeApi("ADMIN"))
        assertEquals(Rol.COORDINADOR, rolDesdeApi("COORDINADOR"))
        assertEquals(Rol.RELATOR, rolDesdeApi("RELATOR"))
        assertEquals("ADMIN", Rol.ADMINISTRADOR.aApi())
        assertEquals("COORDINADOR", Rol.COORDINADOR.aApi())
    }
}