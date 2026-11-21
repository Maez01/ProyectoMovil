package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.remote.ReservasApi
import cl.therionlabs.espacios.data.remote.dto.EspacioDto
import cl.therionlabs.espacios.errorHttp
import cl.therionlabs.espacios.espacio
import cl.therionlabs.espacios.espacioDto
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class EspacioRepositoryTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val api = mockk<ReservasApi>()
    private val repo = EspacioRepository(api)

    // ---------- observarTodos ----------

    @Test
    fun observarTodos_convierteLosDtoDelBackend() = runTest {
        coEvery { api.listarEspacios() } returns listOf(espacioDto(1, "CTI-101"), espacioDto(2, "A-201", activo = false))

        val lista = repo.observarTodos().first()

        assertEquals(listOf("CTI-101", "A-201"), lista.map { it.codigo })
        assertFalse(lista[1].activo)
        assertNull(repo.error.value)
    }

    @Test
    fun observarTodos_sinConexion_listaVaciaYError() = runTest {
        coEvery { api.listarEspacios() } throws IOException("sin red")

        val lista = repo.observarTodos().first()

        assertTrue(lista.isEmpty())
        assertEquals("No se pudo conectar con el servidor", repo.error.value)
    }

    @Test
    fun guardar_recargaLaLista() = runTest {
        coEvery { api.listarEspacios() } returnsMany listOf(
            listOf(espacioDto(1, "CTI-101")),
            listOf(espacioDto(1, "CTI-101"), espacioDto(2, "NUEVA")),
        )
        coEvery { api.crearEspacio(any()) } answers { firstArg() }
        val emitidas = mutableListOf<List<EspacioEntity>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repo.observarTodos().collect { emitidas.add(it) }
        }

        repo.guardar(espacio(0, "NUEVA"))
        advanceUntilIdle()

        assertEquals(2, emitidas.size)
        assertEquals(2, emitidas.last().size)
    }

    // ---------- obtenerPorId ----------

    @Test
    fun obtenerPorId_existente() = runTest {
        coEvery { api.obtenerEspacio(5) } returns espacioDto(5, "LAB-5")

        assertEquals("LAB-5", repo.obtenerPorId(5)?.codigo)
    }

    @Test
    fun obtenerPorId_conError_devuelveNull() = runTest {
        coEvery { api.obtenerEspacio(99) } throws errorHttp(404, "El espacio 99 no existe")

        assertNull(repo.obtenerPorId(99))
    }

    // ---------- guardar ----------

    @Test
    fun guardar_nuevo_llamaACrearSinId() = runTest {
        val enviado = slot<EspacioDto>()
        coEvery { api.crearEspacio(capture(enviado)) } answers { firstArg() }

        val r = repo.guardar(espacio(0, "LAB-9"))

        assertTrue(r is Resultado.Exito)
        assertNull(enviado.captured.id)
        assertEquals("LAB-9", enviado.captured.codigo)
    }

    @Test
    fun guardar_existente_llamaAActualizar() = runTest {
        coEvery { api.actualizarEspacio(7, any()) } answers { secondArg() }

        val r = repo.guardar(espacio(7, "A-201"))

        assertTrue(r is Resultado.Exito)
        coVerify { api.actualizarEspacio(7, match { it.id == 7L && it.codigo == "A-201" }) }
        coVerify(exactly = 0) { api.crearEspacio(any()) }
    }

    @Test
    fun guardar_codigoRepetido_devuelveElMensajeDelBackend() = runTest {
        coEvery { api.crearEspacio(any()) } throws errorHttp(409, "Ya existe un espacio con el código CTI-101")

        val r = repo.guardar(espacio(0, "CTI-101"))

        assertEquals(Resultado.Error("Ya existe un espacio con el código CTI-101"), r)
    }

    // ---------- cambiarActivo ----------

    @Test
    fun cambiarActivo_enviaElValorContrario() = runTest {
        coEvery { api.cambiarActivoEspacio(3, false) } returns espacioDto(3, "B-AUDITORIO", activo = false)

        repo.cambiarActivo(espacio(3, "B-AUDITORIO", activo = true))

        coVerify { api.cambiarActivoEspacio(3, false) }
    }
}