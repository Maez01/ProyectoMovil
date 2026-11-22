package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.dto.NuevaSolicitudRequest
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.errorHttp
import cl.therionlabs.espacios.solicitudDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class RelatorRepositoryTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = mockk<ReservasApi>()

    // La base local todavía se pide en el constructor; aquí no se usa
    private val repo = RelatorRepository(mockk(relaxed = true), api)

    @Test
    fun observarMias_convierteADetalle() = runTest {
        coEvery { api.misSolicitudes() } returns listOf(solicitudDto(1, 3, 4, EstadoSolicitud.CONFIRMADA))

        val lista = repo.observarMias().first()

        assertEquals(1, lista.size)
        assertEquals("SALA-1", lista[0].espacio.codigo)
        assertEquals(EstadoSolicitud.CONFIRMADA, lista[0].solicitud.estado)
    }

    @Test
    fun crear_mandaLosDatosDelFormulario() = runTest {
        val enviado = slot<NuevaSolicitudRequest>()
        coEvery { api.crearSolicitud(capture(enviado)) } returns solicitudDto(10, 3, 4)
        coEvery { api.misSolicitudes() } returns emptyList()

        val resultado = repo.crear(1, LocalDate.of(2026, 12, 7), 3, 4, "  Excel Avanzado ")

        assertTrue(resultado is Resultado.Exito)
        assertEquals(NuevaSolicitudRequest(1, "2026-12-07", 3, 4, "Excel Avanzado"), enviado.captured)
    }

    @Test
    fun crear_salaOcupada_devuelveElMensajeDelBackend() = runTest {
        coEvery { api.crearSolicitud(any()) } throws errorHttp(409, "El espacio ya está ocupado en ese horario")

        val resultado = repo.crear(1, LocalDate.of(2026, 12, 7), 3, 4, "Excel")

        assertEquals(Resultado.Error("El espacio ya está ocupado en ese horario"), resultado)
    }

    @Test
    fun cancelar_llamaAlBackendConElId() = runTest {
        coEvery { api.cancelarSolicitud(7) } returns solicitudDto(7, 3, 4, EstadoSolicitud.CANCELADA)

        assertTrue(repo.cancelar(7) is Resultado.Exito)
        coVerify { api.cancelarSolicitud(7) }
    }
}