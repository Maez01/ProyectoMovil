package cl.duocuc.usuarios.dto;

import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.model.Usuario;

// Lo que se devuelve a la app: todo menos la contraseña
public record UsuarioDto(Long id, String nombre, String correo, Rol rol, boolean activo) {

    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.isActivo());
    }
}