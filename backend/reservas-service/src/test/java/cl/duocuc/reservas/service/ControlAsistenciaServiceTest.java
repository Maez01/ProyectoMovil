package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControlAsistenciaServiceTest {

    private static final ZoneId CHILE = ZoneId.of("America/Santiago");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);
    private static final int TOLERANCIA = 15;

    @Mock
    private SolicitudRepository repo;

    @Mock
    private Notificador notificador;

    // ---------- Apoyo ----------

    // El service con un reloj detenido a la hora que queramos (así la prueba no depende de cuándo se corre)
    private ControlAsistenciaService servicioALas(LocalTime hora) {
        Clock reloj = Clock.fixed(LocalDateTime.of(HOY, hora).atZone(CHILE).toInstant(), CHILE);
        return new ControlAsistenciaService(repo, reloj, TOLERANCIA, notificador);
    }

    private Solicitud confirmada(long id, LocalDate fecha, int modulo) {
        Espacio espacio = new Espacio();
        espacio.setId(1L);
        Solicitud s = new Solicitud();
        s.setId(id);
        s.setEspacio(espacio);
        s.setFecha(fecha);
        s.setModuloInicio(modulo);
        s.setModuloFin(modulo);
        s.setEstado(EstadoSolicitud.CONFIRMADA);
        s.setRelatorId(3L);
        s.setActividad("Taller " + id);
        return s;
    }

    // ---------- Pruebas ----------

    @Test
    void marcaSoloLasQueYaPasaronLaTolerancia() {
        Solicitud ayer = confirmada(1L, HOY.minusDays(1), 20);   // ayer 22:11 -> vencida
        Solicitud modulo3 = confirmada(2L, HOY, 3);              // 09:31 + 15 = 09:46 -> vencida a las 10:00
        Solicitud modulo4 = confirmada(3L, HOY, 4);              // 10:11 -> todavía no empieza
        when(repo.findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, HOY))
                .thenReturn(List.of(ayer, modulo3, modulo4));

        int marcadas = servicioALas(LocalTime.of(10, 0)).marcarNoUtilizadas();

        assertEquals(2, marcadas);
        assertEquals(EstadoSolicitud.NO_UTILIZADA, ayer.getEstado());
        assertEquals(EstadoSolicitud.NO_UTILIZADA, modulo3.getEstado());
        assertEquals(ControlAsistenciaService.MOTIVO, modulo3.getMotivo());
        assertEquals(EstadoSolicitud.CONFIRMADA, modulo4.getEstado());
        verify(repo).saveAll(List.of(ayer, modulo3));
        verify(notificador, times(2)).enviar(eq("relator-3"), eq("Reserva no utilizada"), anyString());
    }

    @Test
    void justoEnElLimite_todaviaNoSeMarca() {
        Solicitud modulo3 = confirmada(1L, HOY, 3); // 09:31 + 15 = 09:46 exacto
        when(repo.findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, HOY))
                .thenReturn(List.of(modulo3));

        int marcadas = servicioALas(LocalTime.of(9, 46)).marcarNoUtilizadas();

        assertEquals(0, marcadas);
        assertEquals(EstadoSolicitud.CONFIRMADA, modulo3.getEstado());
    }

    @Test
    void sinConfirmadas_noMarcaNada() {
        when(repo.findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, HOY)).thenReturn(List.of());

        assertEquals(0, servicioALas(LocalTime.of(12, 0)).marcarNoUtilizadas());
        verify(repo).saveAll(List.of());
    }

    @Test
    void revisarPeriodicamente_haceLaMismaRevision() {
        when(repo.findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, HOY)).thenReturn(List.of());

        servicioALas(LocalTime.of(12, 0)).revisarPeriodicamente();

        verify(repo).findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, HOY);
        verify(repo).saveAll(anyList());
    }
}