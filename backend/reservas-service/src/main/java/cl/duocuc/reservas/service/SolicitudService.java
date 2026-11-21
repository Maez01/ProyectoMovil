package cl.duocuc.reservas.service;

import cl.duocuc.reservas.dto.ResultadoConfirmacion;
import cl.duocuc.reservas.exception.RecursoNoEncontradoException;
import cl.duocuc.reservas.exception.ReglaNegocioException;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SolicitudService {

    private final SolicitudRepository repo;
    private final Notificador notificador;

    public SolicitudService(SolicitudRepository repo, Notificador notificador) {
        this.repo = repo;
        this.notificador = notificador;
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
}