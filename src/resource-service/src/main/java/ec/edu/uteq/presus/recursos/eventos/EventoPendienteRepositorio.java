package ec.edu.uteq.presus.recursos.eventos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventoPendienteRepositorio extends JpaRepository<EventoPendiente, UUID> {

    List<EventoPendiente> findTop50ByEnviadoEnIsNullOrderByCreadoEnAsc();
}
