package ec.edu.uteq.presus.avisos.aviso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "avisos")
public class Aviso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Único: si el mismo evento llega dos veces, el segundo no crea otro aviso. Es null en los avisos manuales. */
    @Column(name = "evento_id", unique = true)
    private UUID eventoId;

    @Column(name = "destinatario_id", nullable = false)
    private Long destinatarioId;

    @Column(name = "solicitud_id")
    private Long solicitudId;

    @Column(nullable = false, length = 700)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Origen origen;

    @Column(nullable = false)
    private boolean leido;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Aviso() {
    }

    private Aviso(UUID eventoId, Long destinatarioId, Long solicitudId, String mensaje, Origen origen) {
        this.eventoId = eventoId;
        this.destinatarioId = destinatarioId;
        this.solicitudId = solicitudId;
        this.mensaje = mensaje;
        this.origen = origen;
        this.creadoEn = Instant.now();
    }

    public static Aviso deEvento(UUID eventoId, Long destinatarioId, Long solicitudId, String mensaje) {
        return new Aviso(eventoId, destinatarioId, solicitudId, mensaje, Origen.EVENTO);
    }

    public static Aviso manual(Long destinatarioId, String mensaje) {
        return new Aviso(null, destinatarioId, null, mensaje, Origen.MANUAL);
    }

    public void marcarLeido() {
        this.leido = true;
    }

    public Long getId() {
        return id;
    }

    public Long getDestinatarioId() {
        return destinatarioId;
    }

    public Long getSolicitudId() {
        return solicitudId;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Origen getOrigen() {
        return origen;
    }

    public boolean isLeido() {
        return leido;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
