package cl.duocuc.usuarios.service;

import cl.duocuc.usuarios.dto.LoginResponse;
import cl.duocuc.usuarios.dto.UsuarioDto;
import cl.duocuc.usuarios.dto.UsuarioRequest;
import cl.duocuc.usuarios.exception.CredencialesInvalidasException;
import cl.duocuc.usuarios.exception.RecursoNoEncontradoException;
import cl.duocuc.usuarios.exception.ReglaNegocioException;
import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.model.Usuario;
import cl.duocuc.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private static final int LARGO_MINIMO_CLAVE = 6;

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final RefreshTokenService refresh;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder, TokenService tokens,
                          RefreshTokenService refresh) {
        this.repo = repo;
        this.encoder = encoder;
        this.tokens = tokens;
        this.refresh = refresh;
    }

    // ---------- Login ----------

    public LoginResponse login(String correo, String clave) {
        Usuario usuario = repo.findByCorreoIgnoreCase(correo.trim())
                .filter(u -> encoder.matches(clave, u.getClave()))
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o contraseña incorrectos"));
        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException("Tu cuenta está desactivada. Contacta al administrador");
        }
        return new LoginResponse(tokens.generar(usuario), refresh.emitir(usuario), UsuarioDto.de(usuario));
    }

    // Cambia un refresh válido por un access token nuevo y un refresh nuevo (rotación).
    // Lee los datos actuales del usuario: si le cambiaron el rol o el nombre, el token nuevo ya los trae
    public LoginResponse refrescar(String refreshToken) {
        Usuario usuario = refresh.consumir(refreshToken);
        return new LoginResponse(tokens.generar(usuario), refresh.emitir(usuario), UsuarioDto.de(usuario));
    }

    // Logout: invalida el refresh token de este dispositivo
    public void cerrarSesion(String refreshToken) {
        refresh.revocar(refreshToken);
    }

    // ---------- Consultas ----------

    public List<UsuarioDto> listar(Rol rol) {
        List<Usuario> usuarios = rol == null
                ? repo.findAllByOrderByNombreAsc()
                : repo.findByRolOrderByNombreAsc(rol);
        return usuarios.stream().map(UsuarioDto::de).toList();
    }

    public UsuarioDto obtener(Long id) {
        return UsuarioDto.de(buscar(id));
    }

    // ---------- Administración ----------

    public UsuarioDto crear(UsuarioRequest datos) {
        String correo = normalizar(datos.correo());
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo " + correo);
        }
        validarClave(datos.clave());
        Usuario usuario = new Usuario(datos.nombre().trim(), correo, encoder.encode(datos.clave()), datos.rol());
        usuario.setActivo(datos.activo() == null || datos.activo());
        return UsuarioDto.de(repo.save(usuario));
    }

    public UsuarioDto actualizar(Long id, UsuarioRequest datos) {
        Usuario usuario = buscar(id);
        String correo = normalizar(datos.correo());
        if (repo.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new ReglaNegocioException("Ya existe otro usuario con el correo " + correo);
        }
        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setRol(datos.rol());
        if (datos.activo() != null) {
            usuario.setActivo(datos.activo());
        }
        // Clave vacía = se mantiene la actual
        boolean cambioClave = datos.clave() != null && !datos.clave().isBlank();
        if (cambioClave) {
            validarClave(datos.clave());
            usuario.setClave(encoder.encode(datos.clave()));
        }
        Usuario guardado = repo.save(usuario);
        // Nueva contraseña o cuenta desactivada: se cierran sus sesiones abiertas
        if (cambioClave || !guardado.isActivo()) {
            refresh.revocarTodos(id);
        }
        return UsuarioDto.de(guardado);
    }

    public UsuarioDto cambiarActivo(Long id, boolean activo) {
        Usuario usuario = buscar(id);
        usuario.setActivo(activo);
        Usuario guardado = repo.save(usuario);
        // Desactivado: se cierran todas sus sesiones abiertas
        if (!activo) {
            refresh.revocarTodos(id);
        }
        return UsuarioDto.de(guardado);
    }

    public void eliminar(Long id) {
        if (!repo.existsById(id)) {
            throw new RecursoNoEncontradoException("El usuario " + id + " no existe");
        }
        refresh.eliminarDe(id);
        repo.deleteById(id);
    }

    // ---------- Apoyo ----------

    private Usuario buscar(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario " + id + " no existe"));
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase();
    }

    private static void validarClave(String clave) {
        if (clave == null || clave.length() < LARGO_MINIMO_CLAVE) {
            throw new ReglaNegocioException("La contraseña debe tener al menos " + LARGO_MINIMO_CLAVE + " caracteres");
        }
    }
}