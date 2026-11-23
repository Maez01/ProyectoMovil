package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.remote.UsuariosApi
import cl.therionlabs.espacios.data.remote.dto.UsuarioDto
import cl.therionlabs.espacios.data.remote.dto.UsuarioRequest
import cl.therionlabs.espacios.domain.Rol
import cl.therionlabs.espacios.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GestionUsuariosRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repo = GestionUsuariosRepository(api)

    private val relatorDto = UsuarioDto(3, "Relator Demo Uno", "relator1@duocuc.cl", "RELATOR", true)

    @Test
    fun listar_convierteAEntidades() = runTest {
        coEvery { api.listarUsuarios() } returns listOf(
            UsuarioDto(1, "Administrador Demo", "admin@duocuc.cl", "ADMIN", true),
            relatorDto,
        )

        val respuesta = repo.listar()

        assertTrue(respuesta is Respuesta.Exito)
        val lista = (respuesta as Respuesta.Exito).dato
        assertEquals(listOf(Rol.ADMINISTRADOR, Rol.RELATOR), lista.map { it.rol })
    }

    @Test
    fun crear_enviaDatosNormalizados() = runTest {
        val enviado = slot<UsuarioRequest>()
        coEvery { api.crearUsuario(capture(enviado)) } returns
                UsuarioDto(7, "Nuevo Admin", "nuevo@duocuc.cl", "ADMIN", true)

        val respuesta = repo.crear(DatosUsuario("  Nuevo Admin ", " Nuevo@DuocUC.cl ", "clave123", Rol.ADMINISTRADOR, true))

        assertEquals(7L, (respuesta as Respuesta.Exito).dato.id)
        assertEquals(UsuarioRequest("Nuevo Admin", "nuevo@duocuc.cl", "clave123", "ADMIN", true), enviado.captured)
    }

    @Test
    fun actualizar_claveVacia_enviaNullParaMantenerla() = runTest {
        val enviado = slot<UsuarioRequest>()
        coEvery { api.actualizarUsuario(3, capture(enviado)) } returns relatorDto

        repo.actualizar(3, DatosUsuario("Relator Demo Uno", "relator1@duocuc.cl", "", Rol.RELATOR, true))

        assertNull(enviado.captured.clave)
        assertEquals("RELATOR", enviado.captured.rol)
    }

    @Test
    fun cambiarActivo_devuelveUsuarioActualizado() = runTest {
        coEvery { api.cambiarActivoUsuario(3, false) } returns relatorDto.copy(activo = false)

        val respuesta = repo.cambiarActivo(3, false)

        assertEquals(false, (respuesta as Respuesta.Exito).dato.activo)
    }

    @Test
    fun eliminar_llamaAlBackend() = runTest {
        coEvery { api.eliminarUsuario(3) } returns Unit

        assertTrue(repo.eliminar(3) is Respuesta.Exito)
        coVerify { api.eliminarUsuario(3) }
    }

    @Test
    fun correoRepetido_devuelveMensajeDelBackend() = runTest {
        coEvery { api.crearUsuario(any()) } throws errorHttp(409, "Ya existe un usuario con el correo relator1@duocuc.cl")

        val respuesta = repo.crear(DatosUsuario("X", "relator1@duocuc.cl", "clave123", Rol.RELATOR, true))

        assertEquals(Respuesta.Error("Ya existe un usuario con el correo relator1@duocuc.cl"), respuesta)
    }

    @Test
    fun sinConexion_devuelveError() = runTest {
        coEvery { api.listarUsuarios() } throws IOException("sin red")

        assertEquals(Respuesta.Error("No se pudo conectar con el servidor"), repo.listar())
    }
}