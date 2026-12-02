package ec.edu.uteq.presus.auth.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Valores de app.* en application.yml. Los secretos llegan por variables de entorno (archivo .env). */
@ConfigurationProperties(prefix = "app")
public record PropiedadesAuth(Jwt jwt, Renovacion renovacion, Coordinador coordinador) {

    public record Jwt(String emisor, Duration duracion) {
    }

    public record Renovacion(Duration duracion) {
    }

    public record Coordinador(String nombre, String correo, String contrasena) {
    }
}
