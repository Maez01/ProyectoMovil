package cl.therionlabs.espacios.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

enum class VentanaUso {ANTES, ABIERTA, VENCIDA}

object ValidadorReserva{
    const val DIAS_ANTICIPACION = 14L
    const val MAX_ACTIVIDAD = 100
    const val MINUTOS_CONFIRMACION = 15L

    fun validarFecha(fecha: LocalDate?, hoy: LocalDate = LocalDate.now()): String? = when{
        fecha == null -> "Selecciona una fecha"
        fecha.isBefore(hoy.plusDays(DIAS_ANTICIPACION)) ->
            "Las reservas se solicitan con al menos 14 dias de anticipacion."
        fecha.dayOfWeek == DayOfWeek.SUNDAY -> "solo se puede reservar de lunes a sabado."
        else -> null
    }

    fun validarModulos(moduloInicio: Int?, horas: Int): String?{
        if (moduloInicio == null) return "Selecciona un modulo de inicio"
        if (horas<1) return "La duracion minima es de 1 hora academica"
        val fin = ModulosHorarios.moduloFin(moduloInicio, horas)
        return  if (ModulosHorarios.porNumero(moduloInicio)==null || ModulosHorarios.porNumero(fin)==null)
            "Fuera del horario de clases (08:00-22:50)"
        else null
    }

    fun validarActividad(texto: String): String? = when{
        texto.isBlank()->"Ingresa el nombre del curso o actividad."
        texto.length>MAX_ACTIVIDAD -> "Maximo $MAX_ACTIVIDAD caracteres."
        else -> null
    }

    fun validarCapacidad(texto: String): String?{
        if(texto.isBlank()) return  null
        val numero = texto.toIntOrNull()
        return if (numero == null || numero <= 0) "Debe ser un numero entero mayor a 0" else null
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

    fun puedeCancelar(estado: EstadoSolicitud, fecha: LocalDate, moduloInicio: Int): Boolean =
        (estado == EstadoSolicitud.PENDIENTE || estado == EstadoSolicitud.CONFIRMADA) &&
                ventanaUso(fecha, moduloInicio) == VentanaUso.ANTES
    }
}