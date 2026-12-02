package ec.edu.uteq.presus.recursos.comun;

import org.springframework.http.HttpStatus;

/** Error esperado (credenciales malas, correo repetido…) con el código HTTP que le corresponde. */
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus estado;

    public ErrorNegocio(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
