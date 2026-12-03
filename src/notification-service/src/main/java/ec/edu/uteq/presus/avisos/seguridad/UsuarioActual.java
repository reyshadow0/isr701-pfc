package ec.edu.uteq.presus.avisos.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

/** Quién llama, leído del JWT: id (claim sub) y rol. Notificaciones no le pregunta nada a Usuarios. */
public record UsuarioActual(Long id, String rol) {

    public static UsuarioActual de(Jwt jwt) {
        return new UsuarioActual(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("rol"));
    }

    public boolean es(String unRol) {
        return unRol.equals(rol);
    }
}
