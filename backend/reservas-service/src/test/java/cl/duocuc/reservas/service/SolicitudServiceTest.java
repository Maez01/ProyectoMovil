package cl.duocuc.reservas.service;

import cl.duocuc.reservas.dto.ResultadoConfirmacion;
import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import cl.duocuc.reservas.dto.NuevaSolicitudRequest;
import org.junit.jupiter.api.BeforeEach;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import cl.duocuc.reservas.dto.BloqueOcupado;
import cl.duocuc.reservas.exception.AccesoDenegadoException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import org.springframework.mock.web.MockMultipartFile;
import java.time.LocalDateTime;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 4);
    private static final Long GESTOR = 2L;

    @Mock
    private SolicitudRepository repo;

    @Mock
    private Notificador notificador;

    @Mock
    private EspacioService espacioService;

    @Mock
    private AlmacenFotos almacenFotos;

    // "Hoy" fijo: viernes 20-11-2026 a las 10:00 en Chile (FECHA queda justo a 14 días)
    private final Clock reloj = Clock.fixed(Instant.parse("2026-11-20T13:00:00Z"), ZoneId.of("America/Santiago"));

    private SolicitudService service;

    @BeforeEach
    void preparar() {
        service = new SolicitudService(repo, notificador, espacioService, reloj, almacenFotos, 15);
    }

    // ---------- Apoyo ----------

    private Solicitud solicitud(Long id, long espacioId, int inicio, int fin, EstadoSolicitud estado) {
        Espacio espacio = new Espacio();
        espacio.setId(espacioId);
        espacio.setCodigo("SALA-" + espacioId);

        Solicitud s = new Solicitud();
        s.setId(id);
        s.setEspacio(espacio);
        s.setRelatorId(3L);
        s.setRelatorNombre("Relator Demo Uno");
        s.setFecha(FECHA);
        s.setModuloInicio(inicio);
        s.setModuloFin(fin);
        s.setActividad("Actividad " + id);
        s.setEstado(estado);
        return s;
    }

    // Prepara findById y la búsqueda de las solicitudes del mismo día y sala
    private void prepararDia(Solicitud principal, Solicitud... delDia) {
        when(repo.findById(principal.getId())).thenReturn(Optional.of(principal));
        when(repo.findByEspacioIdAndFecha(principal.getEspacio().getId(), FECHA)).thenReturn(List.of(delDia));
    }

    private void guardarDevuelveLoMismo() {
        when(repo.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- listar / obtener ----------

    @Test
    void listar_sinEstado_traeTodas() {
        List<Solicitud> todas = List.of(solicitud(1L, 1, 1, 2, EstadoSolicitud.PENDIENTE));
        when(repo.findAllByOrderByFechaAscModuloInicioAsc()).thenReturn(todas);

        assertEquals(todas, service.listar(null));
        verify(repo, never()).findByEstadoOrderByFechaAscModuloInicioAsc(any());
    }

    @Test
    void listar_conEstado_filtra() {
        List<Solicitud> pendientes = List.of(solicitud(1L, 1, 1, 2, EstadoSolicitud.PENDIENTE));
        when(repo.findByEstadoOrderByFechaAscModuloInicioAsc(EstadoSolicitud.PENDIENTE)).thenReturn(pendientes);

        assertEquals(pendientes, service.listar(EstadoSolicitud.PENDIENTE));
        verify(repo, never()).findAllByOrderByFechaAscModuloInicioAsc();
    }

    @Test
    void obtener_inexistente_lanza404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99L));
    }

    // ---------- confirmar ----------

    @Test
    void confirmar_sinConflictos_quedaConfirmada() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE);
        Solicitud otraHora = solicitud(2L, 1, 7, 8, EstadoSolicitud.CONFIRMADA); // no se cruza
        prepararDia(s, s, otraHora);
        guardarDevuelveLoMismo();

        ResultadoConfirmacion r = service.confirmar(1L, GESTOR);

        assertEquals(EstadoSolicitud.CONFIRMADA, r.solicitud().getEstado());
        assertEquals(GESTOR, r.solicitud().getGestionadaPorId());
        assertTrue(r.enConflicto().isEmpty());
    }

    @Test
    void confirmar_conPendientesQueChocan_lasDevuelveEnConflicto() {
        Solicitud s = solicitud(1L, 1, 3, 5, EstadoSolicitud.PENDIENTE);
        Solicitud choca = solicitud(2L, 1, 4, 5, EstadoSolicitud.PENDIENTE);
        Solicitud noChoca = solicitud(3L, 1, 10, 11, EstadoSolicitud.PENDIENTE);
        prepararDia(s, s, choca, noChoca);
        guardarDevuelveLoMismo();

        ResultadoConfirmacion r = service.confirmar(1L, GESTOR);

        assertEquals(List.of(choca), r.enConflicto());
    }

    @Test
    void confirmar_desdeEnEspera_tambienSePuede() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.EN_CONFLICTO);
        prepararDia(s, s);
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CONFIRMADA, service.confirmar(1L, GESTOR).solicitud().getEstado());
    }

    @Test
    void confirmar_conTope_lanzaReglaNegocio() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE);
        Solicitud yaConfirmada = solicitud(2L, 1, 4, 5, EstadoSolicitud.CONFIRMADA); // comparte el módulo 4
        prepararDia(s, s, yaConfirmada);

        assertThrows(ReglaNegocioException.class, () -> service.confirmar(1L, GESTOR));
        assertEquals(EstadoSolicitud.PENDIENTE, s.getEstado());
        verify(repo, never()).save(any());
    }

    @Test
    void confirmar_yaGestionada_lanzaReglaNegocio() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.RECHAZADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        assertThrows(ReglaNegocioException.class, () -> service.confirmar(1L, GESTOR));
        verify(repo, never()).save(any());
    }

    // ---------- resolverConflictos ----------

    @Test
    void resolverConflictos_rechazar_rechazaLasQueChocan() {
        Solicitud confirmada = solicitud(1L, 1, 3, 5, EstadoSolicitud.CONFIRMADA);
        Solicitud choca = solicitud(2L, 1, 4, 4, EstadoSolicitud.PENDIENTE);
        prepararDia(confirmada, confirmada, choca);
        when(repo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<Solicitud> resultado = service.resolverConflictos(1L, true, GESTOR);

        assertEquals(1, resultado.size());
        assertEquals(EstadoSolicitud.RECHAZADA, choca.getEstado());
        assertEquals("Espacio asignado a otra solicitud", choca.getMotivo());
        assertEquals(GESTOR, choca.getGestionadaPorId());
    }

    @Test
    void resolverConflictos_noRechazar_lasDejaEnEspera() {
        Solicitud confirmada = solicitud(1L, 1, 3, 5, EstadoSolicitud.CONFIRMADA);
        Solicitud choca = solicitud(2L, 1, 5, 6, EstadoSolicitud.PENDIENTE);
        prepararDia(confirmada, confirmada, choca);
        when(repo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        service.resolverConflictos(1L, false, GESTOR);

        assertEquals(EstadoSolicitud.EN_CONFLICTO, choca.getEstado());
        assertNull(choca.getMotivo());
    }

    @Test
    void resolverConflictos_solicitudNoConfirmada_lanzaReglaNegocio() {
        when(repo.findById(1L)).thenReturn(Optional.of(solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE)));

        assertThrows(ReglaNegocioException.class, () -> service.resolverConflictos(1L, true, GESTOR));
        verify(repo, never()).saveAll(anyList());
    }

    // ---------- rechazar ----------

    @Test
    void rechazar_conMotivo_quedaRechazada() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        Solicitud r = service.rechazar(1L, GESTOR, "  Sala en mantención  ");

        assertEquals(EstadoSolicitud.RECHAZADA, r.getEstado());
        assertEquals("Sala en mantención", r.getMotivo());
        assertEquals(GESTOR, r.getGestionadaPorId());
    }

    @Test
    void rechazar_sinMotivo_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class, () -> service.rechazar(1L, GESTOR, "   "));
        assertThrows(ReglaNegocioException.class, () -> service.rechazar(1L, GESTOR, null));
        verifyNoInteractions(repo);
    }

    @Test
    void rechazar_yaGestionada_lanzaReglaNegocio() {
        when(repo.findById(1L)).thenReturn(Optional.of(solicitud(1L, 1, 3, 4, EstadoSolicitud.CONFIRMADA)));

        assertThrows(ReglaNegocioException.class, () -> service.rechazar(1L, GESTOR, "Motivo"));
        verify(repo, never()).save(any());
    }

    // ---------- cancelaciones pedidas por el relator ----------

    @Test
    void aprobarCancelacion_quedaCancelada() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.CANCELACION_SOLICITADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        Solicitud r = service.aprobarCancelacion(1L, GESTOR);

        assertEquals(EstadoSolicitud.CANCELADA, r.getEstado());
        assertEquals(GESTOR, r.getGestionadaPorId());
    }

    @Test
    void rechazarCancelacion_vuelveAConfirmada() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.CANCELACION_SOLICITADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CONFIRMADA, service.rechazarCancelacion(1L, GESTOR).getEstado());
    }

    @Test
    void aprobarCancelacion_sinCancelacionPendiente_lanzaReglaNegocio() {
        when(repo.findById(1L)).thenReturn(Optional.of(solicitud(1L, 1, 3, 4, EstadoSolicitud.CONFIRMADA)));

        assertThrows(ReglaNegocioException.class, () -> service.aprobarCancelacion(1L, GESTOR));
        verify(repo, never()).save(any());
    }

    // ---------- cancelar por gestor ----------

    @Test
    void cancelarPorGestor_confirmada_quedaCanceladaConMotivo() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.CONFIRMADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        Solicitud r = service.cancelarPorGestor(1L, GESTOR, " Relator con licencia ");

        assertEquals(EstadoSolicitud.CANCELADA, r.getEstado());
        assertEquals("Relator con licencia", r.getMotivo());
    }

    @Test
    void cancelarPorGestor_conCancelacionSolicitada_tambienSePuede() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.CANCELACION_SOLICITADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CANCELADA, service.cancelarPorGestor(1L, GESTOR, "Urgencia").getEstado());
    }

    @Test
    void cancelarPorGestor_sinMotivo_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class, () -> service.cancelarPorGestor(1L, GESTOR, ""));
        assertThrows(ReglaNegocioException.class, () -> service.cancelarPorGestor(1L, GESTOR, null));
        verifyNoInteractions(repo);
    }

    @Test
    void cancelarPorGestor_pendiente_lanzaReglaNegocio() {
        when(repo.findById(1L)).thenReturn(Optional.of(solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE)));

        assertThrows(ReglaNegocioException.class, () -> service.cancelarPorGestor(1L, GESTOR, "Motivo"));
        verify(repo, never()).save(any());
    }

    // ---------- Notificaciones al relator ----------

    @Test
    void confirmar_avisaAlRelator() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE);
        prepararDia(s, s);
        guardarDevuelveLoMismo();

        service.confirmar(1L, GESTOR);

        verify(notificador).enviar(eq("relator-3"), eq("Reserva confirmada"), contains("SALA-1"));
    }

    @Test
    void confirmar_conTope_noAvisa() {
        Solicitud s = solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE);
        prepararDia(s, s, solicitud(2L, 1, 4, 5, EstadoSolicitud.CONFIRMADA));

        assertThrows(ReglaNegocioException.class, () -> service.confirmar(1L, GESTOR));
        verify(notificador, never()).enviar(anyString(), anyString(), anyString());
    }

    @Test
    void rechazar_avisaConElMotivo() {
        when(repo.findById(1L)).thenReturn(Optional.of(solicitud(1L, 1, 3, 4, EstadoSolicitud.PENDIENTE)));
        guardarDevuelveLoMismo();

        service.rechazar(1L, GESTOR, "Sala en mantención");

        verify(notificador).enviar(eq("relator-3"), eq("Solicitud rechazada"), contains("Sala en mantención"));
    }

    @Test
    void resolverConflictos_avisaAlRelatorDeCadaSolicitudAfectada() {
        Solicitud confirmada = solicitud(1L, 1, 3, 5, EstadoSolicitud.CONFIRMADA);
        Solicitud choca = solicitud(2L, 1, 4, 4, EstadoSolicitud.PENDIENTE);
        choca.setRelatorId(4L);
        prepararDia(confirmada, confirmada, choca);
        when(repo.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        service.resolverConflictos(1L, false, GESTOR);

        verify(notificador).enviar(eq("relator-4"), eq("Solicitud en espera"), anyString());
    }

    // ---------- Relator: crear ----------

    private Espacio espacioActivo() {
        Espacio e = new Espacio();
        e.setId(1L);
        e.setCodigo("SALA-1");
        return e;
    }

    @Test
    void crear_quedaPendienteConElRelatorDelToken() {
        when(espacioService.obtener(1L)).thenReturn(espacioActivo());
        when(repo.findByEspacioIdAndFecha(1L, FECHA)).thenReturn(List.of());
        when(repo.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        Solicitud creada = service.crear(
                new NuevaSolicitudRequest(1L, FECHA, 3, 4, "  Excel Avanzado "), 3L, "Relator Demo Uno");

        assertEquals(EstadoSolicitud.PENDIENTE, creada.getEstado());
        assertEquals(3L, creada.getRelatorId());
        assertEquals("Relator Demo Uno", creada.getRelatorNombre());
        assertEquals("Excel Avanzado", creada.getActividad());
    }

    @Test
    void crear_rechazaSiNoHay14DiasDeAnticipacion() {
        when(espacioService.obtener(1L)).thenReturn(espacioActivo());

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () ->
                service.crear(new NuevaSolicitudRequest(1L, FECHA.minusDays(1), 3, 4, "Excel"), 3L, "Relator"));

        assertTrue(error.getMessage().contains("14 días"));
        verify(repo, never()).save(any());
    }

    @Test
    void crear_rechazaSiElEspacioEstaOcupado() {
        when(espacioService.obtener(1L)).thenReturn(espacioActivo());
        Solicitud confirmada = solicitud(10L, 1L, 4, 5, EstadoSolicitud.CONFIRMADA);
        when(repo.findByEspacioIdAndFecha(1L, FECHA)).thenReturn(List.of(confirmada));

        assertThrows(ReglaNegocioException.class, () ->
                service.crear(new NuevaSolicitudRequest(1L, FECHA, 3, 4, "Excel"), 3L, "Relator"));
        verify(repo, never()).save(any());
    }

    // ---------- Relator: mis solicitudes ----------

    @Test
    void misSolicitudes_soloBuscaLasDelRelator() {
        List<Solicitud> suyas = List.of(solicitud(1L, 1L, 3, 4, EstadoSolicitud.PENDIENTE));
        when(repo.findByRelatorIdOrderByFechaDescModuloInicioAsc(3L)).thenReturn(suyas);

        assertEquals(suyas, service.misSolicitudes(3L));
        verify(repo, never()).findAllByOrderByFechaAscModuloInicioAsc();
    }

    // ---------- Relator: horarios ocupados ----------

    @Test
    void ocupadas_soloDevuelveLasQueOcupanLaSala() {
        when(repo.findByFecha(FECHA)).thenReturn(List.of(
                solicitud(1L, 1L, 3, 4, EstadoSolicitud.CONFIRMADA),
                solicitud(2L, 1L, 5, 6, EstadoSolicitud.PENDIENTE),
                solicitud(3L, 2L, 1, 2, EstadoSolicitud.CANCELACION_SOLICITADA),
                solicitud(4L, 2L, 7, 8, EstadoSolicitud.RECHAZADA)));

        List<BloqueOcupado> bloques = service.ocupadas(FECHA, null);

        assertEquals(2, bloques.size());
        assertEquals(new BloqueOcupado(1L, FECHA, 3, 4), bloques.get(0));
        assertEquals(new BloqueOcupado(2L, FECHA, 1, 2), bloques.get(1));
    }

    @Test
    void ocupadas_conSalaBuscaSoloEsaSala() {
        when(repo.findByEspacioIdAndFecha(1L, FECHA)).thenReturn(List.of());

        assertTrue(service.ocupadas(FECHA, 1L).isEmpty());
        verify(repo, never()).findByFecha(any());
    }

    // ---------- Relator: cancelar ----------

    @Test
    void cancelar_pendienteQuedaCanceladaAlTiro() {
        Solicitud s = solicitud(1L, 1L, 3, 4, EstadoSolicitud.PENDIENTE);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CANCELADA, service.cancelarPorRelator(1L, 3L).getEstado());
    }

    @Test
    void cancelar_confirmadaQuedaEsperandoAlCoordinador() {
        Solicitud s = solicitud(1L, 1L, 3, 4, EstadoSolicitud.CONFIRMADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CANCELACION_SOLICITADA, service.cancelarPorRelator(1L, 3L).getEstado());
    }

    @Test
    void cancelar_confirmadaConMenosDe24HorasFalla() {
        // "Hoy" es 20-11 a las 10:00: el 21-11 a las 08:01 faltan solo 22 horas
        Solicitud s = solicitud(1L, 1L, 1, 2, EstadoSolicitud.CONFIRMADA);
        s.setFecha(LocalDate.of(2026, 11, 21));
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.cancelarPorRelator(1L, 3L));

        assertTrue(error.getMessage().contains("24 horas"));
        verify(repo, never()).save(any());
    }

    @Test
    void cancelar_solicitudAjenaDa403() {
        Solicitud s = solicitud(1L, 1L, 3, 4, EstadoSolicitud.PENDIENTE); // es del relator 3
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        assertThrows(AccesoDenegadoException.class, () -> service.cancelarPorRelator(1L, 4L));
        verify(repo, never()).save(any());
    }

    // ---------- Relator: confirmar uso ----------

    // Service con el reloj en una fecha y hora de Chile (para probar la ventana de 15 minutos)
    private SolicitudService servicioALas(LocalDateTime momento) {
        ZoneId chile = ZoneId.of("America/Santiago");
        Clock fijo = Clock.fixed(momento.atZone(chile).toInstant(), chile);
        return new SolicitudService(repo, notificador, espacioService, fijo, almacenFotos, 15);
    }

    private final MockMultipartFile foto =
            new MockMultipartFile("foto", "sala.jpg", "image/jpeg", new byte[]{1, 2, 3});

    @Test
    void confirmarUso_dentroDeLos15MinutosQuedaEnUso() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.CONFIRMADA); // módulo 4 parte 10:11
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        when(almacenFotos.guardar(foto, 1L, "antes")).thenReturn("solicitud-1-antes.jpg");
        guardarDevuelveLoMismo();

        Solicitud enUso = servicioALas(FECHA.atTime(10, 15)).confirmarUso(1L, 3L, foto);

        assertEquals(EstadoSolicitud.EN_USO, enUso.getEstado());
        assertEquals("solicitud-1-antes.jpg", enUso.getFotoAntes());
    }

    @Test
    void confirmarUso_antesDeLaHoraFallaSinGuardarFoto() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.CONFIRMADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicioALas(FECHA.atTime(10, 5)).confirmarUso(1L, 3L, foto));

        assertTrue(error.getMessage().contains("Aún no"));
        verify(almacenFotos, never()).guardar(any(), any(), any());
    }

    @Test
    void confirmarUso_despuesDe15MinutosFalla() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.CONFIRMADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> servicioALas(FECHA.atTime(10, 30)).confirmarUso(1L, 3L, foto));

        assertTrue(error.getMessage().contains("venció"));
        verify(almacenFotos, never()).guardar(any(), any(), any());
    }

    // ---------- Relator: foto de término ----------

    @Test
    void fotoDespues_conReservaEnUsoSeGuarda() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.EN_USO);
        s.setFotoAntes("solicitud-1-antes.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        when(almacenFotos.guardar(foto, 1L, "despues")).thenReturn("solicitud-1-despues.jpg");
        guardarDevuelveLoMismo();

        Solicitud guardada = service.registrarFotoDespues(1L, 3L, foto);

        assertEquals("solicitud-1-despues.jpg", guardada.getFotoDespues());
        assertEquals(EstadoSolicitud.EN_USO, guardada.getEstado());
    }

    @Test
    void fotoDespues_sinConfirmarUsoFalla() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.CONFIRMADA);
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.registrarFotoDespues(1L, 3L, foto));

        assertTrue(error.getMessage().contains("foto de inicio"));
        verify(almacenFotos, never()).guardar(any(), any(), any());
    }

    @Test
    void fotoDespues_noSePuedeSubirDosVeces() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.EN_USO);
        s.setFotoAntes("solicitud-1-antes.jpg");
        s.setFotoDespues("solicitud-1-despues.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> service.registrarFotoDespues(1L, 3L, foto));

        assertTrue(error.getMessage().contains("Ya subiste"));
        verify(almacenFotos, never()).guardar(any(), any(), any());
    }

    // ---------- Fotos: ver ----------

    @Test
    void foto_elCoordinadorVeLaDeCualquierRelator() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.EN_USO); // es del relator 3
        s.setFotoAntes("solicitud-1-antes.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(s));
        Resource archivo = new ByteArrayResource(new byte[]{1});
        when(almacenFotos.leer("solicitud-1-antes.jpg")).thenReturn(archivo);

        assertSame(archivo, service.foto(1L, "antes", GESTOR, true));
    }

    @Test
    void foto_otroRelatorNoPuedeVerla() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.EN_USO); // es del relator 3
        s.setFotoAntes("solicitud-1-antes.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        assertThrows(AccesoDenegadoException.class, () -> service.foto(1L, "antes", 4L, false));
        verify(almacenFotos, never()).leer(any());
    }

    @Test
    void foto_sinFotoDeTerminoDa404() {
        Solicitud s = solicitud(1L, 1L, 4, 5, EstadoSolicitud.EN_USO);
        s.setFotoAntes("solicitud-1-antes.jpg");
        when(repo.findById(1L)).thenReturn(Optional.of(s));

        assertThrows(RecursoNoEncontradoException.class, () -> service.foto(1L, "despues", 3L, false));
    }
}