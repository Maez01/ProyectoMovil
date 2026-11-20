package cl.duocuc.reservas.service;

import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.repository.EspacioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EspacioService {

    private final EspacioRepository repo;

    public EspacioService(EspacioRepository repo) {
        this.repo = repo;
    }

    public List<Espacio> listar(boolean soloActivos) {
        return soloActivos ? repo.findByActivoTrueOrderByCodigoAsc() : repo.findAllByOrderByCodigoAsc();
    }

    public Espacio obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El espacio " + id + " no existe"));
    }

    public Espacio crear(Espacio espacio) {
        String codigo = espacio.getCodigo().trim().toUpperCase();
        if (repo.existsByCodigoIgnoreCase(codigo)) {
            throw new ReglaNegocioException("Ya existe un espacio con el código " + codigo);
        }
        espacio.setId(null);
        espacio.setCodigo(codigo);
        return repo.save(espacio);
    }

    public Espacio actualizar(Long id, Espacio datos) {
        Espacio actual = obtener(id);
        String codigo = datos.getCodigo().trim().toUpperCase();
        if (repo.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ReglaNegocioException("Ya existe otro espacio con el código " + codigo);
        }
        actual.setCodigo(codigo);
        actual.setZona(datos.getZona());
        actual.setCapacidad(datos.getCapacidad());
        actual.setTieneProyector(datos.isTieneProyector());
        actual.setCantidadComputadores(datos.getCantidadComputadores());
        actual.setTieneClimatizacion(datos.isTieneClimatizacion());
        actual.setActivo(datos.isActivo());
        return repo.save(actual);
    }

    public Espacio cambiarActivo(Long id, boolean activo) {
        Espacio espacio = obtener(id);
        espacio.setActivo(activo);
        return repo.save(espacio);
    }

    public void eliminar(Long id) {
        if (!repo.existsById(id)) {
            throw new RecursoNoEncontradoException("El espacio " + id + " no existe");
        }
        repo.deleteById(id);
    }
}