package cl.duocuc.reservas.controller;

import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.service.EspacioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/espacios")
public class EspacioController {

    private final EspacioService service;

    public EspacioController(EspacioService service) {
        this.service = service;
    }

    @GetMapping
    public List<Espacio> listar(@RequestParam(defaultValue = "false") boolean soloActivos) {
        return service.listar(soloActivos);
    }

    @GetMapping("/{id}")
    public Espacio obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Espacio crear(@Valid @RequestBody Espacio espacio) {
        return service.crear(espacio);
    }

    @PutMapping("/{id}")
    public Espacio actualizar(@PathVariable Long id, @Valid @RequestBody Espacio espacio) {
        return service.actualizar(id, espacio);
    }

    @PatchMapping("/{id}/activo")
    public Espacio cambiarActivo(@PathVariable Long id, @RequestParam boolean valor) {
        return service.cambiarActivo(id, valor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}