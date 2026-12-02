package ec.edu.uteq.presus.auth.seguridad;

import ec.edu.uteq.presus.auth.comun.ErrorNegocio;
import ec.edu.uteq.presus.auth.token.TokenRenovacion;
import ec.edu.uteq.presus.auth.token.TokenRenovacionRepositorio;
import ec.edu.uteq.presus.auth.usuario.Rol;
import ec.edu.uteq.presus.auth.usuario.Usuario;
import ec.edu.uteq.presus.auth.usuario.UsuarioRepositorio;
import ec.edu.uteq.presus.auth.web.Dto.Tokens;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.nimbusds.jose.jwk.RSAKey;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/** Gestor de cuentas: registro, credenciales, emisión del JWT y rotación del token de renovación. */
@Service
public class ServicioCuentas {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepositorio usuarios;
    private final TokenRenovacionRepositorio renovaciones;
    private final PasswordEncoder contrasenas;
    private final JwtEncoder firmador;
    private final RSAKey claveRsa;
    private final PropiedadesAuth propiedades;

    public ServicioCuentas(UsuarioRepositorio usuarios, TokenRenovacionRepositorio renovaciones,
                           PasswordEncoder contrasenas, JwtEncoder firmador, RSAKey claveRsa,
                           PropiedadesAuth propiedades) {
        this.usuarios = usuarios;
        this.renovaciones = renovaciones;
        this.contrasenas = contrasenas;
        this.firmador = firmador;
        this.claveRsa = claveRsa;
        this.propiedades = propiedades;
    }

    /** El registro crea siempre un ESTUDIANTE; nadie se registra como coordinador. */
    @Transactional
    public Usuario registrar(String nombre, String correo, String contrasena) {
        String correoNormal = normalizar(correo);
        if (usuarios.existsByCorreo(correoNormal)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        return usuarios.save(new Usuario(nombre.trim(), correoNormal, contrasenas.encode(contrasena), Rol.ESTUDIANTE));
    }

    @Transactional
    public Tokens iniciarSesion(String correo, String contrasena) {
        Usuario usuario = usuarios.findByCorreo(normalizar(correo))
                .filter(u -> contrasenas.matches(contrasena, u.getContrasenaHash()))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return emitir(usuario);
    }

    /**
     * Cambia un token de renovación por un par nuevo y anula el anterior (rotación). Si llega uno ya usado, alguien
     * lo copió: se anulan todos los del usuario y tiene que iniciar sesión otra vez.
     */
    @Transactional(noRollbackFor = ErrorNegocio.class)
    public Tokens renovar(String tokenRenovacion) {
        TokenRenovacion guardado = renovaciones.findByHash(sha256(tokenRenovacion))
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token de renovación desconocido"));
        if (guardado.yaUsado()) {
            renovaciones.anularTodosDelUsuario(guardado.getUsuarioId());
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED,
                    "Token de renovación ya usado; se cerraron todas las sesiones del usuario");
        }
        if (guardado.getExpiraEn().isBefore(Instant.now())) {
            throw new ErrorNegocio(HttpStatus.UNAUTHORIZED, "Token de renovación vencido");
        }
        guardado.marcarUsado();
        Usuario usuario = usuarios.findById(guardado.getUsuarioId())
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.UNAUTHORIZED, "La cuenta ya no existe"));
        return emitir(usuario);
    }

    /** Crea la cuenta del coordinador si no existe (datos del archivo .env). */
    @Transactional
    public void crearCoordinadorSiFalta(String nombre, String correo, String contrasena) {
        String correoNormal = normalizar(correo);
        if (!usuarios.existsByCorreo(correoNormal)) {
            usuarios.save(new Usuario(nombre, correoNormal, contrasenas.encode(contrasena), Rol.COORDINADOR));
        }
    }

    private Tokens emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant vence = ahora.plus(propiedades.jwt().duracion());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(propiedades.jwt().emisor())
                .subject(String.valueOf(usuario.getId()))
                .claim("rol", usuario.getRol().name())
                .issuedAt(ahora)
                .expiresAt(vence)
                .id(UUID.randomUUID().toString())
                .build();
        JwsHeader cabecera = JwsHeader.with(SignatureAlgorithm.RS256).keyId(claveRsa.getKeyID()).build();
        String jwt = firmador.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();

        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String renovacion = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        renovaciones.save(new TokenRenovacion(usuario.getId(), sha256(renovacion),
                ahora.plus(propiedades.renovacion().duracion())));

        return new Tokens(jwt, renovacion, "Bearer", propiedades.jwt().duracion().toSeconds());
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static String sha256(String valor) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
