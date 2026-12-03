package ec.edu.uteq.presus.avisos.comun;

import java.time.Instant;

/** Formato único de las respuestas: status, data, message y timestamp (ver docs/api/notification-service.yaml). */
public record Respuesta<T>(String status, T data, String message, Instant timestamp) {

    public static <T> Respuesta<T> exito(T data, String mensaje) {
        return new Respuesta<>("success", data, mensaje, Instant.now());
    }

    public static Respuesta<Void> error(String mensaje) {
        return new Respuesta<>("error", null, mensaje, Instant.now());
    }
}
