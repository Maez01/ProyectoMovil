package cl.therionlabs.espacios.ui.coordinador

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.EspacioEntity
import cl.therionlabs.espacios.data.repository.EspacioRepository
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.espacio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FormularioEspacioViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<EspacioRepository>()

    private fun llenarFormulario(vm: FormularioEspacioViewModel) {
        vm.cambiarCodigo(" LAB-9 ")
        vm.cambiarZona(" CTI ")
        vm.cambiarCapacidad("20")
        vm.cambiarComputadores("")
    }

    // ---------- Espacio nuevo ----------

    @Test
    fun nuevo_partesVacioYNoConsultaAlBackend() = runTest {
        val vm = FormularioEspacioViewModel(repo, espacioId = null)

        assertFalse(vm.estado.value.esEdicion)
        assertEquals("", vm.estado.value.codigo)
        coVerify(exactly = 0) { repo.obtenerPorId(any()) }
    }

    @Test
    fun guardar_camposVacios_marcaErroresYNoGuarda() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)

        vm.guardar()

        val e = vm.estado.value
        assertEquals("El código es obligatorio", e.errorCodigo)
        assertEquals("La zona es obligatoria", e.errorZona)
        assertEquals("Ingresa la capacidad", e.errorCapacidad)
        assertEquals("Revisa los campos marcados en rojo", vm.mensaje.value)
        coVerify(exactly = 0) { repo.guardar(any()) }
    }

    @Test
    fun guardar_capacidadCero_marcaError() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)
        llenarFormulario(vm)
        vm.cambiarCapacidad("0")

        vm.guardar()

        assertEquals("La capacidad debe ser mayor a 0", vm.estado.value.errorCapacidad)
    }

    @Test
    fun camposNumericos_soloAceptanHastaTresDigitos() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)

        vm.cambiarCapacidad("12a345")
        vm.cambiarComputadores("x5")

        assertEquals("123", vm.estado.value.capacidad)
        assertEquals("5", vm.estado.value.cantidadComputadores)
    }

    @Test
    fun alEscribir_seBorraElErrorDelCampo() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)
        vm.guardar()

        vm.cambiarCodigo("A")
        vm.cambiarZona("B")
        vm.cambiarCapacidad("1")

        assertNull(vm.estado.value.errorCodigo)
        assertNull(vm.estado.value.errorZona)
        assertNull(vm.estado.value.errorCapacidad)
    }

    @Test
    fun interruptores_cambianEquipamiento() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)

        vm.cambiarProyector(true)
        vm.cambiarClimatizacion(true)

        assertTrue(vm.estado.value.tieneProyector)
        assertTrue(vm.estado.value.tieneClimatizacion)
    }

    @Test
    fun guardar_nuevo_enviaDatosLimpiosYTermina() = runTest {
        val enviado = slot<EspacioEntity>()
        coEvery { repo.guardar(capture(enviado)) } returns Resultado.Exito()
        val vm = FormularioEspacioViewModel(repo, null)
        llenarFormulario(vm)

        vm.guardar()

        assertEquals(0L, enviado.captured.id)
        assertEquals("LAB-9", enviado.captured.codigo)
        assertEquals("CTI", enviado.captured.zona)
        assertEquals(20, enviado.captured.capacidad)
        assertEquals(0, enviado.captured.cantidadComputadores)
        assertTrue(enviado.captured.activo)
        assertTrue(vm.guardado.value)
        assertFalse(vm.estado.value.guardando)
        assertEquals("Espacio creado", vm.mensaje.value)
    }

    @Test
    fun guardar_conErrorDelBackend_loMuestraEnElCodigo() = runTest {
        coEvery { repo.guardar(any()) } returns Resultado.Error("Ya existe un espacio con el código LAB-9")
        val vm = FormularioEspacioViewModel(repo, null)
        llenarFormulario(vm)

        vm.guardar()

        assertEquals("Ya existe un espacio con el código LAB-9", vm.estado.value.errorCodigo)
        assertEquals("Ya existe un espacio con el código LAB-9", vm.mensaje.value)
        assertFalse(vm.guardado.value)
        assertFalse(vm.estado.value.guardando)
    }

    // ---------- Editar ----------

    @Test
    fun editar_cargaLosDatosDelEspacio() = runTest {
        coEvery { repo.obtenerPorId(7) } returns espacio(7, "A-201", zona = "Edificio A")

        val vm = FormularioEspacioViewModel(repo, 7)

        val e = vm.estado.value
        assertTrue(e.esEdicion)
        assertEquals("A-201", e.codigo)
        assertEquals("Edificio A", e.zona)
        assertEquals("30", e.capacidad)
        assertEquals("0", e.cantidadComputadores)
    }

    @Test
    fun editar_espacioInexistente_quedaVacio() = runTest {
        coEvery { repo.obtenerPorId(99) } returns null

        val vm = FormularioEspacioViewModel(repo, 99)

        assertEquals("", vm.estado.value.codigo)
    }

    @Test
    fun editar_guardar_mantieneIdYEstadoActivo() = runTest {
        coEvery { repo.obtenerPorId(7) } returns espacio(7, "A-201", activo = false)
        val enviado = slot<EspacioEntity>()
        coEvery { repo.guardar(capture(enviado)) } returns Resultado.Exito()
        val vm = FormularioEspacioViewModel(repo, 7)
        vm.cambiarCapacidad("45")

        vm.guardar()

        assertEquals(7L, enviado.captured.id)
        assertFalse(enviado.captured.activo)
        assertEquals(45, enviado.captured.capacidad)
        assertEquals("Espacio actualizado", vm.mensaje.value)
    }

    @Test
    fun mensajeMostrado_loLimpia() = runTest {
        val vm = FormularioEspacioViewModel(repo, null)
        vm.guardar()

        vm.mensajeMostrado()

        assertNull(vm.mensaje.value)
    }
}