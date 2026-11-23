package cl.therionlabs.espacios.ui.relator

import cl.therionlabs.espacios.MainDispatcherRule
import cl.therionlabs.espacios.data.local.entity.SolicitudEntity
import cl.therionlabs.espacios.data.repository.Equipo
import cl.therionlabs.espacios.data.repository.RelatorRepository
import cl.therionlabs.espacios.data.repository.Resultado
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.espacio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalCoroutinesApi::class)
class RelatorViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    // relaxUnitFun: las funciones que no devuelven nada (como recargar) no necesitan configurarse
    private val repo = mockk<RelatorRepository>(relaxUnitFun = true)
    private lateinit var vm: RelatorViewModel

    private val sala = espacio(1, "SALA-1")

    @Before
    fun preparar() {
        // El ViewModel pide estos dos Flow al crearse
        every { repo.observarZonas() } returns flowOf(listOf("CTI"))
        every { repo.observarMias() } returns flowOf(emptyList())
        vm = RelatorViewModel(repo)
    }

    // ---------- Apoyo ----------

    // Fecha que cumple las reglas: 20 días desde hoy y nunca domingo
    private fun fechaValida(): LocalDate {
        val fecha = LocalDate.now().plusDays(20)
        return if (fecha.dayOfWeek == DayOfWeek.SUNDAY) fecha.plusDays(1) else fecha
    }

    private fun solicitud(estado: EstadoSolicitud, fecha: LocalDate, modulo: Int = 3) = SolicitudEntity(
        id = 7,
        espacioId = 1,
        relatorId = 3,
        fecha = fecha.toString(),
        moduloInicio = modulo,
        moduloFin = modulo + 1,
        actividad = "Excel Avanzado",
        estado = estado,
    )

    // Deja el formulario de búsqueda listo: fecha válida, módulo 3 y 2 horas (módulos 3-4)
    private fun completarBusqueda() {
        vm.cambiarFecha(fechaValida())
        vm.cambiarModulo(3)
        vm.cambiarHoras(2)
    }

    // ---------- Formulario de búsqueda ----------

    @Test
    fun cambiarFecha_domingo_muestraError() {
        val domingo = LocalDate.now().plusDays(14).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        vm.cambiarFecha(domingo)

        assertEquals("Solo se puede reservar de lunes a sábado", vm.busqueda.value.errorFecha)
    }

    @Test
    fun cambiarFecha_sinAnticipacion_muestraError() {
        vm.cambiarFecha(LocalDate.now().plusDays(3))

        assertEquals("Las reservas se solicitan con al menos 14 días de anticipación", vm.busqueda.value.errorFecha)
    }

    @Test
    fun cambiarHoras_seMantieneEntre1y10() {
        vm.cambiarHoras(0)
        assertEquals(1, vm.busqueda.value.horas)

        vm.cambiarHoras(15)
        assertEquals(10, vm.busqueda.value.horas)
    }

    @Test
    fun alternarEquipo_agregaYQuita() {
        vm.alternarEquipo(Equipo.PROYECTOR)
        assertEquals(setOf(Equipo.PROYECTOR), vm.busqueda.value.equipos)

        vm.alternarEquipo(Equipo.PROYECTOR)
        assertTrue(vm.busqueda.value.equipos.isEmpty())
    }

    // ---------- Buscar ----------

    @Test
    fun buscar_sinFecha_marcaErrorYNoConsulta() = runTest {
        vm.cambiarModulo(3)

        vm.buscar()

        assertEquals("Selecciona una fecha", vm.busqueda.value.errorFecha)
        coVerify(exactly = 0) { repo.buscarDisponibles(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun buscar_conFiltros_mandaTodoAlRepositorio() = runTest {
        coEvery { repo.buscarDisponibles(any(), any(), any(), any(), any(), any()) } returns listOf(sala)
        completarBusqueda()
        vm.cambiarCapacidad("20")
        vm.cambiarZona("CTI")
        vm.alternarEquipo(Equipo.PROYECTOR)

        vm.buscar()

        coVerify { repo.buscarDisponibles(fechaValida(), 3, 4, 20, "CTI", setOf(Equipo.PROYECTOR)) }
        assertEquals(listOf(sala), vm.busqueda.value.resultados)
        assertFalse(vm.busqueda.value.cargando)
    }

    @Test
    fun buscar_sinConexion_muestraMensajeYApagaCarga() = runTest {
        coEvery { repo.buscarDisponibles(any(), any(), any(), any(), any(), any()) } throws IOException("sin red")
        completarBusqueda()

        vm.buscar()

        assertEquals("No se pudo conectar con el servidor", vm.mensaje.value)
        assertFalse(vm.busqueda.value.cargando)
        assertNull(vm.busqueda.value.resultados)
    }

    // ---------- Disponibilidad ----------

    @Test
    fun abrirDisponibilidad_cargaLosModulosOcupados() = runTest {
        coEvery { repo.modulosOcupados(1, fechaValida()) } returns setOf(3, 4)
        vm.cambiarFecha(fechaValida())

        vm.abrirDisponibilidad(sala)

        assertEquals(sala, vm.disponibilidad.value.espacio)
        assertEquals(setOf(3, 4), vm.disponibilidad.value.ocupados)
    }

    @Test
    fun moverDia_haciaElPasado_muestraMensaje() = runTest {
        coEvery { repo.modulosOcupados(any(), any()) } returns emptySet()
        vm.abrirDisponibilidad(sala) // sin fecha elegida parte en hoy

        vm.moverDia(-1)

        assertEquals("Elige una fecha desde hoy en adelante", vm.mensaje.value)
        assertEquals(LocalDate.now(), vm.disponibilidad.value.fecha)
    }

    // ---------- Nueva solicitud ----------

    @Test
    fun enviarSolicitud_sinActividad_marcaErrorYNoEnvia() = runTest {
        completarBusqueda()
        vm.prepararSolicitud(sala)

        vm.enviarSolicitud()

        assertEquals("Ingresa el nombre del curso o actividad", vm.formulario.value.errorActividad)
        coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any()) }
    }

    @Test
    fun enviarSolicitud_ok_quedaEnviada() = runTest {
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns Resultado.Exito()
        completarBusqueda()
        vm.prepararSolicitud(sala)
        vm.cambiarActividad("Excel Avanzado")

        vm.enviarSolicitud()

        coVerify { repo.crear(1, fechaValida(), 3, 4, "Excel Avanzado") }
        assertTrue(vm.formulario.value.enviada)
        assertFalse(vm.formulario.value.enviando)
    }

    @Test
    fun enviarSolicitud_salaOcupada_muestraMensajeDelBackend() = runTest {
        coEvery { repo.crear(any(), any(), any(), any(), any()) } returns
                Resultado.Error("El espacio ya está ocupado en ese horario")
        completarBusqueda()
        vm.prepararSolicitud(sala)
        vm.cambiarActividad("Excel Avanzado")

        vm.enviarSolicitud()

        assertEquals("El espacio ya está ocupado en ese horario", vm.mensaje.value)
        assertFalse(vm.formulario.value.enviada)
    }

    // ---------- Cancelar ----------

    @Test
    fun cancelar_pendiente_avisaQueSeCancelo() = runTest {
        coEvery { repo.cancelar(7) } returns Resultado.Exito()

        vm.cancelar(solicitud(EstadoSolicitud.PENDIENTE, fechaValida()))

        assertEquals("Solicitud cancelada", vm.mensaje.value)
    }

    @Test
    fun cancelar_confirmada_avisaQueEsperaAlCoordinador() = runTest {
        coEvery { repo.cancelar(7) } returns Resultado.Exito()

        vm.cancelar(solicitud(EstadoSolicitud.CONFIRMADA, fechaValida()))

        assertEquals("Solicitud de cancelación enviada al coordinador", vm.mensaje.value)
    }

    @Test
    fun cancelar_confirmadaFueraDePlazo_noLlamaAlBackend() = runTest {
        vm.cancelar(solicitud(EstadoSolicitud.CONFIRMADA, LocalDate.now().minusDays(1)))

        assertEquals("Faltan menos de 24 horas: escribe al coordinador de tu área para cancelar", vm.mensaje.value)
        coVerify(exactly = 0) { repo.cancelar(any()) }
    }

    @Test
    fun cancelar_rechazada_noSePuede() = runTest {
        vm.cancelar(solicitud(EstadoSolicitud.RECHAZADA, fechaValida()))

        assertEquals("Esta solicitud ya no se puede cancelar", vm.mensaje.value)
        coVerify(exactly = 0) { repo.cancelar(any()) }
    }

    // ---------- Confirmar uso y fotos ----------

    @Test
    fun camaraUso_antesDeLaHora_noSeAbre() {
        val abre = vm.puedeAbrirCamaraUso(solicitud(EstadoSolicitud.CONFIRMADA, fechaValida()))

        assertFalse(abre)
        assertEquals("Aún no puedes confirmar: se habilita a la hora de inicio", vm.mensaje.value)
    }

    @Test
    fun camaraUso_vencida_noSeAbreYRecarga() {
        val abre = vm.puedeAbrirCamaraUso(solicitud(EstadoSolicitud.CONFIRMADA, LocalDate.now().minusDays(1)))

        assertFalse(abre)
        assertNotNull(vm.mensaje.value)
        verify { repo.recargar() }
    }

    @Test
    fun fotoInicial_ok_confirmaElUso() = runTest {
        coEvery { repo.confirmarUso(7, any()) } returns Resultado.Exito()

        vm.fotoInicialTomada(solicitud(EstadoSolicitud.CONFIRMADA, LocalDate.now()), "/fotos/reserva_7_antes.jpg")

        assertEquals("Uso confirmado. Recuerda tomar la foto al terminar", vm.mensaje.value)
    }

    @Test
    fun fotoFinal_conError_muestraMensajeDelBackend() = runTest {
        coEvery { repo.registrarFotoDespues(7, any()) } returns
                Resultado.Error("Ya subiste la foto de término de esta reserva")

        vm.fotoFinalTomada(solicitud(EstadoSolicitud.EN_USO, LocalDate.now()), "/fotos/reserva_7_despues.jpg")

        assertEquals("Ya subiste la foto de término de esta reserva", vm.mensaje.value)
    }

    @Test
    fun descargarFoto_entregaLosBytesDelRepositorio() = runTest {
        coEvery { repo.descargarFoto(7, "antes") } returns byteArrayOf(1, 2)

        assertArrayEquals(byteArrayOf(1, 2), vm.descargarFoto(7, "antes"))
    }

    @Test
    fun mensajeMostrado_limpiaElMensaje() {
        vm.mostrarMensaje("Hola")
        vm.mensajeMostrado()

        assertNull(vm.mensaje.value)
    }
}