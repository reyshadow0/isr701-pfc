package ec.edu.uteq.presus.avisos.web;

import ec.edu.uteq.presus.avisos.aviso.Aviso;
import ec.edu.uteq.presus.avisos.aviso.Origen;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Cuerpos de entrada y salida de notification-service (esquemas de docs/api/notification-service.yaml). */
public final class Dto {

    private Dto() {
    }

    public record AvisoEntrada(@NotNull Long destinatarioId, @NotBlank @Size(max = 500) String mensaje) {
    }

    public record AvisoVista(Long id, Long destinatarioId, Long solicitudId, String mensaje, Origen origen,
                             boolean leido, Instant creadoEn) {
        public static AvisoVista de(Aviso a) {
            return new AvisoVista(a.getId(), a.getDestinatarioId(), a.getSolicitudId(), a.getMensaje(), a.getOrigen(),
                    a.isLeido(), a.getCreadoEn());
        }
    }
}
