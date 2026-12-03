package ec.edu.uteq.presus.avisos.eventos;

import java.time.Instant;
import java.util.UUID;

/** Evento que publica resource-service. El esquema está en docs/api/eventos/estado-cambiado.schema.json. */
public record EstadoCambiado(
        UUID eventoId,
        String tipo,
        int version,
        Instant ocurridoEn,
        Long solicitudId,
        Long estudianteId,
        String estadoAnterior,
        String estadoNuevo,
        String observacion) {
}
