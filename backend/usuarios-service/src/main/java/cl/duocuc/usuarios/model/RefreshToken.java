package cl.duocuc.usuarios.model;

import jakarta.persistence.*;

import java.time.Instant;

// Sesión de larga duración: permite pedir access tokens nuevos sin volver a escribir la contraseña
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Solo el hash SHA-256 del token: si se filtra la base de datos, los tokens no sirven
    @Column(nullable = false, unique = true, length = 64)
    private String hash;

    @Column(nullable = false)
    private Instant creadoEn;

    @Column(nullable = false)
    private Instant expiraEn;

    // true = ya se usó (rotación), se cerró sesión o se desactivó al usuario
    private boolean revocado = false;

    public RefreshToken() {}

    public RefreshToken(Usuario usuario, String hash, Instant creadoEn, Instant expiraEn) {
        this.usuario = usuario;
        this.hash = hash;
        this.creadoEn = creadoEn;
        this.expiraEn = expiraEn;
    }

    public Long getId() { return id; }

    public Usuario getUsuario() { return usuario; }

    public String getHash() { return hash; }

    public Instant getCreadoEn() { return creadoEn; }

    public Instant getExpiraEn() { return expiraEn; }
    public void setExpiraEn(Instant expiraEn) { this.expiraEn = expiraEn; }

    public boolean isRevocado() { return revocado; }
    public void setRevocado(boolean revocado) { this.revocado = revocado; }
}