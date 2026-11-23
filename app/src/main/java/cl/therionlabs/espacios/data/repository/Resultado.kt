package cl.therionlabs.espacios.data.repository

import cl.therionlabs.espacios.data.local.entity.SolicitudEntity

// Resultado de las acciones sobre solicitudes (confirmar, rechazar, cancelar...)
sealed interface Resultado {
    data class Exito(val enConflicto: List<SolicitudEntity> = emptyList()) : Resultado
    data class Error(val mensaje: String) : Resultado
}