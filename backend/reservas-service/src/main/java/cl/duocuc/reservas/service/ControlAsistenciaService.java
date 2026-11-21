package cl.duocuc.reservas.service;

import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.ModulosHorarios;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.repository.SolicitudRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ControlAsistenciaService {

    private static final Logger log = LoggerFactory.getLogger(ControlAsistenciaService.class);
    static final String MOTIVO = "El relator no confirmó el uso del espacio";

    private final SolicitudRepository repo;
    private final Clock reloj;
    private final int toleranciaMinutos;

    public ControlAsistenciaService(SolicitudRepository repo,
                                    Clock reloj,
                                    @Value("${app.no-utilizada.tolerancia-minutos:15}") int toleranciaMinutos) {
        this.repo = repo;
        this.reloj = reloj;
        this.toleranciaMinutos = toleranciaMinutos;
    }

    // Se ejecuta sola cada 5 minutos (configurable), partiendo 30 segundos después de arrancar
    @Scheduled(fixedDelayString = "${app.no-utilizada.revisar-cada-ms:300000}", initialDelay = 30000)
    public void revisarPeriodicamente() {
        marcarNoUtilizadas();
    }

    // Confirmadas cuyo inicio + tolerancia ya pasó y que nadie marcó como "en uso"
    public int marcarNoUtilizadas() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Solicitud> vencidas = repo
                .findByEstadoAndFechaLessThanEqual(EstadoSolicitud.CONFIRMADA, ahora.toLocalDate())
                .stream()
                .filter(s -> LocalDateTime.of(s.getFecha(), ModulosHorarios.inicio(s.getModuloInicio()))
                        .plusMinutes(toleranciaMinutos)
                        .isBefore(ahora))
                .toList();

        for (Solicitud s : vencidas) {
            s.setEstado(EstadoSolicitud.NO_UTILIZADA);
            s.setMotivo(MOTIVO);
        }
        repo.saveAll(vencidas);

        if (!vencidas.isEmpty()) {
            log.info("{} reserva(s) marcadas como no utilizadas", vencidas.size());
        }
        return vencidas.size();
    }
}