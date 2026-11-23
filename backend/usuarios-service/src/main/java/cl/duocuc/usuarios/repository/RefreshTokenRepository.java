package cl.duocuc.usuarios.repository;

import cl.duocuc.usuarios.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByHash(String hash);

    // Cierra todas las sesiones de un usuario
    @Modifying
    @Query("update RefreshToken r set r.revocado = true where r.usuario.id = :usuarioId and r.revocado = false")
    int revocarTodosDe(@Param("usuarioId") Long usuarioId);

    // Antes de borrar un usuario (la tabla tiene llave foránea hacia usuarios)
    @Modifying
    @Query("delete from RefreshToken r where r.usuario.id = :usuarioId")
    int eliminarDe(@Param("usuarioId") Long usuarioId);
}