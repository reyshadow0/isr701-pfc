package ec.edu.uteq.presus.avisos.eventos;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cola de este servicio. El intercambio se declara igual que en resource-service: así no importa cuál de los dos
 * arranca primero.
 */
@Configuration
public class ColasConfig {

    public static final String INTERCAMBIO = "presus.eventos";
    public static final String CLAVE = "solicitud.estado-cambiado";
    public static final String COLA = "notificaciones.estado-cambiado";
    public static final String COLA_FALLIDOS = COLA + ".fallidos";

    @Bean
    TopicExchange intercambioEventos() {
        return new TopicExchange(INTERCAMBIO, true, false);
    }

    /** Un mensaje rechazado después de los reintentos pasa a la cola de fallidos. */
    @Bean
    Queue colaEstadoCambiado() {
        return QueueBuilder.durable(COLA).deadLetterExchange("").deadLetterRoutingKey(COLA_FALLIDOS).build();
    }

    @Bean
    Queue colaFallidos() {
        return QueueBuilder.durable(COLA_FALLIDOS).build();
    }

    @Bean
    Binding enlaceEstadoCambiado(Queue colaEstadoCambiado, TopicExchange intercambioEventos) {
        return BindingBuilder.bind(colaEstadoCambiado).to(intercambioEventos).with(CLAVE);
    }

    @Bean
    Jackson2JsonMessageConverter convertidorJson(ObjectMapper json) {
        return new Jackson2JsonMessageConverter(json);
    }
}
