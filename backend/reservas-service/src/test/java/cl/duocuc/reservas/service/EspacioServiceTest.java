package cl.duocuc.reservas.service;

import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.repository.EspacioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EspacioServiceTest {

    @Mock
    private EspacioRepository repo;

    @InjectMocks
    private EspacioService service;

    // ---------- Apoyo ----------

    private Espacio espacio(Long id, String codigo, boolean activo) {
        Espacio e = new Espacio();
        e.setId(id);
        e.setCodigo(codigo);
        e.setZona("CTI");
        e.setCapacidad(30);
        e.setTieneProyector(true);
        e.setCantidadComputadores(0);
        e.setTieneClimatizacion(true);
        e.setActivo(activo);
        return e;
    }

    // ---------- listar ----------

    @Test
    void listar_soloActivos_usaConsultaDeActivos() {
        List<Espacio> activos = List.of(espacio(1L, "CTI-101", true));
        when(repo.findByActivoTrueOrderByCodigoAsc()).thenReturn(activos);

        List<Espacio> resultado = service.listar(true);

        assertEquals(activos, resultado);
        verify(repo, never()).findAllByOrderByCodigoAsc();
    }

    @Test
    void listar_todos_usaConsultaGeneral() {
        List<Espacio> todos = List.of(espacio(1L, "CTI-101", true), espacio(2L, "A-201", false));
        when(repo.findAllByOrderByCodigoAsc()).thenReturn(todos);

        List<Espacio> resultado = service.listar(false);

        assertEquals(2, resultado.size());
        verify(repo, never()).findByActivoTrueOrderByCodigoAsc();
    }

    // ---------- obtener ----------

    @Test
    void obtener_existente_loDevuelve() {
        Espacio sala = espacio(1L, "CTI-101", true);
        when(repo.findById(1L)).thenReturn(Optional.of(sala));

        assertSame(sala, service.obtener(1L));
    }

    @Test
    void obtener_inexistente_lanza404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        RecursoNoEncontradoException ex =
                assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
        assertTrue(ex.getMessage().contains("99"));
    }

    // ---------- crear ----------

    @Test
    void crear_normalizaCodigoYLimpiaId() {
        Espacio nuevo = espacio(50L, "  cti-102 ", true);
        when(repo.existsByCodigoIgnoreCase("CTI-102")).thenReturn(false);
        when(repo.save(any(Espacio.class))).thenAnswer(inv -> inv.getArgument(0));

        Espacio guardado = service.crear(nuevo);

        assertEquals("CTI-102", guardado.getCodigo());
        assertNull(guardado.getId()); // el id lo pone la BD, no el cliente
    }

    @Test
    void crear_codigoRepetido_lanzaReglaNegocio() {
        when(repo.existsByCodigoIgnoreCase("CTI-101")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> service.crear(espacio(null, "cti-101", true)));
        verify(repo, never()).save(any());
    }

    // ---------- actualizar ----------

    @Test
    void actualizar_copiaTodosLosDatos() {
        Espacio actual = espacio(1L, "CTI-101", true);
        Espacio datos = espacio(null, "cti-101b", false);
        datos.setZona("Edificio A");
        datos.setCapacidad(40);
        datos.setTieneProyector(false);
        datos.setCantidadComputadores(10);
        datos.setTieneClimatizacion(false);

        when(repo.findById(1L)).thenReturn(Optional.of(actual));
        when(repo.existsByCodigoIgnoreCaseAndIdNot("CTI-101B", 1L)).thenReturn(false);
        when(repo.save(actual)).thenReturn(actual);

        Espacio resultado = service.actualizar(1L, datos);

        assertEquals("CTI-101B", resultado.getCodigo());
        assertEquals("Edificio A", resultado.getZona());
        assertEquals(40, resultado.getCapacidad());
        assertFalse(resultado.isTieneProyector());
        assertEquals(10, resultado.getCantidadComputadores());
        assertFalse(resultado.isTieneClimatizacion());
        assertFalse(resultado.isActivo());
    }

    @Test
    void actualizar_codigoDeOtroEspacio_lanzaReglaNegocio() {
        when(repo.findById(1L)).thenReturn(Optional.of(espacio(1L, "CTI-101", true)));
        when(repo.existsByCodigoIgnoreCaseAndIdNot("A-201", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> service.actualizar(1L, espacio(null, "a-201", true)));
        verify(repo, never()).save(any());
    }

    @Test
    void actualizar_inexistente_lanza404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> service.actualizar(99L, espacio(null, "X-1", true)));
    }

    // ---------- cambiarActivo ----------

    @Test
    void cambiarActivo_desactivaElEspacio() {
        Espacio sala = espacio(1L, "CTI-101", true);
        when(repo.findById(1L)).thenReturn(Optional.of(sala));
        when(repo.save(sala)).thenReturn(sala);

        Espacio resultado = service.cambiarActivo(1L, false);

        assertFalse(resultado.isActivo());
    }

    // ---------- eliminar ----------

    @Test
    void eliminar_existente_loBorra() {
        when(repo.existsById(1L)).thenReturn(true);

        service.eliminar(1L);

        verify(repo).deleteById(1L);
    }

    @Test
    void eliminar_inexistente_lanza404() {
        when(repo.existsById(99L)).thenReturn(false);

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(99L));
        verify(repo, never()).deleteById(any());
    }
}