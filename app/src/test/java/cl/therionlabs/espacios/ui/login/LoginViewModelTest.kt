package cl.therionlabs.espacios.ui.login

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.ResultadoLogin
import cl.therionlabs.espacios.data.repository.UsuarioRepository
import cl.therionlabs.espacios.domain.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<UsuarioRepository>()
    private val vm = LoginViewModel(repo)

    private val admin = UsuarioEntity(1, "Administrador Demo", "admin@duocuc.cl", "", Rol.ADMINISTRADOR)

    @Test
    fun camposVacios_marcanErroresSinLlamarAlBackend() {
        vm.ingresar("", "")

        assertEquals("Ingresa tu correo", vm.uiState.value.errorCorreo)
        assertEquals("Ingresa tu contraseña", vm.uiState.value.errorContrasena)
        coVerify(exactly = 0) { repo.iniciarSesion(any(), any()) }
    }

    @Test
    fun correoSinFormato_esInvalido() {
        vm.ingresar("admin", "admin123")

        assertEquals("El correo no es válido", vm.uiState.value.errorCorreo)
        assertNull(vm.uiState.value.errorContrasena)
        coVerify(exactly = 0) { repo.iniciarSesion(any(), any()) }
    }

    @Test
    fun loginCorrecto_entregaElUsuario() {
        coEvery { repo.iniciarSesion("admin@duocuc.cl", "admin123") } returns ResultadoLogin.Exito(admin)

        vm.ingresar("admin@duocuc.cl", "admin123")

        assertEquals(admin, vm.uiState.value.usuario)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun loginFallido_muestraElMensaje() {
        coEvery { repo.iniciarSesion(any(), any()) } returns ResultadoLogin.Error("Correo o contraseña incorrectos")

        vm.ingresar("admin@duocuc.cl", "mala")

        assertEquals("Correo o contraseña incorrectos", vm.uiState.value.mensajeError)
        assertNull(vm.uiState.value.usuario)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun escribirEnElCorreo_borraSuErrorYElMensaje() {
        coEvery { repo.iniciarSesion(any(), any()) } returns ResultadoLogin.Error("Correo o contraseña incorrectos")
        vm.ingresar("admin@duocuc.cl", "mala")
        vm.ingresar("", "mala")

        vm.correoCambiado()

        assertNull(vm.uiState.value.errorCorreo)
        assertNull(vm.uiState.value.mensajeError)
    }

    @Test
    fun escribirEnLaContrasena_borraSuError() {
        vm.ingresar("admin@duocuc.cl", "")

        vm.contrasenaCambiada()

        assertNull(vm.uiState.value.errorContrasena)
    }

    @Test
    fun navegacionRealizada_limpiaElUsuario() {
        coEvery { repo.iniciarSesion(any(), any()) } returns ResultadoLogin.Exito(admin)
        vm.ingresar("admin@duocuc.cl", "admin123")

        vm.navegacionRealizada()

        assertNull(vm.uiState.value.usuario)
    }
}