package cl.duocuc.reservas.controller;

import cl.duocuc.reservas.service.DatosPruebaService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/datos-prueba")
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class DatosPruebaController {

    private final DatosPruebaService datosPrueba;

    public DatosPruebaController(DatosPruebaService datosPrueba) {
        this.datosPrueba = datosPrueba;
    }

    @PostMapping("/reiniciar")
    @PreAuthorize("hasAnyRole('COORDINADOR','ADMIN')")
    public Map<String, Integer> reiniciar() {
        return Map.of("solicitudesCargadas", datosPrueba.reiniciarSolicitudes());
    }
}