package cl.therionlabs.espacios.ui.coordinador

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.espacio
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<EspacioRepository>()
    private lateinit var vm: CatalogoViewModel
    private val errorRepo = MutableStateFlow<String?>(null)

    @Before
    fun preparar() {
        every { repo.observarTodos() } returns flowOf(
            listOf(
                espacio(1, "CTI-101", zona = "CTI"),
                espacio(2, "A-201", zona = "Edificio A"),
                espacio(3, "B-AUDITORIO", zona = "Edificio B"),
            )
        )
        every { repo.error } returns errorRepo

        vm = CatalogoViewModel(repo)
    }

    // espacios usa WhileSubscribed: necesita a alguien "mirando" para calcularse
    private fun TestScope.observar() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.espacios.collect { } }
    }

    @Test
    fun sinBusqueda_muestraTodos() = runTest {
        observar()

        assertEquals(3, vm.espacios.value.size)
    }

    @Test
    fun buscaPorCodigo_sinImportarMayusculas() = runTest {
        observar()

        vm.cambiarBusqueda("a-2")

        assertEquals("a-2", vm.busqueda.value)
        assertEquals(listOf("A-201"), vm.espacios.value.map { it.codigo })
    }

    @Test
    fun buscaPorZona() = runTest {
        observar()

        vm.cambiarBusqueda("edificio")

        assertEquals(listOf("A-201", "B-AUDITORIO"), vm.espacios.value.map { it.codigo })
    }

    @Test
    fun busquedaConSoloEspacios_muestraTodos() = runTest {
        observar()

        vm.cambiarBusqueda("   ")

        assertEquals(3, vm.espacios.value.size)
    }

    @Test
    fun cambiarActivo_espacioActivo_avisaDesactivado() = runTest {
        coEvery { repo.cambiarActivo(any()) } just Runs

        vm.cambiarActivo(espacio(1, "CTI-101", activo = true))

        assertEquals("CTI-101 desactivado", vm.mensaje.value)
    }

    @Test
    fun cambiarActivo_espacioInactivo_avisaActivado() = runTest {
        coEvery { repo.cambiarActivo(any()) } just Runs

        vm.cambiarActivo(espacio(1, "CTI-101", activo = false))

        assertEquals("CTI-101 activado", vm.mensaje.value)
    }

    @Test
    fun cambiarActivo_conError_avisaQueNoSePudo() = runTest {
        coEvery { repo.cambiarActivo(any()) } throws RuntimeException("sin red")

        vm.cambiarActivo(espacio(1, "CTI-101"))

        assertEquals("No se pudo cambiar el estado de CTI-101", vm.mensaje.value)
    }

    @Test
    fun mensajeMostrado_loLimpia() = runTest {
        coEvery { repo.cambiarActivo(any()) } just Runs
        vm.cambiarActivo(espacio(1, "CTI-101"))

        vm.mensajeMostrado()

        assertNull(vm.mensaje.value)
    }

    @Test
    fun errorDelRepositorio_seMuestraEnLaPantalla() = runTest {
        errorRepo.value = "No se pudo conectar con el servidor"

        assertEquals("No se pudo conectar con el servidor", vm.error.value)
    }

    @Test
    fun reintentar_pideRecargarAlRepositorio() = runTest {
        every { repo.recargar() } just Runs

        vm.reintentar()

        verify { repo.recargar() }
    }
}