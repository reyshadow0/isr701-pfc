package ec.edu.uteq.presus.recursos.eventos;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento que publica resource-service en el intercambio presus.eventos con la clave solicitud.estado-cambiado.
 * eventoId permite al consumidor descartar duplicados (el envío es «al menos una vez»).
 */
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

    public static final String TIPO = "EstadoCambiado";
    public static final String CLAVE_ENRUTAMIENTO = "solicitud.estado-cambiado";
}
