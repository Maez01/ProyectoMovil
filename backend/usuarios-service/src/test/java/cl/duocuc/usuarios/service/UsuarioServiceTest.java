package cl.duocuc.usuarios.service;

import cl.duocuc.usuarios.dto.LoginResponse;
import cl.duocuc.usuarios.exception.CredencialesInvalidasException;
import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.model.Usuario;
import cl.duocuc.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository repo;
    @Mock PasswordEncoder encoder;
    @Mock TokenService tokens;
    @Mock RefreshTokenService refresh;

    @InjectMocks
    UsuarioService service;

    Usuario usuario;

    @BeforeEach
    void preparar() {
        usuario = new Usuario("Relator Demo", "relator@duocuc.cl", "hash", Rol.RELATOR);
        usuario.setId(5L);
    }

    // ---------- Login ----------

    @Test
    void login_correcto_entregaAccessYRefresh() {
        when(repo.findByCorreoIgnoreCase("relator@duocuc.cl")).thenReturn(Optional.of(usuario));
        when(encoder.matches("relator123", "hash")).thenReturn(true);
        when(tokens.generar(usuario)).thenReturn("access");
        when(refresh.emitir(usuario)).thenReturn("refresh");

        LoginResponse respuesta = service.login(" relator@duocuc.cl ", "relator123");

        assertThat(respuesta.token()).isEqualTo("access");
        assertThat(respuesta.refreshToken()).isEqualTo("refresh");
        assertThat(respuesta.usuario().id()).isEqualTo(5L);
    }

    @Test
    void login_claveIncorrecta_rechazaSinCrearSesion() {
        when(repo.findByCorreoIgnoreCase("relator@duocuc.cl")).thenReturn(Optional.of(usuario));
        when(encoder.matches("mala", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login("relator@duocuc.cl", "mala"))
                .isInstanceOf(CredencialesInvalidasException.class);
        verify(refresh, never()).emitir(any());
    }

    @Test
    void login_cuentaDesactivada_rechazaSinCrearSesion() {
        usuario.setActivo(false);
        when(repo.findByCorreoIgnoreCase("relator@duocuc.cl")).thenReturn(Optional.of(usuario));
        when(encoder.matches("relator123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login("relator@duocuc.cl", "relator123"))
                .hasMessageContaining("desactivada");
        verify(refresh, never()).emitir(any());
    }

    // ---------- Refrescar y logout ----------

    @Test
    void refrescar_entregaTokensNuevos() {
        when(refresh.consumir("viejo")).thenReturn(usuario);
        when(tokens.generar(usuario)).thenReturn("access-nuevo");
        when(refresh.emitir(usuario)).thenReturn("refresh-nuevo");

        LoginResponse respuesta = service.refrescar("viejo");

        assertThat(respuesta.token()).isEqualTo("access-nuevo");
        assertThat(respuesta.refreshToken()).isEqualTo("refresh-nuevo");
    }

    @Test
    void cerrarSesion_revocaElRefresh() {
        service.cerrarSesion("sesion");

        verify(refresh).revocar("sesion");
    }

    // ---------- Administración: cierre de sesiones ----------

    @Test
    void desactivarUsuario_cierraSusSesiones() {
        when(repo.findById(5L)).thenReturn(Optional.of(usuario));
        when(repo.save(usuario)).thenReturn(usuario);

        service.cambiarActivo(5L, false);

        verify(refresh).revocarTodos(5L);
    }

    @Test
    void activarUsuario_noCierraSesiones() {
        when(repo.findById(5L)).thenReturn(Optional.of(usuario));
        when(repo.save(usuario)).thenReturn(usuario);

        service.cambiarActivo(5L, true);

        verify(refresh, never()).revocarTodos(any());
    }

    @Test
    void eliminarUsuario_borraSusSesionesAntes() {
        when(repo.existsById(5L)).thenReturn(true);

        service.eliminar(5L);

        InOrder orden = inOrder(refresh, repo);
        orden.verify(refresh).eliminarDe(5L);
        orden.verify(repo).deleteById(5L);
    }
}