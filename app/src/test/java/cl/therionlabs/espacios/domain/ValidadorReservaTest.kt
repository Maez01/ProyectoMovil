package cl.therionlabs.espacios.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull

class ValidadorReservaTest {

    // Reserva el 07-12 en el módulo 3 (parte a las 09:31)
    private val fecha = LocalDate.of(2026, 12, 7)

    @Test
    fun confirmada_conMasDe24Horas_sePuedeCancelar() {
        val ahora = LocalDateTime.of(2026, 12, 5, 9, 0)
        assertTrue(ValidadorReserva.puedeCancelar(EstadoSolicitud.CONFIRMADA, fecha, 3, ahora))
    }

    @Test
    fun confirmada_conMenosDe24Horas_noSePuedeCancelar() {
        val ahora = LocalDateTime.of(2026, 12, 6, 20, 0) // faltan ~13 horas
        assertFalse(ValidadorReserva.puedeCancelar(EstadoSolicitud.CONFIRMADA, fecha, 3, ahora))
    }

    @Test
    fun enEspera_sePuedeCancelarHastaElInicio() {
        val ahora = LocalDateTime.of(2026, 12, 7, 9, 0)
        assertTrue(ValidadorReserva.puedeCancelar(EstadoSolicitud.EN_CONFLICTO, fecha, 3, ahora))
    }

    @Test
    fun enUso_noSePuedeCancelar() {
        val ahora = LocalDateTime.of(2026, 12, 1, 9, 0)
        assertFalse(ValidadorReserva.puedeCancelar(EstadoSolicitud.EN_USO, fecha, 3, ahora))
    }

    // ---------- Fecha ----------

    private val hoy = LocalDate.of(2026, 11, 20) // viernes

    @Test
    fun fecha_conAnticipacionYNoDomingo_esValida() {
        assertNull(ValidadorReserva.validarFecha(LocalDate.of(2026, 12, 4), hoy))
    }

    @Test
    fun fecha_nulaOSinAnticipacionODomingo_daError() {
        assertNotNull(ValidadorReserva.validarFecha(null, hoy))
        assertNotNull(ValidadorReserva.validarFecha(LocalDate.of(2026, 12, 3), hoy)) // 13 días
        assertNotNull(ValidadorReserva.validarFecha(LocalDate.of(2026, 12, 6), hoy)) // domingo
    }

    // ---------- Módulos, actividad y capacidad ----------

    @Test
    fun modulos_dentroDelHorario_sonValidos() {
        assertNull(ValidadorReserva.validarModulos(19, 2)) // módulos 19-20
    }

    @Test
    fun modulos_sinInicioOFueraDelHorario_danError() {
        assertNotNull(ValidadorReserva.validarModulos(null, 1))
        assertNotNull(ValidadorReserva.validarModulos(20, 2)) // terminaría en el módulo 21
    }

    @Test
    fun actividad_vaciaOMuyLarga_daError() {
        assertNotNull(ValidadorReserva.validarActividad("   "))
        assertNotNull(ValidadorReserva.validarActividad("a".repeat(101)))
        assertNull(ValidadorReserva.validarActividad("Excel Avanzado"))
    }

    @Test
    fun capacidad_vaciaEsOpcional_yCeroOTextoDanError() {
        assertNull(ValidadorReserva.validarCapacidad(""))
        assertNull(ValidadorReserva.validarCapacidad("25"))
        assertNotNull(ValidadorReserva.validarCapacidad("0"))
        assertNotNull(ValidadorReserva.validarCapacidad("veinte"))
    }

    // ---------- Ventana de 15 minutos y foto de término ----------

    @Test
    fun ventanaUso_antesAbiertaYVencida() {
        // Módulo 3 del 07-12 parte a las 09:31
        assertEquals(VentanaUso.ANTES, ValidadorReserva.ventanaUso(fecha, 3, LocalDateTime.of(2026, 12, 7, 9, 30)))
        assertEquals(VentanaUso.ABIERTA, ValidadorReserva.ventanaUso(fecha, 3, LocalDateTime.of(2026, 12, 7, 9, 40)))
        assertEquals(VentanaUso.VENCIDA, ValidadorReserva.ventanaUso(fecha, 3, LocalDateTime.of(2026, 12, 7, 9, 50)))
    }

    @Test
    fun fotoDespues_soloConReservaEnUsoYFotoInicial() {
        assertTrue(ValidadorReserva.puedeSubirFotoDespues(EstadoSolicitud.EN_USO, "antes.jpg", null))
        assertFalse(ValidadorReserva.puedeSubirFotoDespues(EstadoSolicitud.EN_USO, null, null))
        assertFalse(ValidadorReserva.puedeSubirFotoDespues(EstadoSolicitud.EN_USO, "antes.jpg", "despues.jpg"))
        assertFalse(ValidadorReserva.puedeSubirFotoDespues(EstadoSolicitud.CONFIRMADA, "antes.jpg", null))
    }

    @Test
    fun seCruzan_compartenAlMenosUnModulo() {
        assertTrue(ValidadorReserva.seCruzan(3, 4, 4, 5))
        assertFalse(ValidadorReserva.seCruzan(3, 4, 5, 6))
    }
}