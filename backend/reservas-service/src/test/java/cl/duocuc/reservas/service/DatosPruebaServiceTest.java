package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.EspacioRepository;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatosPruebaServiceTest {

    private static final ZoneId CHILE = ZoneId.of("America/Santiago");
    private static final List<String> CODIGOS =
            List.of("CTI-101", "LAB-CTI-2", "CTI-MULTIUSO", "A-201", "A-LAB3", "B-AUDITORIO");

    @Mock
    private EspacioRepository espacioRepo;

    @Mock
    private SolicitudRepository solicitudRepo;

    @Captor
    private ArgumentCaptor<List<Solicitud>> guardadas;

    // ---------- Apoyo ----------

    private DatosPruebaService servicioEl(LocalDateTime momento) {
        Clock reloj = Clock.fixed(momento.atZone(CHILE).toInstant(), CHILE);
        return new DatosPruebaService(espacioRepo, solicitudRepo, reloj);
    }

    // Simula que las 6 salas de prueba ya existen en la BD
    private void salasYaCreadas() {
        long[] id = {1};
        List<Espacio> salas = CODIGOS.stream().map(codigo -> {
            Espacio e = new Espacio();
            e.setId(id[0]++);
            e.setCodigo(codigo);
            return e;
        }).toList();
        when(espacioRepo.findAll()).thenReturn(salas);
    }

    private Solicitud buscar(List<Solicitud> lista, String actividad) {
        return lista.stream().filter(s -> s.getActividad().equals(actividad)).findFirst().orElseThrow();
    }

    // ---------- cargarSiFaltan ----------

    @Test
    void cargarSiFaltan_bdVacia_creaSalasYSolicitudes() {
        when(espacioRepo.findAll()).thenReturn(List.of());
        when(espacioRepo.save(any(Espacio.class))).thenAnswer(inv -> inv.getArgument(0));
        when(solicitudRepo.count()).thenReturn(0L);

        servicioEl(LocalDateTime.of(2026, 11, 20, 10, 0)).cargarSiFaltan();

        verify(espacioRepo, times(6)).save(any(Espacio.class));
        verify(solicitudRepo).saveAll(guardadas.capture());
        assertEquals(9, guardadas.getValue().size());
    }

    @Test
    void cargarSiFaltan_conDatos_noDuplicaNada() {
        salasYaCreadas();
        when(solicitudRepo.count()).thenReturn(5L);

        servicioEl(LocalDateTime.of(2026, 11, 20, 10, 0)).cargarSiFaltan();

        verify(espacioRepo, never()).save(any());
        verify(solicitudRepo, never()).saveAll(anyList());
    }

    // ---------- reiniciarSolicitudes ----------

    @Test
    void reiniciar_borraYVuelveACrearLasNueve() {
        salasYaCreadas();
        when(solicitudRepo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        int cantidad = servicioEl(LocalDateTime.of(2026, 11, 20, 10, 0)).reiniciarSolicitudes();

        assertEquals(9, cantidad);
        InOrder orden = inOrder(solicitudRepo);
        orden.verify(solicitudRepo).deleteAllInBatch();
        orden.verify(solicitudRepo).saveAll(anyList());
    }

    @Test
    void reiniciar_fechasRelativasYSinDomingos() {
        salasYaCreadas();
        // Viernes 20-11 a las 10:00: el próximo módulo es el 4 (10:11)
        servicioEl(LocalDateTime.of(2026, 11, 20, 10, 0)).reiniciarSolicitudes();
        verify(solicitudRepo).saveAll(guardadas.capture());
        List<Solicitud> lista = guardadas.getValue();

        assertEquals(LocalDate.of(2026, 12, 4), buscar(lista, "Excel Avanzado").getFecha());       // hoy + 14
        assertEquals(LocalDate.of(2026, 12, 7), buscar(lista, "Taller de Seguridad").getFecha());  // domingo 6 -> lunes 7
        Solicitud uso = buscar(lista, "Prueba confirmación de uso");
        assertEquals(LocalDate.of(2026, 11, 20), uso.getFecha());
        assertEquals(4, uso.getModuloInicio());
        assertEquals(EstadoSolicitud.CONFIRMADA, uso.getEstado());
        assertTrue(Stream.of("CTI-101", "A-201").allMatch(c ->
                lista.stream().anyMatch(s -> s.getEspacio().getCodigo().equals(c))));
    }

    @Test
    void reiniciar_deNocheSabado_laReservaDeUsoPasaAlLunes() {
        salasYaCreadas();
        // Sábado 21-11 a las 23:00: ya no quedan módulos y mañana es domingo
        servicioEl(LocalDateTime.of(2026, 11, 21, 23, 0)).reiniciarSolicitudes();
        verify(solicitudRepo).saveAll(guardadas.capture());

        Solicitud uso = buscar(guardadas.getValue(), "Prueba confirmación de uso");
        assertEquals(LocalDate.of(2026, 11, 23), uso.getFecha());
        assertEquals(1, uso.getModuloInicio());
    }
}