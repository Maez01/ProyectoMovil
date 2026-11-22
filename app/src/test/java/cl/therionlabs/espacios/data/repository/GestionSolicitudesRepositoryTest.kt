package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.dto.MotivoRequest
import cl.therionlabs.espacios.data.remote.dto.ResultadoConfirmacionDto
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.errorHttp
import cl.therionlabs.espacios.solicitudDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class GestionSolicitudesRepositoryTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = mockk<ReservasApi>()
    private val repo = GestionSolicitudesRepository(api)

    // ---------- Consultas ----------

    @Test
    fun observarPorEstado_convierteADetalle() = runTest {
        coEvery { api.listarSolicitudes(EstadoSolicitud.CONFIRMADA) } returns
                listOf(solicitudDto(1, 3, 4, EstadoSolicitud.CONFIRMADA))

        val lista = repo.observarPorEstado(EstadoSolicitud.CONFIRMADA).first()

        assertEquals(1, lista.size)
        assertEquals("SALA-1", lista[0].espacio.codigo)
        assertEquals("Relator Demo Uno", lista[0].relator.nombre)
        assertEquals(EstadoSolicitud.CONFIRMADA, lista[0].solicitud.estado)
        assertEquals("2026-12-04", lista[0].solicitud.fecha)
    }

    @Test
    fun observarTodas_pideSinFiltro() = runTest {
        coEvery { api.listarSolicitudes(null) } returns emptyList()

        assertTrue(repo.observarTodas().first().isEmpty())
        coVerify { api.listarSolicitudes(null) }
    }

    @Test
    fun observarPendientes_cuentaCoincidencias() = runTest {
        coEvery { api.listarSolicitudes(EstadoSolicitud.PENDIENTE) } returns listOf(
            solicitudDto(1, 3, 5),   // choca con 2 y 3
            solicitudDto(2, 4, 5),   // choca con 1 y 3
            solicitudDto(3, 3, 4),   // choca con 1 y 2
            solicitudDto(4, 10, 11), // no choca con nadie
        )

        val conteo = repo.observarPendientesConCoincidencias().first()
            .associate { (detalle, n) -> detalle.solicitud.id to n }

        assertEquals(mapOf(1L to 2, 2L to 2, 3L to 2, 4L to 0), conteo)
    }

    @Test
    fun observar_sinConexion_listaVacia() = runTest {
        coEvery { api.listarSolicitudes(any()) } throws IOException("sin red")

        assertTrue(repo.observarPorEstado(EstadoSolicitud.PENDIENTE).first().isEmpty())
    }

    @Test
    fun estadoDesconocido_yRelatorSinNombre() = runTest {
        coEvery { api.listarSolicitudes(null) } returns listOf(solicitudDto(1, 1, 1, estado = null, relatorNombre = null))

        val detalle = repo.observarTodas().first()[0]

        assertEquals(EstadoSolicitud.CANCELADA, detalle.solicitud.estado)
        assertEquals("Relator 3", detalle.relator.nombre)
    }

    @Test
    fun accionExitosa_recargaLasListas() = runTest {
        coEvery { api.listarSolicitudes(null) } returns emptyList()
        coEvery { api.aprobarCancelacion(1) } returns solicitudDto(1, 3, 4, EstadoSolicitud.CANCELADA)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repo.observarTodas().collect { } }

        repo.aprobarCancelacion(1)
        advanceUntilIdle()

        coVerify(exactly = 2) { api.listarSolicitudes(null) }
    }

    // ---------- Confirmar y conflictos ----------

    @Test
    fun confirmar_devuelveLasQueChocan() = runTest {
        coEvery { api.confirmarSolicitud(1) } returns ResultadoConfirmacionDto(
            solicitud = solicitudDto(1, 3, 5, EstadoSolicitud.CONFIRMADA),
            enConflicto = listOf(solicitudDto(2, 4, 5)),
        )

        val r = repo.confirmar(1)

        assertTrue(r is Resultado.Exito)
        assertEquals(listOf(2L), (r as Resultado.Exito).enConflicto.map { it.id })
    }

    @Test
    fun confirmar_conTope_devuelveElMensaje() = runTest {
        coEvery { api.confirmarSolicitud(1) } throws
                errorHttp(409, "El espacio ya está confirmado para otra solicitud en ese horario")

        assertEquals(
            Resultado.Error("El espacio ya está confirmado para otra solicitud en ese horario"),
            repo.confirmar(1),
        )
    }

    @Test
    fun resolverConflictos_enviaIdYDecision() = runTest {
        coEvery { api.resolverConflictos(1, true) } returns emptyList()

        assertTrue(repo.resolverConflictos(1, rechazar = true) is Resultado.Exito)
        coVerify { api.resolverConflictos(1, true) }
    }

    // ---------- Rechazar ----------

    @Test
    fun rechazar_sinMotivo_noLlamaAlBackend() = runTest {
        val r = repo.rechazar(1, "   ")

        assertEquals(Resultado.Error("Debes ingresar el motivo del rechazo"), r)
        coVerify(exactly = 0) { api.rechazarSolicitud(any(), any()) }
    }

    @Test
    fun rechazar_enviaElMotivoSinEspacios() = runTest {
        val cuerpo = slot<MotivoRequest>()
        coEvery { api.rechazarSolicitud(1, capture(cuerpo)) } returns solicitudDto(1, 3, 4, EstadoSolicitud.RECHAZADA)

        assertTrue(repo.rechazar(1, "  Sala en mantención  ") is Resultado.Exito)
        assertEquals("Sala en mantención", cuerpo.captured.motivo)
    }

    // ---------- Cancelaciones ----------

    @Test
    fun aprobarCancelacion_ok() = runTest {
        coEvery { api.aprobarCancelacion(1) } returns solicitudDto(1, 3, 4, EstadoSolicitud.CANCELADA)

        assertTrue(repo.aprobarCancelacion(1) is Resultado.Exito)
    }

    @Test
    fun rechazarCancelacion_ok() = runTest {
        coEvery { api.rechazarCancelacion(1) } returns solicitudDto(1, 3, 4, EstadoSolicitud.CONFIRMADA)

        assertTrue(repo.rechazarCancelacion(1) is Resultado.Exito)
    }

    @Test
    fun rechazarCancelacion_sinConexion_devuelveError() = runTest {
        coEvery { api.rechazarCancelacion(1) } throws IOException("sin red")

        assertEquals(Resultado.Error("No se pudo conectar con el servidor"), repo.rechazarCancelacion(1))
    }

    @Test
    fun cancelarPorGestor_sinMotivo_noLlamaAlBackend() = runTest {
        assertEquals(
            Resultado.Error("Debes ingresar el motivo de la cancelación"),
            repo.cancelarPorGestor(1, ""),
        )
        coVerify(exactly = 0) { api.cancelarPorGestor(any(), any()) }
    }

    @Test
    fun cancelarPorGestor_conMotivo_ok() = runTest {
        coEvery { api.cancelarPorGestor(1, MotivoRequest("Relator con licencia")) } returns
                solicitudDto(1, 3, 4, EstadoSolicitud.CANCELADA)

        assertTrue(repo.cancelarPorGestor(1, " Relator con licencia ") is Resultado.Exito)
    }

    // ---------- Fotos ----------

    @Test
    fun descargarFoto_devuelveLosBytes() = runTest {
        coEvery { api.descargarFoto(5, "despues") } returns byteArrayOf(9, 8).toResponseBody()

        assertArrayEquals(byteArrayOf(9, 8), repo.descargarFoto(5, "despues"))
    }

    @Test
    fun descargarFoto_conError_devuelveNull() = runTest {
        coEvery { api.descargarFoto(5, "despues") } throws errorHttp(404, "Esta reserva no tiene foto de término")

        assertNull(repo.descargarFoto(5, "despues"))
    }
}