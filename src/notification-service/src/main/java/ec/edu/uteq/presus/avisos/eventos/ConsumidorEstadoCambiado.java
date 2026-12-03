package ec.edu.uteq.presus.avisos.eventos;

import ec.edu.uteq.presus.avisos.aviso.ServicioAvisos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Si falla, se reintenta tres veces (application.yml) y después el mensaje pasa a la cola de fallidos. */
@Component
public class ConsumidorEstadoCambiado {

    private static final Logger log = LoggerFactory.getLogger(ConsumidorEstadoCambiado.class);

    private final ServicioAvisos avisos;

    public ConsumidorEstadoCambiado(ServicioAvisos avisos) {
        this.avisos = avisos;
    }

    @RabbitListener(queues = ColasConfig.COLA)
    public void recibir(EstadoCambiado evento) {
        boolean nuevo = avisos.crearDesde(evento);
        log.info("EstadoCambiado {} de la solicitud {}: {}", evento.eventoId(), evento.solicitudId(),
                nuevo ? "aviso creado" : "repetido, se descarta");
    }
}
