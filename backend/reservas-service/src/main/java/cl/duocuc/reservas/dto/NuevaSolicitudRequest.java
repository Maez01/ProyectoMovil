package cl.duocuc.reservas.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// Lo que manda la app del relator al pedir una sala.
// El relator NO viene aquí: se saca del token para que nadie pida a nombre de otro.
public record NuevaSolicitudRequest(
        @NotNull(message = "Selecciona el espacio")
        Long espacioId,

        @NotNull(message = "Selecciona una fecha")
        LocalDate fecha,

        @NotNull(message = "Selecciona el módulo de inicio")
        @Min(value = 1, message = "Fuera del horario de clases (08:01 a 22:50)")
        @Max(value = 20, message = "Fuera del horario de clases (08:01 a 22:50)")
        Integer moduloInicio,

        @NotNull(message = "Selecciona el módulo de término")
        @Min(value = 1, message = "Fuera del horario de clases (08:01 a 22:50)")
        @Max(value = 20, message = "Fuera del horario de clases (08:01 a 22:50)")
        Integer moduloFin,

        @NotBlank(message = "Ingresa el nombre del curso o actividad")
        @Size(max = 100, message = "Máximo 100 caracteres")
        String actividad
) {}