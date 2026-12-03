package ec.edu.uteq.presus.avisos.aviso;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AvisoRepositorio extends JpaRepository<Aviso, Long> {

    boolean existsByEventoId(UUID eventoId);

    List<Aviso> findByDestinatarioIdOrderByIdDesc(Long destinatarioId);

    List<Aviso> findByDestinatarioIdAndLeidoOrderByIdDesc(Long destinatarioId, boolean leido);
}
