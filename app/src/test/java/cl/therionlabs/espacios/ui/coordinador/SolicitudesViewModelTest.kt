package cl.therionlabs.espacios.ui.coordinador

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.detalle
import cl.therionlabs.espacios.domain.EstadoSolicitud
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SolicitudesViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<GestionSolicitudesRepository>()
    private lateinit var vm: SolicitudesViewModel

    private val pendiente1 = detalle(1, 3, 5, EstadoSolicitud.PENDIENTE)
    private val pendiente2 = detalle(2, 10, 11, EstadoSolicitud.PENDIENTE)
    private val item1 = SolicitudItem(pendiente1, 0)

    @Before
    fun preparar() {
        every { repo.observarPendientesConCoincidencias() } returns flowOf(listOf(pendiente1 to 2, pendiente2 to 0))
        every { repo.observarPorEstado(any()) } returns flowOf(emptyList())
        every { repo.observarTodas() } returns flowOf(emptyList())
        vm = SolicitudesViewModel(repo)
    }

    // items usa WhileSubscribed: necesita a alguien "mirando" para calcularse
    private fun TestScope.observar() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.items.collect { } }
    }

    // ---------- Listas por filtro ----------

    @Test
    fun pendientes_traenCuantasCoinciden() = runTest {
        observar()

        assertEquals(EstadoSolicitud.PENDIENTE, vm.filtro.value)
        assertEquals(listOf(2, 0), vm.items.value.map { it.superpuestas })
    }

    @Test
    fun otroFiltro_consultaEseEstado() = runTest {
        every { repo.observarPorEstado(EstadoSolicitud.CONFIRMADA) } returns
                flowOf(listOf(detalle(5, 3, 4, EstadoSolicitud.CONFIRMADA)))
        observar()

        vm.cambiarFiltro(EstadoSolicitud.CONFIRMADA)

        assertEquals(EstadoSolicitud.CONFIRMADA, vm.filtro.value)
        assertEquals(listOf(5L), vm.items.value.map { it.detalle.solicitud.id })
    }

    @Test
    fun enEspera_conEspacioOcupado() = runTest {
        val enEspera = detalle(5, 3, 4, EstadoSolicitud.EN_CONFLICTO)
        val confirmada = detalle(6, 4, 5, EstadoSolicitud.CONFIRMADA)
        every { repo.observarPorEstado(EstadoSolicitud.EN_CONFLICTO) } returns flowOf(listOf(enEspera))
        every { repo.observarTodas() } returns flowOf(listOf(enEspera, confirmada))
        observar()

        vm.cambiarFiltro(EstadoSolicitud.EN_CONFLICTO)

        assertFalse(vm.items.value.single().espacioLibre)
    }

    @Test
    fun enEspera_conEspacioLiberado() = runTest {
        val enEspera = detalle(5, 3, 4, EstadoSolicitud.EN_CONFLICTO)
        every { repo.observarPorEstado(EstadoSolicitud.EN_CONFLICTO) } returns flowOf(listOf(enEspera))
        every { repo.observarTodas() } returns flowOf(listOf(enEspera))
        observar()

        vm.cambiarFiltro(EstadoSolicitud.EN_CONFLICTO)

        assertTrue(vm.items.value.single().espacioLibre)
    }

    // ---------- Confirmar ----------

    @Test
    fun confirmar_sinConflictos_avisa() = runTest {
        coEvery { repo.confirmar(1) } returns Resultado.Exito()

        vm.confirmar(item1)

        assertEquals("Solicitud confirmada", vm.mensaje.value)
        assertNull(vm.conflicto.value)
    }

    @Test
    fun confirmar_conConflictos_abreElAviso() = runTest {
        coEvery { repo.confirmar(1) } returns Resultado.Exito(enConflicto = listOf(pendiente2.solicitud))

        vm.confirmar(item1)

        assertEquals(1, vm.conflicto.value?.enConflicto?.size)
        assertNull(vm.mensaje.value)
    }

    @Test
    fun confirmar_conError_muestraMensaje() = runTest {
        coEvery { repo.confirmar(1) } returns Resultado.Error("El espacio ya está confirmado")

        vm.confirmar(item1)

        assertEquals("El espacio ya está confirmado", vm.mensaje.value)
    }

    // ---------- Resolver conflictos ----------

    private fun abrirAvisoDeConflicto() {
        coEvery { repo.confirmar(1) } returns Resultado.Exito(enConflicto = listOf(pendiente2.solicitud))
        vm.confirmar(item1)
    }

    @Test
    fun resolverConflicto_rechazando() = runTest {
        abrirAvisoDeConflicto()
        coEvery { repo.resolverConflictos(1, true) } returns Resultado.Exito()

        vm.resolverConflicto(rechazar = true)

        assertNull(vm.conflicto.value)
        assertEquals("Confirmada. 1 solicitud(es) rechazadas por tope de horario", vm.mensaje.value)
    }

    @Test
    fun resolverConflicto_dejandoEnEspera() = runTest {
        abrirAvisoDeConflicto()
        coEvery { repo.resolverConflictos(1, false) } returns Resultado.Exito()

        vm.resolverConflicto(rechazar = false)

        assertEquals("Confirmada. 1 solicitud(es) quedaron en espera", vm.mensaje.value)
    }

    @Test
    fun resolverConflicto_conError() = runTest {
        abrirAvisoDeConflicto()
        coEvery { repo.resolverConflictos(1, true) } returns Resultado.Error("No se pudo conectar con el servidor")

        vm.resolverConflicto(rechazar = true)

        assertEquals("No se pudo conectar con el servidor", vm.mensaje.value)
    }

    @Test
    fun resolverConflicto_sinAvisoAbierto_noHaceNada() = runTest {
        vm.resolverConflicto(rechazar = true)

        coVerify(exactly = 0) { repo.resolverConflictos(any(), any()) }
    }

    // ---------- Rechazo con motivo ----------

    @Test
    fun dialogoRechazo_abrirEscribirYCancelar() = runTest {
        vm.abrirRechazo(item1)
        assertNotNull(vm.rechazo.value)

        vm.cambiarMotivo("Sala ocupada")
        assertEquals("Sala ocupada", vm.rechazo.value?.motivo)

        vm.cancelarRechazo()
        assertNull(vm.rechazo.value)
    }

    @Test
    fun enviarRechazo_ok_cierraElDialogo() = runTest {
        coEvery { repo.rechazar(1, "Sala ocupada") } returns Resultado.Exito()
        vm.abrirRechazo(item1)
        vm.cambiarMotivo("Sala ocupada")

        vm.enviarRechazo()

        assertNull(vm.rechazo.value)
        assertEquals("Solicitud rechazada", vm.mensaje.value)
    }

    @Test
    fun enviarRechazo_conError_dejaElDialogoAbierto() = runTest {
        coEvery { repo.rechazar(1, "") } returns Resultado.Error("Debes ingresar el motivo del rechazo")
        vm.abrirRechazo(item1)

        vm.enviarRechazo()

        assertNotNull(vm.rechazo.value)
        assertEquals("Debes ingresar el motivo del rechazo", vm.mensaje.value)
    }

    @Test
    fun enviarRechazo_sinDialogo_noHaceNada() = runTest {
        vm.enviarRechazo()

        coVerify(exactly = 0) { repo.rechazar(any(), any()) }
    }

    // ---------- Cancelaciones pedidas por el relator ----------

    @Test
    fun aprobarCancelacion_ok() = runTest {
        coEvery { repo.aprobarCancelacion(1) } returns Resultado.Exito()

        vm.aprobarCancelacion(item1)

        assertEquals("Cancelación aprobada: SALA-1 quedó libre", vm.mensaje.value)
    }

    @Test
    fun aprobarCancelacion_conError() = runTest {
        coEvery { repo.aprobarCancelacion(1) } returns Resultado.Error("Esta solicitud no tiene una cancelación pendiente")

        vm.aprobarCancelacion(item1)

        assertEquals("Esta solicitud no tiene una cancelación pendiente", vm.mensaje.value)
    }

    @Test
    fun rechazarCancelacion_ok() = runTest {
        coEvery { repo.rechazarCancelacion(1) } returns Resultado.Exito()

        vm.rechazarCancelacion(item1)

        assertEquals("Cancelación rechazada: la reserva sigue confirmada", vm.mensaje.value)
    }

    @Test
    fun rechazarCancelacion_conError() = runTest {
        coEvery { repo.rechazarCancelacion(1) } returns Resultado.Error("No se pudo conectar con el servidor")

        vm.rechazarCancelacion(item1)

        assertEquals("No se pudo conectar con el servidor", vm.mensaje.value)
    }

    // ---------- Cancelar reserva confirmada (emergencia) ----------

    @Test
    fun dialogoCancelacion_abrirEscribirYCerrar() = runTest {
        vm.abrirCancelacion(item1)
        assertNotNull(vm.cancelacion.value)

        vm.cambiarMotivoCancelacion("Relator con licencia")
        assertEquals("Relator con licencia", vm.cancelacion.value?.motivo)

        vm.cerrarCancelacion()
        assertNull(vm.cancelacion.value)
    }

    @Test
    fun enviarCancelacion_ok_cierraYAvisa() = runTest {
        coEvery { repo.cancelarPorGestor(1, "Relator con licencia") } returns Resultado.Exito()
        vm.abrirCancelacion(item1)
        vm.cambiarMotivoCancelacion("Relator con licencia")

        vm.enviarCancelacion()

        assertNull(vm.cancelacion.value)
        assertEquals("Reserva cancelada: SALA-1 quedó libre", vm.mensaje.value)
    }

    @Test
    fun enviarCancelacion_conError_loMuestraEnElDialogo() = runTest {
        coEvery { repo.cancelarPorGestor(1, "") } returns
                Resultado.Error("Debes ingresar el motivo de la cancelación")
        vm.abrirCancelacion(item1)

        vm.enviarCancelacion()

        assertEquals("Debes ingresar el motivo de la cancelación", vm.cancelacion.value?.error)
    }

    @Test
    fun enviarCancelacion_sinDialogo_noHaceNada() = runTest {
        vm.enviarCancelacion()

        coVerify(exactly = 0) { repo.cancelarPorGestor(any(), any()) }
    }

    @Test
    fun mensajeMostrado_loLimpia() = runTest {
        coEvery { repo.confirmar(1) } returns Resultado.Exito()
        vm.confirmar(item1)

        vm.mensajeMostrado()

        assertNull(vm.mensaje.value)
    }
}