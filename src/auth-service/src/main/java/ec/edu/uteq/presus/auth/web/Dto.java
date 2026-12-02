package ec.edu.uteq.presus.auth.web;

import ec.edu.uteq.presus.auth.usuario.Rol;
import ec.edu.uteq.presus.auth.usuario.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpos de entrada y salida de auth-service (esquemas de docs/api/auth-service.yaml). */
public final class Dto {

    private Dto() {
    }

    public record RegistroEntrada(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Email String correo,
            @NotBlank @Size(min = 8, max = 72) String contrasena) {
    }

    public record LoginEntrada(@NotBlank @Email String correo, @NotBlank String contrasena) {
    }

    public record RenovarEntrada(@NotBlank String tokenRenovacion) {
    }

    public record Tokens(String token, String tokenRenovacion, String tipo, long expiraEn) {
    }

    public record UsuarioVista(Long id, String nombre, String correo, Rol rol) {
        public static UsuarioVista de(Usuario u) {
            return new UsuarioVista(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
        }
    }

    public record Identidad(Long id, String rol) {
    }
}
