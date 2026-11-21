package cl.duocuc.usuarios.dto;

import cl.duocuc.usuarios.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Para crear o editar. Al editar, la clave puede venir vacía (se mantiene la actual)
public record UsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre es muy largo")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        String correo,

        String clave,

        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        Boolean activo
) {}