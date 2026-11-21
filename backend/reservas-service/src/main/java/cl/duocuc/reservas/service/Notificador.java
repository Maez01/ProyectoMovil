package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.Solicitud;

import java.time.format.DateTimeFormatter;

// Envía avisos a los relatores. Los services solo conocen esta interfaz:
// así en las pruebas se reemplaza por un mock y no se depende de Firebase.
public interface Notificador {

    DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    void enviar(String tema, String titulo, String cuerpo);

    // Mismo tema al que se suscribe la app del relator: "relator-3"
    static String temaDe(Solicitud solicitud) {
        return "relator-" + solicitud.getRelatorId();
    }

    // "CTI-101 el 04-12-2026 (Excel Avanzado)"
    static String describir(Solicitud solicitud) {
        return solicitud.getEspacio().getCodigo() + " el " + solicitud.getFecha().format(FORMATO_FECHA)
                + " (" + solicitud.getActividad() + ")";
    }
}