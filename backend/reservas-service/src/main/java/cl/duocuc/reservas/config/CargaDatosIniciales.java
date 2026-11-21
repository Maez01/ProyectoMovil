package cl.duocuc.reservas.config;

import cl.duocuc.reservas.service.DatosPruebaService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class CargaDatosIniciales implements ApplicationRunner {

    private final DatosPruebaService datosPrueba;

    public CargaDatosIniciales(DatosPruebaService datosPrueba) {
        this.datosPrueba = datosPrueba;
    }

    // Se ejecuta una vez, justo después de que arranca el service
    @Override
    public void run(ApplicationArguments args) {
        datosPrueba.cargarSiFaltan();
    }
}