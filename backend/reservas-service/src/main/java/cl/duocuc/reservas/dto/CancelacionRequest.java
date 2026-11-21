package cl.duocuc.reservas.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelacionRequest(
        @NotBlank(message = "Debes ingresar el motivo de la cancelación") String motivo
) {}