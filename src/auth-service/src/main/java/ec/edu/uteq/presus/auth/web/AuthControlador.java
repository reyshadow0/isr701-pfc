package ec.edu.uteq.presus.auth.web;

import ec.edu.uteq.presus.auth.comun.Respuesta;
import ec.edu.uteq.presus.auth.seguridad.ServicioCuentas;
import ec.edu.uteq.presus.auth.usuario.Usuario;
import ec.edu.uteq.presus.auth.web.Dto.Identidad;
import ec.edu.uteq.presus.auth.web.Dto.LoginEntrada;
import ec.edu.uteq.presus.auth.web.Dto.RegistroEntrada;
import ec.edu.uteq.presus.auth.web.Dto.RenovarEntrada;
import ec.edu.uteq.presus.auth.web.Dto.Tokens;
import ec.edu.uteq.presus.auth.web.Dto.UsuarioVista;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthControlador {

    private final ServicioCuentas cuentas;

    public AuthControlador(ServicioCuentas cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping("/register")
    public ResponseEntity<Respuesta<UsuarioVista>> registrar(@Valid @RequestBody RegistroEntrada e) {
        Usuario creado = cuentas.registrar(e.nombre(), e.correo(), e.contrasena());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Respuesta.exito(UsuarioVista.de(creado), "Cuenta creada"));
    }

    @PostMapping("/login")
    public Respuesta<Tokens> iniciarSesion(@Valid @RequestBody LoginEntrada e) {
        return Respuesta.exito(cuentas.iniciarSesion(e.correo(), e.contrasena()), "Sesión iniciada");
    }

    @PostMapping("/refresh")
    public Respuesta<Tokens> renovar(@Valid @RequestBody RenovarEntrada e) {
        return Respuesta.exito(cuentas.renovar(e.tokenRenovacion()), "Token renovado");
    }

    /**
     * Lo llama Nginx con auth_request antes de dejar pasar cada petición. Si el JWT no sirve, Spring Security
     * responde 401 antes de llegar aquí. Los encabezados X-Usuario-* los puede reenviar el gateway.
     */
    @GetMapping("/validate")
    public ResponseEntity<Respuesta<Identidad>> validar(@AuthenticationPrincipal Jwt jwt) {
        Identidad identidad = new Identidad(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("rol"));
        return ResponseEntity.ok()
                .header("X-Usuario-Id", String.valueOf(identidad.id()))
                .header("X-Usuario-Rol", identidad.rol())
                .body(Respuesta.exito(identidad, "Token válido"));
    }
}
