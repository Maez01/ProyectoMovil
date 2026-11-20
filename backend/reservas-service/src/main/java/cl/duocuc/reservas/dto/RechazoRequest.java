package cl.duocuc.reservas.dto;

import jakarta.validation.constraints.NotBlank;

public record RechazoRequest(
        @NotBlank(message = "Debes ingresar el motivo del rechazo") String motivo
) {}