package cl.duocuc.reservas.model;

public enum EstadoSolicitud {
    PENDIENTE("Pendiente", false),
    CONFIRMADA("Confirmada", true),
    EN_USO("En uso", true),
    RECHAZADA("Rechazada", false),
    NO_UTILIZADA("No utilizada", false),
    CANCELADA("Cancelada", false),
    EN_CONFLICTO("En espera", false),
    CANCELACION_SOLICITADA("Cancelación solicitada", true);

    private final String etiqueta;
    private final boolean ocupaEspacio;

    EstadoSolicitud(String etiqueta, boolean ocupaEspacio) {
        this.etiqueta = etiqueta;
        this.ocupaEspacio = ocupaEspacio;
    }

    public String getEtiqueta() { return etiqueta; }

    public boolean ocupaEspacio() { return ocupaEspacio; }
}