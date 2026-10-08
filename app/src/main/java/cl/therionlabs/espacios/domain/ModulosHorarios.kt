package cl.therionlabs.espacios.domain

import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun LocalTime.comoTexto() : String = format(FORMATO_HORA)

data class Modulo(val numero: Int, val inicio: LocalTime, val fin: LocalTime) {
    fun rango(): String = "${inicio.comoTexto()} - ${fin.comoTexto()}"
}

object ModulosHorarios {
    val lista: List<Modulo> = listOf(
        Modulo(1, LocalTime.of(8, 1), LocalTime.of(8, 40)),
        Modulo(2, LocalTime.of(8, 41), LocalTime.of(9, 20)),
        Modulo(3, LocalTime.of(9, 31), LocalTime.of(10, 10)),
        Modulo(4, LocalTime.of(10, 11), LocalTime.of(10, 50)),
        Modulo(5, LocalTime.of(11, 1), LocalTime.of(11, 40)),
        Modulo(6, LocalTime.of(11, 41), LocalTime.of(12, 20)),
        Modulo(7, LocalTime.of(12, 31), LocalTime.of(13, 10)),
        Modulo(8, LocalTime.of(13, 11), LocalTime.of(13, 50)),
        Modulo(9, LocalTime.of(14, 1), LocalTime.of(14, 40)),
        Modulo(10, LocalTime.of(14, 41), LocalTime.of(15, 20)),
        Modulo(11, LocalTime.of(15, 31), LocalTime.of(16, 10)),
        Modulo(12, LocalTime.of(16, 11), LocalTime.of(16, 50)),
        Modulo(13, LocalTime.of(17, 1), LocalTime.of(17, 40)),
        Modulo(14, LocalTime.of(17, 41), LocalTime.of(18, 20)),
        Modulo(15, LocalTime.of(18, 31), LocalTime.of(19, 10)),
        Modulo(16, LocalTime.of(19, 11), LocalTime.of(19, 50)),
        Modulo(17, LocalTime.of(20, 1), LocalTime.of(20, 40)),
        Modulo(18, LocalTime.of(20, 41), LocalTime.of(21, 20)),
        Modulo(19, LocalTime.of(21, 31), LocalTime.of(22, 10)),
        Modulo(20, LocalTime.of(22, 11), LocalTime.of(22, 50)),


    )

    fun porNumero(numero: Int): Modulo? = lista.firstOrNull { it.numero == numero}

    fun moduloFin(moduloInicio: Int, horasAcademicas: Int): Int =
        moduloInicio + horasAcademicas - 1

    fun rango(moduloInicio: Int, moduloFin: Int): String {
        val inicio = porNumero(moduloInicio)
        val fin = porNumero(moduloFin)
        return if (inicio == null || fin == null) "Modulo invalido"
        else "${inicio.inicio.comoTexto()} - ${fin.fin.comoTexto()}"
    }

    fun moduloenCurso(hora: LocalTime): Modulo? =
        lista.firstOrNull { !hora.isBefore(it.inicio) && !hora.isAfter(it.fin)}
}