package cl.therionlabs.espacios.ui.calendario

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.SolicitudDetalle
import cl.therionlabs.espacios.data.repository.GestionSolicitudesRepository
import cl.therionlabs.espacios.detalle
import cl.therionlabs.espacios.domain.EstadoSolicitud
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<GestionSolicitudesRepository>()
    private val lunes = lunesDe(LocalDate.now())

    private fun conFecha(d: SolicitudDetalle, fecha: LocalDate) =
        d.copy(solicitud = d.solicitud.copy(fecha = fecha.toString()))

    private fun TestScope.observar(vm: CalendarioViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect { } }
    }

    @Test
    fun lunesDe_devuelveElLunesDeEsaSemana() {
        // 22/11/2026 es domingo -> su lunes es el 16/11/2026
        assertEquals(LocalDate.of(2026, 11, 16), lunesDe(LocalDate.of(2026, 11, 22)))
        assertEquals(LocalDate.of(2026, 11, 16), lunesDe(LocalDate.of(2026, 11, 16)))
    }

    @Test
    fun semana_tieneSeisDiasYSoloReservasVisibles() = runTest {
        every { repo.observarTodas() } returns flowOf(
            listOf(
                conFecha(detalle(1, 3, 4, EstadoSolicitud.CONFIRMADA), lunes),
                conFecha(detalle(2, 5, 6, EstadoSolicitud.PENDIENTE), lunes.plusDays(2)),
                conFecha(detalle(3, 5, 6, EstadoSolicitud.RECHAZADA), lunes), // no se muestra
                conFecha(detalle(4, 5, 6, EstadoSolicitud.CONFIRMADA), lunes.plusWeeks(1)), // otra semana
            )
        )
        val vm = CalendarioViewModel(repo)
        observar(vm)

        val estado = vm.estado.value
        assertEquals(lunes, estado.inicioSemana)
        assertEquals(lunes.plusDays(5), estado.finSemana)
        assertEquals(6, estado.dias.size)
        assertEquals(listOf(1L), estado.dias[0].reservas.map { it.solicitud.id })
        assertEquals(listOf(2L), estado.dias[2].reservas.map { it.solicitud.id })
        assertEquals(2, estado.dias.sumOf { it.reservas.size })
    }

    @Test
    fun filtroPorRelator_soloMuestraLasSuyas() = runTest {
        every { repo.observarTodas() } returns flowOf(
            listOf(conFecha(detalle(1, 3, 4, EstadoSolicitud.CONFIRMADA), lunes)) // relatorId = 3
        )
        val vm = CalendarioViewModel(repo, relatorId = 4)
        observar(vm)

        assertTrue(vm.estado.value.dias.all { it.reservas.isEmpty() })
    }

    @Test
    fun navegarEntreSemanas() = runTest {
        every { repo.observarTodas() } returns flowOf(emptyList())
        val vm = CalendarioViewModel(repo)
        observar(vm)

        vm.semanaSiguiente()
        assertEquals(lunes.plusWeeks(1), vm.estado.value.inicioSemana)

        vm.semanaAnterior()
        vm.semanaAnterior()
        assertEquals(lunes.minusWeeks(1), vm.estado.value.inicioSemana)

        vm.irAHoy()
        assertEquals(lunes, vm.estado.value.inicioSemana)
    }
}