package cl.duocuc.usuarios.config;

import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.model.Usuario;
import cl.duocuc.usuarios.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatosIniciales implements ApplicationRunner {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public DatosIniciales(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    // Mismos usuarios y contraseñas que DatosSemilla de la app. Con la tabla vacía quedan con ids 1 a 6
    // (los mismos que usan las solicitudes de prueba de reservas-service)
    @Override
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) {
            return;
        }
        Usuario inactivo = new Usuario("Relator Inactivo", "inactivo@duocuc.cl", encoder.encode("relator123"), Rol.RELATOR);
        inactivo.setActivo(false);
        repo.saveAll(List.of(
                new Usuario("Administrador Demo", "admin@duocuc.cl", encoder.encode("admin123"), Rol.ADMIN),
                new Usuario("Coordinador Demo", "coordinador@duocuc.cl", encoder.encode("coord123"), Rol.COORDINADOR),
                new Usuario("Relator Demo Uno", "relator1@duocuc.cl", encoder.encode("relator123"), Rol.RELATOR),
                new Usuario("Relator Demo Dos", "relator2@duocuc.cl", encoder.encode("relator123"), Rol.RELATOR),
                new Usuario("Relator Demo Tres", "relator3@duocuc.cl", encoder.encode("relator123"), Rol.RELATOR),
                inactivo
        ));
    }
}