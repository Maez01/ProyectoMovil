package cl.duocuc.reservas.repository;

import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findAllByOrderByFechaAscModuloInicioAsc();

    List<Solicitud> findByEstadoOrderByFechaAscModuloInicioAsc(EstadoSolicitud estado);

    List<Solicitud> findByEspacioIdAndFecha(Long espacioId, LocalDate fecha);

    // Para los horarios ocupados de todas las salas en un día
    List<Solicitud> findByFecha(LocalDate fecha);

    List<Solicitud> findByRelatorIdOrderByFechaDescModuloInicioAsc(Long relatorId);

    // Para el control de no utilizadas: confirmadas de hoy o días anteriores
    List<Solicitud> findByEstadoAndFechaLessThanEqual(EstadoSolicitud estado, LocalDate fecha);
}