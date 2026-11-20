package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;

import java.util.List;
import java.util.Objects;

public final class DetectorConflictos {

    private DetectorConflictos() {}

    // Misma sala, mismo día y módulos que se pisan (ej: 3-4 con 4-5)
    public static boolean seCruzan(Solicitud a, Solicitud b) {
        return !Objects.equals(a.getId(), b.getId())
                && a.getEspacio().getId().equals(b.getEspacio().getId())
                && a.getFecha().equals(b.getFecha())
                && a.getModuloInicio() <= b.getModuloFin()
                && a.getModuloFin() >= b.getModuloInicio();
    }

    // ¿Alguna que ya ocupa la sala (confirmada, en uso...) choca con esta?
    public static boolean existeTope(Solicitud solicitud, List<Solicitud> otras) {
        return otras.stream().anyMatch(o -> o.getEstado().ocupaEspacio() && seCruzan(solicitud, o));
    }

    // Pendientes que chocan con esta (para el aviso de conflicto)
    public static List<Solicitud> pendientesEnConflicto(Solicitud solicitud, List<Solicitud> otras) {
        return otras.stream()
                .filter(o -> o.getEstado() == EstadoSolicitud.PENDIENTE && seCruzan(solicitud, o))
                .toList();
    }
}