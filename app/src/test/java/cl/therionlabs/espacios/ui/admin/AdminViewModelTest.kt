package cl.therionlabs.espacios.ui.admin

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
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<GestionSolicitudesRepository>()

    private fun conFecha(d: SolicitudDetalle, fecha: LocalDate) =
        d.copy(solicitud = d.solicitud.copy(fecha = fecha.toString()))

    // resumen usa WhileSubscribed: necesita a alguien "mirando" para calcularse
    private fun TestScope.observar(vm: AdminViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.resumen.collect { } }
    }

    @Test
    fun resumen_cuentaCadaIndicador() = runTest {
        every { repo.observarTodas() } returns flowOf(
            listOf(
                detalle(1, 3, 5, EstadoSolicitud.PENDIENTE),   // choca con la 2
                detalle(2, 4, 5, EstadoSolicitud.PENDIENTE),   // choca con la 1
                detalle(3, 10, 11, EstadoSolicitud.PENDIENTE), // no choca
                detalle(4, 3, 4, EstadoSolicitud.EN_CONFLICTO),
                detalle(5, 3, 4, EstadoSolicitud.NO_UTILIZADA),
                conFecha(detalle(6, 3, 4, EstadoSolicitud.CONFIRMADA), LocalDate.now()),
                detalle(7, 3, 4, EstadoSolicitud.RECHAZADA),
            )
        )
        val vm = AdminViewModel(repo)
        observar(vm)

        val resumen = vm.resumen.value
        assertEquals(3, resumen.pendientes)
        assertEquals(3, resumen.enConflicto) // 2 pendientes que chocan + 1 en espera
        assertEquals(1, resumen.noUtilizadas)
        assertEquals(1, resumen.reservasHoy)
        assertEquals(listOf(1L, 2L, 3L), resumen.porRevisar.map { it.solicitud.id })
    }

    @Test
    fun sinSolicitudes_todoEnCero() = runTest {
        every { repo.observarTodas() } returns flowOf(emptyList())
        val vm = AdminViewModel(repo)
        observar(vm)

        assertEquals(ResumenAdmin(), vm.resumen.value)
    }
}