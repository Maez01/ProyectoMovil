package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.ModulosHorarios;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.EspacioRepository;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class DatosPruebaService {

    // Mismos ids y nombres que los usuarios de prueba (usuarios-service y la app)
    private static final long ADMIN = 1L;
    private static final long COORDINADOR = 2L;

    private final EspacioRepository espacioRepo;
    private final SolicitudRepository solicitudRepo;
    private final Clock reloj;

    public DatosPruebaService(EspacioRepository espacioRepo, SolicitudRepository solicitudRepo, Clock reloj) {
        this.espacioRepo = espacioRepo;
        this.solicitudRepo = solicitudRepo;
        this.reloj = reloj;
    }

    // Al arrancar: salas que falten + solicitudes solo si no hay ninguna
    @Transactional
    public void cargarSiFaltan() {
        Map<String, Espacio> salas = asegurarEspacios();
        if (solicitudRepo.count() == 0) {
            solicitudRepo.saveAll(solicitudes(salas));
        }
    }

    // Para la demo: deja las solicitudes como al principio (no toca las salas)
    @Transactional
    public int reiniciarSolicitudes() {
        solicitudRepo.deleteAllInBatch();
        return solicitudRepo.saveAll(solicitudes(asegurarEspacios())).size();
    }

    // ---------- Salas ----------

    private Map<String, Espacio> asegurarEspacios() {
        Map<String, Espacio> existentes = espacioRepo.findAll().stream()
                .collect(Collectors.toMap(e -> e.getCodigo().toUpperCase(), Function.identity()));
        for (Espacio sala : espaciosDePrueba()) {
            if (!existentes.containsKey(sala.getCodigo())) {
                existentes.put(sala.getCodigo(), espacioRepo.save(sala));
            }
        }
        return existentes;
    }

    private List<Espacio> espaciosDePrueba() {
        return List.of(
                espacio("CTI-101", "CTI", 30, true, 0, true),
                espacio("LAB-CTI-2", "CTI", 24, true, 24, false),
                espacio("CTI-MULTIUSO", "CTI", 60, false, 0, true),
                espacio("A-201", "Edificio A", 25, true, 0, false),
                espacio("A-LAB3", "Edificio A", 20, true, 20, true),
                espacio("B-AUDITORIO", "Edificio B", 80, true, 0, true)
        );
    }

    // ---------- Solicitudes (fechas relativas a hoy) ----------

    private List<Solicitud> solicitudes(Map<String, Espacio> salas) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate d1 = diaHabil(hoy.plusDays(14));
        LocalDate d2 = diaHabil(d1.plusDays(2));
        LocalDate d3 = diaHabil(d1.plusDays(4));

        Espacio cti101 = salas.get("CTI-101");
        Espacio labCti2 = salas.get("LAB-CTI-2");
        Espacio multiuso = salas.get("CTI-MULTIUSO");
        Espacio a201 = salas.get("A-201");
        Espacio auditorio = salas.get("B-AUDITORIO");

        // Reserva de hoy en el próximo módulo, para probar "Confirmar uso" con la cámara
        int proximo = proximoModulo(LocalTime.now(reloj));
        LocalDate fechaUso = proximo > 0 ? hoy : diaHabil(hoy.plusDays(1));
        int moduloUso = proximo > 0 ? proximo : 1;

        return List.of(
                // Tres pendientes que chocan entre sí: para probar el aviso de conflicto
                solicitud(cti101, 3, "Relator Demo Uno", d1, 3, 5, "Excel Avanzado", EstadoSolicitud.PENDIENTE, null, null),
                solicitud(cti101, 4, "Relator Demo Dos", d1, 4, 5, "Inducción", EstadoSolicitud.PENDIENTE, null, null),
                solicitud(cti101, 5, "Relator Demo Tres", d1, 3, 4, "Taller PLC", EstadoSolicitud.PENDIENTE, null, null),
                // Confirmadas
                solicitud(labCti2, 3, "Relator Demo Uno", d2, 7, 8, "Taller de Seguridad", EstadoSolicitud.CONFIRMADA, null, COORDINADOR),
                solicitud(multiuso, 4, "Relator Demo Dos", d3, 11, 12, "Liderazgo", EstadoSolicitud.CONFIRMADA, null, COORDINADOR),
                // Rechazada con motivo
                solicitud(labCti2, 5, "Relator Demo Tres", d2, 1, 2, "Primeros Auxilios", EstadoSolicitud.RECHAZADA, "Espacio en mantención", ADMIN),
                // Pendiente sin conflicto
                solicitud(auditorio, 3, "Relator Demo Uno", d3, 13, 16, "Charla de Inducción", EstadoSolicitud.PENDIENTE, null, null),
                // Cancelación pedida por el relator, esperando al coordinador
                solicitud(a201, 4, "Relator Demo Dos", d2, 3, 4, "Taller de Comunicación", EstadoSolicitud.CANCELACION_SOLICITADA, null, COORDINADOR),
                // Confirmada para hoy: para probar "Confirmar uso"
                solicitud(a201, 3, "Relator Demo Uno", fechaUso, moduloUso, moduloUso, "Prueba confirmación de uso", EstadoSolicitud.CONFIRMADA, null, COORDINADOR)
        );
    }

    // ---------- Apoyo ----------

    private static int proximoModulo(LocalTime ahora) {
        for (int modulo = 1; modulo <= 20; modulo++) {
            if (ModulosHorarios.inicio(modulo).isAfter(ahora)) {
                return modulo;
            }
        }
        return -1; // ya pasaron todos los módulos de hoy
    }

    private static LocalDate diaHabil(LocalDate fecha) {
        return fecha.getDayOfWeek() == DayOfWeek.SUNDAY ? fecha.plusDays(1) : fecha;
    }

    private static Espacio espacio(String codigo, String zona, int capacidad, boolean proyector,
                                   int computadores, boolean clima) {
        Espacio e = new Espacio();
        e.setCodigo(codigo);
        e.setZona(zona);
        e.setCapacidad(capacidad);
        e.setTieneProyector(proyector);
        e.setCantidadComputadores(computadores);
        e.setTieneClimatizacion(clima);
        e.setActivo(true);
        return e;
    }

    private static Solicitud solicitud(Espacio espacio, long relatorId, String relatorNombre, LocalDate fecha,
                                       int inicio, int fin, String actividad, EstadoSolicitud estado,
                                       String motivo, Long gestorId) {
        Solicitud s = new Solicitud();
        s.setEspacio(espacio);
        s.setRelatorId(relatorId);
        s.setRelatorNombre(relatorNombre);
        s.setFecha(fecha);
        s.setModuloInicio(inicio);
        s.setModuloFin(fin);
        s.setActividad(actividad);
        s.setEstado(estado);
        s.setMotivo(motivo);
        s.setGestionadaPorId(gestorId);
        return s;
    }
}