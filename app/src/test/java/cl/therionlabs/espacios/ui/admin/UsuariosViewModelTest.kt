package cl.therionlabs.espacios.ui.admin

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.UsuarioEntity
import cl.therionlabs.espacios.data.repository.DatosUsuario
import cl.therionlabs.espacios.data.repository.GestionUsuariosRepository
import cl.therionlabs.espacios.data.repository.Respuesta
import cl.therionlabs.espacios.domain.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class UsuariosViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<GestionUsuariosRepository>()
    private lateinit var vm: UsuariosViewModel

    // El admin con sesión es el id 1
    private val admin = UsuarioEntity(1, "Administrador Demo", "admin@duocuc.cl", "", Rol.ADMINISTRADOR)
    private val coordinador = UsuarioEntity(2, "Coordinador Demo", "coordinador@duocuc.cl", "", Rol.COORDINADOR)
    private val relator = UsuarioEntity(3, "Relator Demo Uno", "relator1@duocuc.cl", "", Rol.RELATOR)

    @Before
    fun preparar() {
        coEvery { repo.listar() } returns Respuesta.Exito(listOf(admin, coordinador, relator))
        vm = UsuariosViewModel(repo, adminId = 1)
    }

    // ---------- Lista y filtro ----------

    @Test
    fun alIniciar_cargaLosUsuarios() {
        assertEquals(3, vm.estado.value.usuarios.size)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun errorAlCargar_seMuestraYSePuedeReintentar() {
        coEvery { repo.listar() } returns Respuesta.Error("No se pudo conectar con el servidor")
        vm.cargar()
        assertEquals("No se pudo conectar con el servidor", vm.estado.value.error)

        coEvery { repo.listar() } returns Respuesta.Exito(listOf(relator))
        vm.cargar()
        assertNull(vm.estado.value.error)
        assertEquals(listOf(relator), vm.estado.value.usuarios)
    }

    @Test
    fun filtroPorRol_muestraSoloEseRol() {
        vm.cambiarFiltro(Rol.RELATOR)
        assertEquals(listOf(relator), vm.estado.value.visibles)

        vm.cambiarFiltro(null)
        assertEquals(3, vm.estado.value.visibles.size)
    }

    // ---------- Crear ----------

    @Test
    fun nuevoUsuario_conCamposVacios_marcaErrores() {
        vm.nuevoUsuario()
        vm.guardar()

        val form = vm.estado.value.formulario!!
        assertEquals("Ingresa el nombre", form.errorNombre)
        assertEquals("Ingresa el correo", form.errorCorreo)
        assertEquals("Ingresa una contraseña", form.errorClave)
        coVerify(exactly = 0) { repo.crear(any()) }
    }

    @Test
    fun correoInvalidoYClaveCorta_marcanErrores() {
        vm.nuevoUsuario()
        vm.cambiarNombre("Ana")
        vm.cambiarCorreo("ana")
        vm.cambiarClave("123")
        vm.guardar()

        val form = vm.estado.value.formulario!!
        assertNull(form.errorNombre)
        assertEquals("El correo no es válido", form.errorCorreo)
        assertEquals("Debe tener al menos 6 caracteres", form.errorClave)
    }

    @Test
    fun escribir_borraElErrorDelCampo() {
        vm.nuevoUsuario()
        vm.guardar()

        vm.cambiarNombre("Ana")
        vm.cambiarCorreo("ana@duocuc.cl")
        vm.cambiarClave("clave123")

        val form = vm.estado.value.formulario!!
        assertFalse(form.tieneErrores)
    }

    @Test
    fun crearUsuario_correcto() {
        val datos = DatosUsuario("Ana", "ana@duocuc.cl", "clave123", Rol.COORDINADOR, false)
        coEvery { repo.crear(datos) } returns Respuesta.Exito(UsuarioEntity(9, "Ana", "ana@duocuc.cl", "", Rol.COORDINADOR, false))

        vm.nuevoUsuario()
        vm.cambiarNombre("Ana")
        vm.cambiarCorreo("ana@duocuc.cl")
        vm.cambiarClave("clave123")
        vm.cambiarRol(Rol.COORDINADOR)
        vm.cambiarActivoFormulario(false)
        vm.guardar()

        coVerify { repo.crear(datos) }
        assertNull(vm.estado.value.formulario)
        assertEquals("Usuario creado", vm.estado.value.mensaje)
        coVerify(exactly = 2) { repo.listar() } // al iniciar y después de guardar
    }

    @Test
    fun crearUsuario_correoRepetido_muestraMensajeYMantieneElFormulario() {
        coEvery { repo.crear(any()) } returns Respuesta.Error("Ya existe un usuario con el correo ana@duocuc.cl")

        vm.nuevoUsuario()
        vm.cambiarNombre("Ana")
        vm.cambiarCorreo("ana@duocuc.cl")
        vm.cambiarClave("clave123")
        vm.guardar()

        assertEquals("Ya existe un usuario con el correo ana@duocuc.cl", vm.estado.value.mensaje)
        assertNotNull(vm.estado.value.formulario)
        assertFalse(vm.estado.value.formulario!!.guardando)
    }

    // ---------- Editar ----------

    @Test
    fun editarUsuario_cargaSusDatosYGuardaSinClave() {
        coEvery { repo.actualizar(3, any()) } returns Respuesta.Exito(relator.copy(nombre = "Relator Editado"))

        vm.editarUsuario(relator)
        val form = vm.estado.value.formulario!!
        assertFalse(form.esNuevo)
        assertEquals("relator1@duocuc.cl", form.correo)

        vm.cambiarNombre("Relator Editado")
        vm.guardar() // sin clave: al editar es opcional

        coVerify { repo.actualizar(3, DatosUsuario("Relator Editado", "relator1@duocuc.cl", "", Rol.RELATOR, true)) }
        assertEquals("Usuario actualizado", vm.estado.value.mensaje)
    }

    @Test
    fun adminNoPuedeQuitarseSuRol() {
        vm.editarUsuario(admin)
        vm.cambiarRol(Rol.RELATOR)
        vm.guardar()

        assertTrue(vm.estado.value.mensaje!!.startsWith("No puedes quitarte"))
        coVerify(exactly = 0) { repo.actualizar(any(), any()) }
    }

    @Test
    fun cerrarFormulario_loQuita() {
        vm.nuevoUsuario()
        vm.cerrarFormulario()

        assertNull(vm.estado.value.formulario)
    }

    // ---------- Activar / desactivar ----------

    @Test
    fun desactivarUsuario_actualizaLaLista() {
        coEvery { repo.cambiarActivo(3, false) } returns Respuesta.Exito(relator.copy(activo = false))

        vm.cambiarActivo(relator)

        assertFalse(vm.estado.value.usuarios.first { it.id == 3L }.activo)
        assertEquals("Usuario desactivado", vm.estado.value.mensaje)
    }

    @Test
    fun activarUsuario_muestraMensaje() {
        val inactivo = relator.copy(activo = false)
        coEvery { repo.cambiarActivo(3, true) } returns Respuesta.Exito(relator)

        vm.cambiarActivo(inactivo)

        assertEquals("Usuario activado", vm.estado.value.mensaje)
    }

    @Test
    fun errorAlCambiarActivo_muestraMensaje() {
        coEvery { repo.cambiarActivo(any(), any()) } returns Respuesta.Error("No tienes permiso para hacer esto")

        vm.cambiarActivo(relator)

        assertEquals("No tienes permiso para hacer esto", vm.estado.value.mensaje)
    }

    @Test
    fun adminNoPuedeDesactivarse() {
        vm.cambiarActivo(admin)

        assertEquals("No puedes desactivar tu propia cuenta", vm.estado.value.mensaje)
        coVerify(exactly = 0) { repo.cambiarActivo(any(), any()) }
    }

    // ---------- Eliminar ----------

    @Test
    fun eliminarUsuario_conConfirmacion() {
        coEvery { repo.eliminar(3) } returns Respuesta.Exito(Unit)

        vm.pedirEliminar(relator)
        assertEquals(relator, vm.estado.value.porEliminar)

        vm.confirmarEliminar()

        assertNull(vm.estado.value.porEliminar)
        assertTrue(vm.estado.value.usuarios.none { it.id == 3L })
        assertEquals("Usuario eliminado", vm.estado.value.mensaje)
    }

    @Test
    fun cancelarEliminar_noBorraNada() {
        vm.pedirEliminar(relator)
        vm.cancelarEliminar()

        assertNull(vm.estado.value.porEliminar)
        coVerify(exactly = 0) { repo.eliminar(any()) }
    }

    @Test
    fun errorAlEliminar_muestraMensaje() {
        coEvery { repo.eliminar(3) } returns Respuesta.Error("No se pudo conectar con el servidor")

        vm.pedirEliminar(relator)
        vm.confirmarEliminar()

        assertEquals("No se pudo conectar con el servidor", vm.estado.value.mensaje)
        assertEquals(3, vm.estado.value.usuarios.size)
    }

    @Test
    fun adminNoPuedeEliminarse() {
        vm.pedirEliminar(admin)

        assertNull(vm.estado.value.porEliminar)
        assertEquals("No puedes eliminar tu propia cuenta", vm.estado.value.mensaje)
    }

    @Test
    fun mensajeMostrado_loLimpia() {
        vm.pedirEliminar(admin)
        vm.mensajeMostrado()

        assertNull(vm.estado.value.mensaje)
    }
}