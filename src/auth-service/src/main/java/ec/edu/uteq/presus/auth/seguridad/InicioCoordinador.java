package ec.edu.uteq.presus.auth.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Al arrancar, crea la cuenta del coordinador con COORDINADOR_CORREO y COORDINADOR_CONTRASENA del .env. */
@Component
public class InicioCoordinador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InicioCoordinador.class);

    private final ServicioCuentas cuentas;
    private final PropiedadesAuth propiedades;

    public InicioCoordinador(ServicioCuentas cuentas, PropiedadesAuth propiedades) {
        this.cuentas = cuentas;
        this.propiedades = propiedades;
    }

    @Override
    public void run(ApplicationArguments args) {
        PropiedadesAuth.Coordinador c = propiedades.coordinador();
        if (c == null || c.correo() == null || c.correo().isBlank() || c.contrasena() == null || c.contrasena().isBlank()) {
            log.warn("Sin COORDINADOR_CORREO o COORDINADOR_CONTRASENA: no se crea la cuenta del coordinador");
            return;
        }
        cuentas.crearCoordinadorSiFalta(c.nombre(), c.correo(), c.contrasena());
        log.info("Cuenta del coordinador lista");
    }
}
