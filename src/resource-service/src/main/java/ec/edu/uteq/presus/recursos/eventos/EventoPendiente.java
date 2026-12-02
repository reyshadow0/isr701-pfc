package ec.edu.uteq.presus.recursos.eventos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Fila de la tabla outbox. Se guarda en la misma transacción que el cambio de estado, así que el evento no se pierde
 * si RabbitMQ está caído: el publicador lo reintenta hasta que sale.
 */
@Entity
@Table(name = "outbox")
public class EventoPendiente {

    @Id
    private UUID id;

    @Column(nullable = false, length = 60)
    private String tipo;

    @Column(name = "clave_enrutamiento", nullable = false, length = 80)
    private String claveEnrutamiento;

    @Column(nullable = false, length = 4000)
    private String carga;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @Column(name = "enviado_en")
    private Instant enviadoEn;

    protected EventoPendiente() {
    }

    public EventoPendiente(UUID id, String tipo, String claveEnrutamiento, String carga) {
        this.id = id;
        this.tipo = tipo;
        this.claveEnrutamiento = claveEnrutamiento;
        this.carga = carga;
        this.creadoEn = Instant.now();
    }

    public void marcarEnviado() {
        this.enviadoEn = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getClaveEnrutamiento() {
        return claveEnrutamiento;
    }

    public String getCarga() {
        return carga;
    }

    public Instant getEnviadoEn() {
        return enviadoEn;
    }
}
