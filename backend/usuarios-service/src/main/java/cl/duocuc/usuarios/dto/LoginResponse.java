package cl.duocuc.usuarios.dto;

public record LoginResponse(String token, String refreshToken, UsuarioDto usuario) {}