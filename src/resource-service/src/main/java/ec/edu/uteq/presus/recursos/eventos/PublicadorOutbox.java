package ec.edu.uteq.presus.recursos.eventos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Saca los eventos de la tabla outbox y los publica en RabbitMQ. Un evento se marca como enviado solo cuando RabbitMQ
 * confirma que lo recibió y que había una cola para él; si no, queda pendiente y se reintenta.
 */
@Component
@ConditionalOnProperty(name = "app.outbox.activo", havingValue = "true", matchIfMissing = true)
public class PublicadorOutbox {

    public static final String INTERCAMBIO = "presus.eventos";
    private static final long ESPERA_CONFIRMACION_S = 5;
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
            String problema = enviar(e, mensaje);
            if (problema != null) {
                log.warn("{} queda pendiente: {}", e.getId(), problema);
                return; // los demás esperan, para no perder el orden
            }
            e.marcarEnviado();
        }
    }

    /** Publica y espera la respuesta de RabbitMQ. Devuelve null si el mensaje quedó en una cola. */
    private String enviar(EventoPendiente e, Message mensaje) {
        CorrelationData envio = new CorrelationData(e.getId().toString());
        try {
            rabbit.send(INTERCAMBIO, e.getClaveEnrutamiento(), mensaje, envio);
            CorrelationData.Confirm respuesta = envio.getFuture().get(ESPERA_CONFIRMACION_S, TimeUnit.SECONDS);
            if (!respuesta.isAck()) {
                return "RabbitMQ lo rechazó: " + respuesta.getReason();
            }
            return envio.getReturned() == null ? null : "todavía no hay una cola para " + e.getClaveEnrutamiento();
        } catch (AmqpException | ExecutionException ex) {
            return "RabbitMQ no disponible: " + ex.getMessage();
        } catch (TimeoutException ex) {
            return "RabbitMQ no confirmó en " + ESPERA_CONFIRMACION_S + " s";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "el servicio se está apagando";
        }
    }

    /** El intercambio se declara igual en los dos servicios; la cola, solo en el que la consume. */
    @Configuration
    static class Intercambio {
        @Bean
        TopicExchange intercambioEventos() {
            return new TopicExchange(INTERCAMBIO, true, false);
        }
    }
}
