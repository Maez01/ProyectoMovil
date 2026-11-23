package cl.duocuc.usuarios.service;

import cl.duocuc.usuarios.exception.CredencialesInvalidasException;
import cl.duocuc.usuarios.model.RefreshToken;
import cl.duocuc.usuarios.model.Usuario;
import cl.duocuc.usuarios.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    static final String SESION_INVALIDA = "Tu sesión ya no es válida. Vuelve a iniciar sesión";
    static final String SESION_EXPIRADA = "Tu sesión expiró. Vuelve a iniciar sesión";
    static final String CUENTA_DESACTIVADA = "Tu cuenta está desactivada. Contacta al administrador";

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final RefreshTokenRepository repo;
    private final long dias;

    public RefreshTokenService(RefreshTokenRepository repo, @Value("${app.refresh.dias:30}") long dias) {
        this.repo = repo;
        this.dias = dias;
    }

    // Crea un refresh token nuevo. Al cliente se le entrega el valor; en la base queda solo el hash
    @Transactional
    public String emitir(Usuario usuario) {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant ahora = Instant.now();
        repo.save(new RefreshToken(usuario, hash(valor), ahora, ahora.plus(dias, ChronoUnit.DAYS)));
        return valor;
    }

    // Valida el token y lo deja usado (rotación). Devuelve al dueño para emitirle tokens nuevos.
    // noRollbackFor: si se detecta un robo, el cierre de sesiones se guarda aunque se lance el error
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Usuario consumir(String valor) {
        RefreshToken token = repo.findByHash(hash(valor))
                .orElseThrow(() -> new CredencialesInvalidasException(SESION_INVALIDA));
        Usuario usuario = token.getUsuario();
        // Ya se había usado: alguien lo copió. Se cierran todas las sesiones del usuario
        if (token.isRevocado()) {
            repo.revocarTodosDe(usuario.getId());
            throw new CredencialesInvalidasException(SESION_INVALIDA);
        }
        if (token.getExpiraEn().isBefore(Instant.now())) {
            throw new CredencialesInvalidasException(SESION_EXPIRADA);
        }
        if (!usuario.isActivo()) {
            repo.revocarTodosDe(usuario.getId());
            throw new CredencialesInvalidasException(CUENTA_DESACTIVADA);
        }
        token.setRevocado(true);
        repo.save(token);
        return usuario;
    }

    // Logout: si el token no existe no pasa nada (la sesión ya estaba cerrada)
    @Transactional
    public void revocar(String valor) {
        repo.findByHash(hash(valor)).ifPresent(token -> {
            token.setRevocado(true);
            repo.save(token);
        });
    }

    @Transactional
    public void revocarTodos(Long usuarioId) {
        repo.revocarTodosDe(usuarioId);
    }

    @Transactional
    public void eliminarDe(Long usuarioId) {
        repo.eliminarDe(usuarioId);
    }

    // SHA-256 basta (no hace falta BCrypt): el token es aleatorio de 256 bits y no se puede adivinar
    static String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}