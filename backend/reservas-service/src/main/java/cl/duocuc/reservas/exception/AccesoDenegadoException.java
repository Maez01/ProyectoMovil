package cl.duocuc.reservas.exception;

// La solicitud existe, pero no es del usuario que la pide
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}