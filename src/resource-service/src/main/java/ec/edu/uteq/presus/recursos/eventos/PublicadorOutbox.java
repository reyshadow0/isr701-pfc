package ec.edu.uteq.presus.recursos.eventos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

/** Saca los eventos de la tabla outbox y los publica en RabbitMQ. Si el broker no responde, reintenta después. */
@Component
@ConditionalOnProperty(name = "app.outbox.activo", havingValue = "true", matchIfMissing = true)
public class PublicadorOutbox {

    public static final String INTERCAMBIO = "presus.eventos";
    private static final Logger log = LoggerFactory.getLogger(PublicadorOutbox.class);

    private final EventoPendienteRepositorio pendientes;
    private final RabbitTemplate rabbit;

    public PublicadorOutbox(EventoPendienteRepositorio pendientes, RabbitTemplate rabbit) {
        this.pendientes = pendientes;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${app.outbox.cada:PT1S}")
    @Transactional
    public void publicarPendientes() {
        for (EventoPendiente e : pendientes.findTop50ByEnviadoEnIsNullOrderByCreadoEnAsc()) {
            Message mensaje = MessageBuilder.withBody(e.getCarga().getBytes(StandardCharsets.UTF_8))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setContentEncoding("UTF-8")
                    .setMessageId(e.getId().toString())
                    .setType(e.getTipo())
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                    .build();
            try {
                rabbit.send(INTERCAMBIO, e.getClaveEnrutamiento(), mensaje);
                e.marcarEnviado();
            } catch (AmqpException ex) {
                log.warn("RabbitMQ no disponible; {} queda pendiente: {}", e.getId(), ex.getMessage());
                return;
            }
        }
    }

    /** El intercambio lo declara quien publica; cada consumidor declara su propia cola. */
    @Configuration
    static class Intercambio {
        @Bean
        TopicExchange intercambioEventos() {
            return new TopicExchange(INTERCAMBIO, true, false);
        }
    }
}
