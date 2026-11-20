package cl.duocuc.reservas.dto;

import cl.duocuc.reservas.model.Solicitud;

import java.util.List;

public record ResultadoConfirmacion(Solicitud solicitud, List<Solicitud> enConflicto) {}