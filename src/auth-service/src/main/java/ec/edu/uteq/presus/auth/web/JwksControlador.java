package ec.edu.uteq.presus.auth.web;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Publica solo la clave pública (formato JWKS estándar, sin el envoltorio status/data). */
@RestController
public class JwksControlador {

    private final JWKSet claves;

    public JwksControlador(RSAKey claveRsa) {
        this.claves = new JWKSet(claveRsa.toPublicJWK());
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return claves.toJSONObject();
    }
}
