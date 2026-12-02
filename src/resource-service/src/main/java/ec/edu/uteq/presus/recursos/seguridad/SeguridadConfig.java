package ec.edu.uteq.presus.recursos.seguridad;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKMatcher;
import com.nimbusds.jose.jwk.JWKSelector;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import ec.edu.uteq.presus.recursos.comun.Respuesta;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.net.URI;
import java.net.MalformedURLException;

/**
 * Segunda revisión del token (la primera la hace Nginx): firma con la clave pública de auth-service, vencimiento y
 * emisor. El rol sale del claim "rol" y se usa como ROLE_ESTUDIANTE, ROLE_COORDINADOR, etc.
 */
@Configuration
public class SeguridadConfig {

    private static final Logger log = LoggerFactory.getLogger(SeguridadConfig.class);

    /** Fuente de claves: descarga el JWKS, lo guarda en caché y lo vuelve a pedir si llega un kid desconocido. */
    @Bean
    JWKSource<SecurityContext> fuenteClaves(@Value("${app.auth.jwks-uri}") String jwksUri) throws MalformedURLException {
        return JWKSourceBuilder.create(URI.create(jwksUri).toURL()).retrying(true).build();
    }

    @Bean
    JwtDecoder jwtDecoder(JWKSource<SecurityContext> fuenteClaves, @Value("${app.auth.emisor}") String emisor) {
        DefaultJWTProcessor<SecurityContext> procesador = new DefaultJWTProcessor<>();
        procesador.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, fuenteClaves));
        procesador.setJWTClaimsSetVerifier((claims, contexto) -> { }); // los valida Spring, abajo
        NimbusJwtDecoder decoder = new NimbusJwtDecoder(procesador);
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emisor));
        return decoder;
    }

    /** Pide la clave pública al arrancar. Si auth-service todavía no responde, se pide con el primer token. */
    @EventListener(ApplicationReadyEvent.class)
    public void pedirClavePublica(ApplicationReadyEvent evento) {
        @SuppressWarnings("unchecked")
        JWKSource<SecurityContext> fuente = evento.getApplicationContext().getBean("fuenteClaves", JWKSource.class);
        try {
            int n = fuente.get(new JWKSelector(new JWKMatcher.Builder().build()), null).size();
            log.info("Clave pública de auth-service recibida ({} clave(s))", n);
        } catch (Exception e) {
            log.warn("No se pudo pedir la clave pública todavía: {}", e.getMessage());
        }
    }

    @Bean
    JwtAuthenticationConverter convertidorRoles() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(roles);
        return convertidor;
    }

    @Bean
    SecurityFilterChain cadena(HttpSecurity http, ObjectMapper json, JwtAuthenticationConverter convertidorRoles)
            throws Exception {
        AuthenticationEntryPoint sinToken = (peticion, respuesta, e) ->
                escribir(respuesta, json, HttpServletResponse.SC_UNAUTHORIZED, "Falta el token o no es válido");
        AccessDeniedHandler sinPermiso = (peticion, respuesta, e) ->
                escribir(respuesta, json, HttpServletResponse.SC_FORBIDDEN, "Tu rol no permite esta operación");

        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/actuator/health/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/resources").hasRole("ESTUDIANTE")
                        .requestMatchers(HttpMethod.DELETE, "/resources/*").hasRole("ESTUDIANTE")
                        .requestMatchers(HttpMethod.PATCH, "/resources/*/estado").hasRole("COORDINADOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(convertidorRoles))
                        .authenticationEntryPoint(sinToken)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(e -> e.authenticationEntryPoint(sinToken).accessDeniedHandler(sinPermiso));
        return http.build();
    }

    private static void escribir(HttpServletResponse respuesta, ObjectMapper json, int codigo, String mensaje)
            throws IOException {
        respuesta.setStatus(codigo);
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        json.writeValue(respuesta.getOutputStream(), Respuesta.error(mensaje));
    }
}
