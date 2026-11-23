package cl.therionlabs.espacios.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import cl.therionlabs.espacios.domain.EstadoSolicitud
import cl.therionlabs.espacios.domain.ModulosHorarios

enum class VentanaUso { ANTES, ABIERTA, VENCIDA }


object ValidadorReserva {

    const val DIAS_ANTICIPACION = 14L
    const val MAX_ACTIVIDAD = 100
    const val MINUTOS_CONFIRMACION = 15L
    const val HORAS_LIMITE_CANCELACION = 24L

    fun validarFecha(fecha: LocalDate?, hoy: LocalDate = LocalDate.now()): String? = when {
        fecha == null -> "Selecciona una fecha"
        fecha.isBefore(hoy.plusDays(DIAS_ANTICIPACION)) ->
            "Las reservas se solicitan con al menos 14 días de anticipación"
        fecha.dayOfWeek == DayOfWeek.SUNDAY -> "Solo se puede reservar de lunes a sábado"
        else -> null
    }

    fun validarModulos(moduloInicio: Int?, horas: Int): String? {
        if (moduloInicio == null) return "Selecciona el módulo de inicio"
        if (horas < 1) return "La duración mínima es 1 hora académica"
        val fin = ModulosHorarios.moduloFin(moduloInicio, horas)
        return if (ModulosHorarios.porNumero(moduloInicio) == null || ModulosHorarios.porNumero(fin) == null)
            "Fuera del horario de clases (08:01 a 22:50)"
        else null
    }

    fun validarActividad(texto: String): String? = when {
        texto.isBlank() -> "Ingresa el nombre del curso o actividad"
        texto.length > MAX_ACTIVIDAD -> "Máximo $MAX_ACTIVIDAD caracteres"
        else -> null
    }

    fun validarCapacidad(texto: String): String? {
        if (texto.isBlank()) return null
        val numero = texto.toIntOrNull()
        return if (numero == null || numero <= 0) "Debe ser un número entero mayor a 0" else null
    }

    fun seCruzan(inicio1: Int, fin1: Int, inicio2: Int, fin2: Int): Boolean =
        inicio1 <= fin2 && inicio2 <= fin1

    fun ventanaUso(fecha: LocalDate, moduloInicio: Int, ahora: LocalDateTime = LocalDateTime.now()): VentanaUso {
        val horaInicio = ModulosHorarios.porNumero(moduloInicio)?.inicio ?: return VentanaUso.VENCIDA
        val inicio = LocalDateTime.of(fecha, horaInicio)
        return when {
            ahora.isBefore(inicio) -> VentanaUso.ANTES
            ahora.isAfter(inicio.plusMinutes(MINUTOS_CONFIRMACION)) -> VentanaUso.VENCIDA
            else -> VentanaUso.ABIERTA
        }
    }

    // Pendiente o en espera: hasta antes del inicio. Confirmada: solo con más de 24 h de anticipación
    // (después el relator debe escribir al coordinador). Mismas reglas que el backend.
    fun puedeCancelar(
        estado: EstadoSolicitud,
        fecha: LocalDate,
        moduloInicio: Int,
        ahora: LocalDateTime = LocalDateTime.now(),
    ): Boolean {
        val horaInicio = ModulosHorarios.porNumero(moduloInicio)?.inicio ?: return false
        val inicio = LocalDateTime.of(fecha, horaInicio)
        return when (estado) {
            EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_CONFLICTO -> ahora.isBefore(inicio)
            EstadoSolicitud.CONFIRMADA -> !ahora.plusHours(HORAS_LIMITE_CANCELACION).isAfter(inicio)
            else -> false
        }
    }

    fun puedeSubirFotoDespues(estado: EstadoSolicitud, fotoAntes: String?, fotoDespues: String?): Boolean =
        estado == EstadoSolicitud.EN_USO && fotoAntes != null && fotoDespues == null
}