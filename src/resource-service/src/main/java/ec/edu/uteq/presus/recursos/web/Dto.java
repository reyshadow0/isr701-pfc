package ec.edu.uteq.presus.recursos.web;

import ec.edu.uteq.presus.recursos.solicitud.Estado;
import ec.edu.uteq.presus.recursos.solicitud.Solicitud;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Cuerpos de entrada y salida de resource-service (esquemas de docs/api/resource-service.yaml). */
public final class Dto {

    private Dto() {
    }

    public record SolicitudEntrada(
            @NotBlank @Size(max = 250) String titulo,
            @NotBlank @Size(max = 120) String tutor) {
    }

    public record SolicitudActualizacion(
            @Size(min = 1, max = 250) String titulo,
            @Size(min = 1, max = 120) String tutor,
            @DecimalMin("0") @DecimalMax("100") Double porcentajeUrkund) {
    }

    public record CambioEstado(@NotNull Estado estado, @Size(max = 500) String observacion) {
    }

    public record SolicitudVista(Long id, String titulo, String tutor, Long estudianteId, Estado estado,
                                 Double porcentajeUrkund, Instant creadaEn, Instant actualizadaEn) {
        public static SolicitudVista de(Solicitud s) {
            return new SolicitudVista(s.getId(), s.getTitulo(), s.getTutor(), s.getEstudianteId(), s.getEstado(),
                    s.getPorcentajeUrkund(), s.getCreadaEn(), s.getActualizadaEn());
        }
    }
}
