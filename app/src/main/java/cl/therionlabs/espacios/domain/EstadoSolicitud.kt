package cl.therionlabs.espacios.domain

enum class EstadoSolicitud(val etiqueta: String, val ocupaEspacio: Boolean) {
    PENDIENTE("Pendiente", false),
    CONFIRMADA("Confirmada", true),
    EN_USO("En uso", true),
    RECHAZADA("Rechazada", false),
    NO_UTILIZADA("No utilizada", false),
    CANCELADA("Cancelada", false),
    EN_CONFLICTO("En conflicto", false),
}