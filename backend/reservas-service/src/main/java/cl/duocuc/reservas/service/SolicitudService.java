package cl.duocuc.reservas.service;

import cl.duocuc.reservas.dto.NuevaSolicitudRequest;
import cl.duocuc.reservas.dto.ResultadoConfirmacion;
import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.model.Espacio;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import java.time.Clock;
import java.time.DayOfWeek;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.List;
import cl.duocuc.reservas.exception.AccesoDenegadoException;
import cl.duocuc.reservas.dto.BloqueOcupado;
import java.time.LocalDateTime;
import cl.duocuc.reservas.model.ModulosHorarios;

@Service
@Transactional
public class SolicitudService {

    static final long DIAS_ANTICIPACION = 14;
    static final long HORAS_LIMITE_CANCELACION = 24;

    private final SolicitudRepository repo;
    private final Notificador notificador;
    private final EspacioService espacioService;
    private final Clock reloj;
    private final AlmacenFotos almacenFotos;
    private final int toleranciaMinutos;

    public SolicitudService(SolicitudRepository repo, Notificador notificador,
                            EspacioService espacioService, Clock reloj, AlmacenFotos almacenFotos,
                            @Value("${app.no-utilizada.tolerancia-minutos:15}") int toleranciaMinutos) {
        this.repo = repo;
        this.notificador = notificador;
        this.espacioService = espacioService;
        this.reloj = reloj;
        this.almacenFotos = almacenFotos;
        this.toleranciaMinutos = toleranciaMinutos;
    }

    @Transactional(readOnly = true)
    public List<Solicitud> listar(EstadoSolicitud estado) {
        return estado == null
                ? repo.findAllByOrderByFechaAscModuloInicioAsc()
                : repo.findByEstadoOrderByFechaAscModuloInicioAsc(estado);
    }

    @Transactional(readOnly = true)
    public Solicitud obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La solicitud " + id + " no existe"));
    }

    // ---------- Relator: crear solicitud ----------

    public Solicitud crear(NuevaSolicitudRequest datos, Long relatorId, String relatorNombre) {
        Espacio espacio = espacioService.obtener(datos.espacioId());
        if (!espacio.isActivo()) {
            throw new ReglaNegocioException("El espacio " + espacio.getCodigo() + " no está disponible");
        }

        LocalDate hoy = LocalDate.now(reloj);
        if (datos.fecha().isBefore(hoy.plusDays(DIAS_ANTICIPACION))) {
            throw new ReglaNegocioException("Las reservas se solicitan con al menos 14 días de anticipación");
        }
        if (datos.fecha().getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ReglaNegocioException("Solo se puede reservar de lunes a sábado");
        }
        if (datos.moduloInicio() > datos.moduloFin()) {
            throw new ReglaNegocioException("El módulo de inicio no puede ser posterior al de término");
        }

        Solicitud solicitud = new Solicitud();
        solicitud.setEspacio(espacio);
        solicitud.setRelatorId(relatorId);
        solicitud.setRelatorNombre(relatorNombre);
        solicitud.setFecha(datos.fecha());
        solicitud.setModuloInicio(datos.moduloInicio());
        solicitud.setModuloFin(datos.moduloFin());
        solicitud.setActividad(datos.actividad().trim());
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);

        if (DetectorConflictos.existeTope(solicitud, delMismoDia(solicitud))) {
            throw new ReglaNegocioException("El espacio ya está ocupado en ese horario");
        }
        return repo.save(solicitud);
    }

    // ---------- Relator: sus solicitudes ----------

    @Transactional(readOnly = true)
    public List<Solicitud> misSolicitudes(Long relatorId) {
        return repo.findByRelatorIdOrderByFechaDescModuloInicioAsc(relatorId);
    }

    // ---------- Relator: horarios ocupados ----------

    // Bloques que ocupan salas ese día (sin datos de quién ni para qué)
    @Transactional(readOnly = true)
    public List<BloqueOcupado> ocupadas(LocalDate fecha, Long espacioId) {
        List<Solicitud> delDia = espacioId == null
                ? repo.findByFecha(fecha)
                : repo.findByEspacioIdAndFecha(espacioId, fecha);
        return delDia.stream()
                .filter(s -> s.getEstado().ocupaEspacio())
                .map(BloqueOcupado::de)
                .toList();
    }

    // ---------- Relator: cancelar ----------

    // Pendiente o en espera: se cancela de inmediato (aún no ocupa la sala).
    // Confirmada: queda como "cancelación solicitada" y la aprueba el coordinador,
    // solo si faltan más de 24 horas para el inicio.
    public Solicitud cancelarPorRelator(Long id, Long relatorId) {
        Solicitud solicitud = propia(id, relatorId);
        switch (solicitud.getEstado()) {
            case PENDIENTE, EN_CONFLICTO -> solicitud.setEstado(EstadoSolicitud.CANCELADA);
            case CONFIRMADA -> {
                LocalDateTime inicio = inicioDe(solicitud);
                if (LocalDateTime.now(reloj).plusHours(HORAS_LIMITE_CANCELACION).isAfter(inicio)) {
                    throw new ReglaNegocioException(
                            "Faltan menos de 24 horas: escribe al coordinador de tu área para cancelar");
                }
                solicitud.setEstado(EstadoSolicitud.CANCELACION_SOLICITADA);
            }
            case CANCELACION_SOLICITADA ->
                    throw new ReglaNegocioException("Ya pediste la cancelación de esta reserva");
            default -> throw new ReglaNegocioException("Esta solicitud ya no se puede cancelar");
        }
        return repo.save(solicitud);
    }

    // ---------- Relator: confirmar uso (foto de inicio) ----------

    // Se habilita desde la hora de inicio hasta 15 minutos después
    public Solicitud confirmarUso(Long id, Long relatorId, MultipartFile foto) {
        Solicitud solicitud = propia(id, relatorId);
        if (solicitud.getEstado() != EstadoSolicitud.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se puede confirmar el uso de una reserva confirmada");
        }
        LocalDateTime inicio = inicioDe(solicitud);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (ahora.isBefore(inicio)) {
            throw new ReglaNegocioException("Aún no puedes confirmar: se habilita a la hora de inicio");
        }
        if (ahora.isAfter(inicio.plusMinutes(toleranciaMinutos))) {
            throw new ReglaNegocioException("El plazo de " + toleranciaMinutos
                    + " minutos venció: la reserva quedará como no utilizada");
        }
        solicitud.setFotoAntes(almacenFotos.guardar(foto, id, "antes"));
        solicitud.setEstado(EstadoSolicitud.EN_USO);
        return repo.save(solicitud);
    }

    // ---------- Relator: foto de término ----------

    // Solo una vez, con la reserva en uso y la foto de inicio ya tomada
    public Solicitud registrarFotoDespues(Long id, Long relatorId, MultipartFile foto) {
        Solicitud solicitud = propia(id, relatorId);
        if (solicitud.getEstado() != EstadoSolicitud.EN_USO || solicitud.getFotoAntes() == null) {
            throw new ReglaNegocioException("Primero debes confirmar el uso con la foto de inicio");
        }
        if (solicitud.getFotoDespues() != null) {
            throw new ReglaNegocioException("Ya subiste la foto de término de esta reserva");
        }
        solicitud.setFotoDespues(almacenFotos.guardar(foto, id, "despues"));
        return repo.save(solicitud);
    }

    // ---------- Fotos: ver ----------

    // El relator ve las fotos de sus reservas; coordinador y admin, las de todas
    @Transactional(readOnly = true)
    public Resource foto(Long id, String momento, Long usuarioId, boolean esGestor) {
        Solicitud solicitud = esGestor ? obtener(id) : propia(id, usuarioId);
        String nombre = switch (momento) {
            case "antes" -> solicitud.getFotoAntes();
            case "despues" -> solicitud.getFotoDespues();
            default -> throw new ReglaNegocioException("La foto debe ser \"antes\" o \"despues\"");
        };
        if (nombre == null) {
            throw new RecursoNoEncontradoException("Esta reserva no tiene foto de "
                    + (momento.equals("antes") ? "inicio" : "término"));
        }
        return almacenFotos.leer(nombre);
    }

    // ---------- Coordinador: confirmar ----------

    public ResultadoConfirmacion confirmar(Long id, Long gestorId) {
        Solicitud solicitud = obtener(id);
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE
                && solicitud.getEstado() != EstadoSolicitud.EN_CONFLICTO) {
            throw new ReglaNegocioException("Solo se pueden confirmar solicitudes pendientes o en espera");
        }
        List<Solicitud> delDia = delMismoDia(solicitud);
        if (DetectorConflictos.existeTope(solicitud, delDia)) {
            throw new ReglaNegocioException("El espacio ya está confirmado para otra solicitud en ese horario");
        }
        solicitud.setEstado(EstadoSolicitud.CONFIRMADA);
        solicitud.setGestionadaPorId(gestorId);
        repo.save(solicitud);
        avisar(solicitud, "Reserva confirmada",
                "Tu reserva de " + Notificador.describir(solicitud) + " fue confirmada");
        return new ResultadoConfirmacion(solicitud, DetectorConflictos.pendientesEnConflicto(solicitud, delDia));
    }

    // Qué hacer con las pendientes que chocan con una confirmada: rechazarlas o dejarlas en espera
    public List<Solicitud> resolverConflictos(Long idConfirmada, boolean rechazar, Long gestorId) {
        Solicitud confirmada = obtener(idConfirmada);
        if (confirmada.getEstado() != EstadoSolicitud.CONFIRMADA) {
            throw new ReglaNegocioException("La solicitud " + idConfirmada + " no está confirmada");
        }
        List<Solicitud> enConflicto = DetectorConflictos.pendientesEnConflicto(confirmada, delMismoDia(confirmada));
        for (Solicitud s : enConflicto) {
            if (rechazar) {
                s.setEstado(EstadoSolicitud.RECHAZADA);
                s.setMotivo("Espacio asignado a otra solicitud");
                s.setGestionadaPorId(gestorId);
            } else {
                s.setEstado(EstadoSolicitud.EN_CONFLICTO);
            }
        }
        List<Solicitud> guardadas = repo.saveAll(enConflicto);
        for (Solicitud s : enConflicto) {
            if (rechazar) {
                avisar(s, "Solicitud rechazada",
                        Notificador.describir(s) + ": el espacio fue asignado a otra solicitud");
            } else {
                avisar(s, "Solicitud en espera",
                        Notificador.describir(s) + ": el espacio fue asignado a otra solicitud");
            }
        }
        return guardadas;
    }

    // ---------- Coordinador: rechazar ----------

    public Solicitud rechazar(Long id, Long gestorId, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Debes ingresar el motivo del rechazo");
        }
        Solicitud solicitud = obtener(id);
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE
                && solicitud.getEstado() != EstadoSolicitud.EN_CONFLICTO) {
            throw new ReglaNegocioException("Esta solicitud ya fue gestionada");
        }
        solicitud.setEstado(EstadoSolicitud.RECHAZADA);
        solicitud.setMotivo(motivo.trim());
        solicitud.setGestionadaPorId(gestorId);
        Solicitud guardada = repo.save(solicitud);
        avisar(solicitud, "Solicitud rechazada",
                Notificador.describir(solicitud) + ". Motivo: " + motivo.trim());
        return guardada;
    }

    // ---------- Coordinador: cancelaciones pedidas por el relator ----------

    public Solicitud aprobarCancelacion(Long id, Long gestorId) {
        Solicitud solicitud = conCancelacionPendiente(id);
        solicitud.setEstado(EstadoSolicitud.CANCELADA);
        solicitud.setGestionadaPorId(gestorId);
        Solicitud guardada = repo.save(solicitud);
        avisar(solicitud, "Cancelación aprobada",
                "Tu reserva de " + Notificador.describir(solicitud) + " fue cancelada");
        return guardada;
    }

    public Solicitud rechazarCancelacion(Long id, Long gestorId) {
        Solicitud solicitud = conCancelacionPendiente(id);
        solicitud.setEstado(EstadoSolicitud.CONFIRMADA);
        solicitud.setGestionadaPorId(gestorId);
        Solicitud guardada = repo.save(solicitud);
        avisar(solicitud, "Cancelación rechazada",
                "Tu reserva de " + Notificador.describir(solicitud) + " sigue confirmada");
        return guardada;
    }

    // ---------- Coordinador: cancelar por su cuenta (licencia, urgencia, sala con problemas) ----------

    public Solicitud cancelarPorGestor(Long id, Long gestorId, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Debes ingresar el motivo de la cancelación");
        }
        Solicitud solicitud = obtener(id);
        if (solicitud.getEstado() != EstadoSolicitud.CONFIRMADA
                && solicitud.getEstado() != EstadoSolicitud.CANCELACION_SOLICITADA) {
            throw new ReglaNegocioException("Solo se pueden cancelar reservas confirmadas");
        }
        solicitud.setEstado(EstadoSolicitud.CANCELADA);
        solicitud.setMotivo(motivo.trim());
        solicitud.setGestionadaPorId(gestorId);
        Solicitud guardada = repo.save(solicitud);
        avisar(solicitud, "Reserva cancelada",
                "Tu reserva de " + Notificador.describir(solicitud)
                        + " fue cancelada por el coordinador. Motivo: " + motivo.trim());
        return guardada;
    }

    // ---------- Apoyo ----------

    private void avisar(Solicitud solicitud, String titulo, String cuerpo) {
        notificador.enviar(Notificador.temaDe(solicitud), titulo, cuerpo);
    }

    private List<Solicitud> delMismoDia(Solicitud solicitud) {
        return repo.findByEspacioIdAndFecha(solicitud.getEspacio().getId(), solicitud.getFecha());
    }

    private Solicitud conCancelacionPendiente(Long id) {
        Solicitud solicitud = obtener(id);
        if (solicitud.getEstado() != EstadoSolicitud.CANCELACION_SOLICITADA) {
            throw new ReglaNegocioException("Esta solicitud no tiene una cancelación pendiente");
        }
        return solicitud;
    }

    // La solicitud debe pertenecer al relator que hace la petición
    private Solicitud propia(Long id, Long relatorId) {
        Solicitud solicitud = obtener(id);
        if (!solicitud.getRelatorId().equals(relatorId)) {
            throw new AccesoDenegadoException("Solo puedes gestionar tus propias reservas");
        }
        return solicitud;
    }

    // Fecha y hora exacta en que parte la reserva (ej: módulo 3 el 07-12 -> 2026-12-07T09:31)
    private LocalDateTime inicioDe(Solicitud solicitud) {
        return LocalDateTime.of(solicitud.getFecha(), ModulosHorarios.inicio(solicitud.getModuloInicio()));
    }
}