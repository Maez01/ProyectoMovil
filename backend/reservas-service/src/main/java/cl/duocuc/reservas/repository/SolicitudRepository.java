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

    List<Solicitud> findByRelatorIdOrderByFechaDescModuloInicioAsc(Long relatorId);
}