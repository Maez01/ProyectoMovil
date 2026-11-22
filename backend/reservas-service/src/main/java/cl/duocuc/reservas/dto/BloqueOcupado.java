package cl.duocuc.reservas.dto;

import cl.duocuc.reservas.model.Solicitud;

import java.time.LocalDate;

// Un horario ocupado de una sala. A propósito NO incluye relator ni actividad:
// cualquier relator puede consultarlo y no debe ver las reservas de los demás.
public record BloqueOcupado(Long espacioId, LocalDate fecha, int moduloInicio, int moduloFin) {

    public static BloqueOcupado de(Solicitud s) {
        return new BloqueOcupado(s.getEspacio().getId(), s.getFecha(), s.getModuloInicio(), s.getModuloFin());
    }
}