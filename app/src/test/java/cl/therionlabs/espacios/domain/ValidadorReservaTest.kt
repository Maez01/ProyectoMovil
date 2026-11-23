package cl.therionlabs.espacios.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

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
}