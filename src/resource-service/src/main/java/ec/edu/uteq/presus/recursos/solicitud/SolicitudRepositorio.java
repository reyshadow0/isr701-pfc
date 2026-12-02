package ec.edu.uteq.presus.recursos.solicitud;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudRepositorio extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByEstudianteIdOrderByIdAsc(Long estudianteId);

    List<Solicitud> findByEstudianteIdAndEstadoOrderByIdAsc(Long estudianteId, Estado estado);

    List<Solicitud> findByEstadoOrderByIdAsc(Estado estado);

    List<Solicitud> findAllByOrderByIdAsc();
}
