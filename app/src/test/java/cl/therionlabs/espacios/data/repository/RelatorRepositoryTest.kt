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
import cl.therionlabs.espacios.data.remote.dto.BloqueOcupadoDto
import cl.therionlabs.espacios.espacioDto
import okhttp3.MultipartBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RelatorRepositoryTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = mockk<ReservasApi>()

    // La base local todavía se pide en el constructor; aquí no se usa
    private val repo = RelatorRepository(api)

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

    // ---------- Búsqueda y disponibilidad ----------

    @Test
    fun buscarDisponibles_descartaOcupadasEInactivas() = runTest {
        coEvery { api.listarEspacios() } returns listOf(
            espacioDto(1, "SALA-1"),                 // ocupada en módulos 3-4
            espacioDto(2, "SALA-2"),                 // libre
            espacioDto(3, "SALA-3", activo = false), // inactiva
        )
        coEvery { api.ocupadas("2026-12-07", null) } returns listOf(BloqueOcupadoDto(1, "2026-12-07", 3, 4))

        val libres = repo.buscarDisponibles(LocalDate.of(2026, 12, 7), 4, 5, null, null, emptySet())

        assertEquals(listOf(2L), libres.map { it.id })
    }

    @Test
    fun modulosOcupados_expandeLosBloques() = runTest {
        coEvery { api.ocupadas("2026-12-07", 1) } returns listOf(
            BloqueOcupadoDto(1, "2026-12-07", 3, 4),
            BloqueOcupadoDto(1, "2026-12-07", 7, 7),
        )

        assertEquals(setOf(3, 4, 7), repo.modulosOcupados(1, LocalDate.of(2026, 12, 7)))
    }

    // ---------- Fotos ----------

    @Test
    fun confirmarUso_subeLaFotoEnElCampoFoto() = runTest {
        val archivo = File.createTempFile("sala", ".jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3))
            deleteOnExit()
        }
        val parte = slot<MultipartBody.Part>()
        coEvery { api.confirmarUso(7, capture(parte)) } returns solicitudDto(7, 3, 4, EstadoSolicitud.EN_USO)
        coEvery { api.misSolicitudes() } returns emptyList()

        assertTrue(repo.confirmarUso(7, archivo) is Resultado.Exito)
        assertTrue(parte.captured.headers!!["Content-Disposition"]!!.contains("name=\"foto\""))
    }

    @Test
    fun confirmarUso_fueraDeHorario_devuelveElMensajeDelBackend() = runTest {
        val archivo = File.createTempFile("sala", ".jpg").apply { deleteOnExit() }
        coEvery { api.confirmarUso(7, any()) } throws
                errorHttp(409, "Aún no puedes confirmar: se habilita a la hora de inicio")

        assertEquals(
            Resultado.Error("Aún no puedes confirmar: se habilita a la hora de inicio"),
            repo.confirmarUso(7, archivo),
        )
    }

    @Test
    fun descargarFoto_devuelveLosBytes() = runTest {
        coEvery { api.descargarFoto(7, "antes") } returns byteArrayOf(4, 5).toResponseBody()

        assertArrayEquals(byteArrayOf(4, 5), repo.descargarFoto(7, "antes"))
    }

    @Test
    fun descargarFoto_sinConexion_devuelveNull() = runTest {
        coEvery { api.descargarFoto(7, "antes") } throws IOException("sin red")

        assertNull(repo.descargarFoto(7, "antes"))
    }
}