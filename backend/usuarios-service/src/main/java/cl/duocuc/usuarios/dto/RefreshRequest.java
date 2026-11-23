package cl.duocuc.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

// Cuerpo de POST /refrescar y /logout
public record RefreshRequest(@NotBlank(message = "Falta el refresh token") String refreshToken) {}