package ec.edu.uteq.presus.recursos.solicitud;

import java.util.Set;

/** Estados de la solicitud y los cambios permitidos (ver PATCH /resources/{id}/estado en el contrato). */
public enum Estado {
    REGISTRADA, EN_REVISION, APROBADA, OBSERVADA;

    public boolean puedePasarA(Estado nuevo) {
        return switch (this) {
            case REGISTRADA, OBSERVADA -> nuevo == EN_REVISION;
            case EN_REVISION -> Set.of(APROBADA, OBSERVADA).contains(nuevo);
            case APROBADA -> false;
        };
    }
}
