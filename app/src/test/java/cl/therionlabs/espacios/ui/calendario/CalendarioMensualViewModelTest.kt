package cl.therionlabs.espacios.ui.calendario

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.detalle
import cl.therionlabs.espacios.domain.EstadoSolicitud
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import cl.therionlabs.espacios.data.repository.FeriadoRepository
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioMensualViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<GestionSolicitudesRepository>()
    private val feriadoRepo = mockk<FeriadoRepository>()

    private val mesActual = YearMonth.now()
    private val dia10 = mesActual.atDay(10)
    private val dia20 = mesActual.atDay(20)

    private fun conFecha(d: SolicitudDetalle, fecha: LocalDate) =
        d.copy(solicitud = d.solicitud.copy(fecha = fecha.toString()))

    private fun TestScope.crear(): CalendarioMensualViewModel {
        val vm = CalendarioMensualViewModel(repo, feriadoRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect { } }
        return vm
    }

    private fun prepararDatos() {
        every { repo.observarTodas() } returns flowOf(
            listOf(
                conFecha(detalle(1, 5, 6, EstadoSolicitud.CONFIRMADA), dia10),
                conFecha(detalle(2, 3, 4, EstadoSolicitud.PENDIENTE), dia10),
                conFecha(detalle(3, 3, 4, EstadoSolicitud.CONFIRMADA), dia20),
            )
        )
        coEvery { feriadoRepo.feriadosDe(any()) } returns mapOf(dia20 to "Feriado de prueba")
    }

    @Test
    fun agruparPorDia_filtraOrdenaYAgrupa() {
        val lista = listOf(
            conFecha(detalle(1, 5, 6, EstadoSolicitud.CONFIRMADA), dia10),
            conFecha(detalle(2, 3, 4, EstadoSolicitud.PENDIENTE), dia10),
            conFecha(detalle(3, 3, 4, EstadoSolicitud.RECHAZADA), dia10),               // estado no visible
            conFecha(detalle(4, 3, 4, EstadoSolicitud.CONFIRMADA), dia10.plusMonths(1)), // otro mes
            detalle(5, 3, 4, EstadoSolicitud.CONFIRMADA).let {
                it.copy(solicitud = it.solicitud.copy(fecha = "fecha-mala"))             // fecha inválida
            },
        )

        val porDia = agruparPorDia(mesActual, lista)

        assertEquals(setOf(dia10), porDia.keys)
        // Ordenadas por módulo de inicio: primero la 2 (módulo 3) y después la 1 (módulo 5)
        assertEquals(listOf(2L, 1L), porDia.getValue(dia10).map { it.solicitud.id })
    }

    @Test
    fun estado_traeReservasYFeriadosDelMes() = runTest {
        prepararDatos()
        val vm = crear()

        val estado = vm.estado.value
        assertEquals(mesActual, estado.mes)
        assertEquals(2, estado.reservasPorDia.getValue(dia10).size)
        assertEquals("Feriado de prueba", estado.feriados[dia20])
    }

    @Test
    fun seleccionarDia_muestraSusReservasYSuFeriado() = runTest {
        prepararDatos()
        val vm = crear()

        vm.seleccionarDia(dia10)
        assertEquals(listOf(2L, 1L), vm.estado.value.reservasDelDia.map { it.solicitud.id })
        assertNull(vm.estado.value.feriadoDelDia)

        vm.seleccionarDia(dia20)
        assertEquals("Feriado de prueba", vm.estado.value.feriadoDelDia)
    }

    @Test
    fun cambiarDeMes_seleccionaElDiaUno() = runTest {
        prepararDatos()
        val vm = crear()

        vm.mesSiguiente()
        assertEquals(mesActual.plusMonths(1), vm.estado.value.mes)
        assertEquals(mesActual.plusMonths(1).atDay(1), vm.estado.value.diaSeleccionado)
        assertTrue(vm.estado.value.reservasPorDia.isEmpty()) // las reservas de prueba son del mes actual

        vm.mesAnterior()
        vm.mesAnterior()
        assertEquals(mesActual.minusMonths(1), vm.estado.value.mes)

        vm.irAHoy()
        assertEquals(mesActual, vm.estado.value.mes)
        assertEquals(LocalDate.now(), vm.estado.value.diaSeleccionado)
    }

    @Test
    fun volverAlMesActual_seleccionaHoy() = runTest {
        prepararDatos()
        val vm = crear()

        vm.mesSiguiente()
        vm.mesAnterior()

        assertEquals(LocalDate.now(), vm.estado.value.diaSeleccionado)
    }
}