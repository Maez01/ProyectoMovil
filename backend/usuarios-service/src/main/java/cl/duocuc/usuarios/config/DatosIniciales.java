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

    // Misma clave para todos los usuarios de prueba (solo desarrollo y demo)
    private static final String CLAVE_DEMO = "duoc1234";

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public DatosIniciales(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    // Con la tabla vacía, se insertan en este orden y quedan con ids 1 a 5
    // (los mismos que usan las solicitudes de prueba de reservas-service)
    @Override
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) {
            return;
        }
        String clave = encoder.encode(CLAVE_DEMO);
        repo.saveAll(List.of(
                new Usuario("Administrador Demo", "admin@duocuc.cl", clave, Rol.ADMIN),
                new Usuario("Coordinador Demo", "coordinador@duocuc.cl", clave, Rol.COORDINADOR),
                new Usuario("Relator Demo Uno", "relator1@duocuc.cl", clave, Rol.RELATOR),
                new Usuario("Relator Demo Dos", "relator2@duocuc.cl", clave, Rol.RELATOR),
                new Usuario("Relator Demo Tres", "relator3@duocuc.cl", clave, Rol.RELATOR)
        ));
    }
}