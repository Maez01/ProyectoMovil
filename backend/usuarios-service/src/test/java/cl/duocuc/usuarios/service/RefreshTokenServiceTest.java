package cl.duocuc.usuarios.service;

import cl.duocuc.usuarios.exception.CredencialesInvalidasException;
import cl.duocuc.usuarios.model.RefreshToken;
import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.model.Usuario;
import cl.duocuc.usuarios.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    RefreshTokenRepository repo;

    RefreshTokenService service;
    Usuario usuario;

    @BeforeEach
    void preparar() {
        service = new RefreshTokenService(repo, 30);
        usuario = new Usuario("Relator Demo", "relator@duocuc.cl", "hash", Rol.RELATOR);
        usuario.setId(5L);
    }

    // Token como quedaría guardado en la base para el valor dado
    private RefreshToken guardado(String valor, boolean revocado, Instant expira) {
        RefreshToken token = new RefreshToken(usuario, RefreshTokenService.hash(valor), Instant.now(), expira);
        token.setRevocado(revocado);
        return token;
    }

    private static Instant manana() {
        return Instant.now().plus(1, ChronoUnit.DAYS);
    }

    // ---------- emitir ----------

    @Test
    void emitir_guardaSoloElHashConVencimientoA30Dias() {
        String valor = service.emitir(usuario);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repo).save(captor.capture());
        RefreshToken token = captor.getValue();
        assertThat(token.getHash()).isEqualTo(RefreshTokenService.hash(valor)).isNotEqualTo(valor);
        assertThat(token.getUsuario()).isSameAs(usuario);
        assertThat(token.getExpiraEn()).isBetween(
                Instant.now().plus(29, ChronoUnit.DAYS), Instant.now().plus(31, ChronoUnit.DAYS));
    }

    @Test
    void emitir_generaValoresDistintosCadaVez() {
        assertThat(service.emitir(usuario)).isNotEqualTo(service.emitir(usuario));
    }

    // ---------- consumir ----------

    @Test
    void consumir_tokenValido_loRevocaYDevuelveAlUsuario() {
        RefreshToken token = guardado("valido", false, manana());
        when(repo.findByHash(RefreshTokenService.hash("valido"))).thenReturn(Optional.of(token));

        assertThat(service.consumir("valido")).isSameAs(usuario);
        assertThat(token.isRevocado()).isTrue();
        verify(repo).save(token);
    }

    @Test
    void consumir_tokenInexistente_rechaza() {
        when(repo.findByHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consumir("no-existe"))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage(RefreshTokenService.SESION_INVALIDA);
    }

    @Test
    void consumir_tokenYaUsado_cierraTodasLasSesiones() {
        when(repo.findByHash(any())).thenReturn(Optional.of(guardado("robado", true, manana())));

        assertThatThrownBy(() -> service.consumir("robado"))
                .hasMessage(RefreshTokenService.SESION_INVALIDA);
        verify(repo).revocarTodosDe(5L);
    }

    @Test
    void consumir_tokenVencido_rechazaSinGuardar() {
        when(repo.findByHash(any()))
                .thenReturn(Optional.of(guardado("viejo", false, Instant.now().minus(1, ChronoUnit.MINUTES))));

        assertThatThrownBy(() -> service.consumir("viejo"))
                .hasMessage(RefreshTokenService.SESION_EXPIRADA);
        verify(repo, never()).save(any());
    }

    @Test
    void consumir_usuarioDesactivado_cierraSesionesYRechaza() {
        usuario.setActivo(false);
        when(repo.findByHash(any())).thenReturn(Optional.of(guardado("x", false, manana())));

        assertThatThrownBy(() -> service.consumir("x"))
                .hasMessage(RefreshTokenService.CUENTA_DESACTIVADA);
        verify(repo).revocarTodosDe(5L);
    }

    // ---------- revocar ----------

    @Test
    void revocar_tokenExistente_loMarcaRevocado() {
        RefreshToken token = guardado("sesion", false, manana());
        when(repo.findByHash(RefreshTokenService.hash("sesion"))).thenReturn(Optional.of(token));

        service.revocar("sesion");

        assertThat(token.isRevocado()).isTrue();
        verify(repo).save(token);
    }

    @Test
    void revocar_tokenInexistente_noHaceNada() {
        when(repo.findByHash(any())).thenReturn(Optional.empty());

        service.revocar("no-existe");

        verify(repo, never()).save(any());
    }

    @Test
    void revocarTodosYEliminarDe_usanElRepositorio() {
        service.revocarTodos(5L);
        service.eliminarDe(5L);

        verify(repo).revocarTodosDe(5L);
        verify(repo).eliminarDe(5L);
    }
}