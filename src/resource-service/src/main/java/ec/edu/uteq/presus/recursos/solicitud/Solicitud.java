package ec.edu.uteq.presus.recursos.solicitud;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Solicitud de pre-sustentación: el recurso principal de resource-service. */
@Entity
@Table(name = "solicitudes")
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 250)
    private String titulo;

    @Column(nullable = false, length = 120)
    private String tutor;

    /** Id del estudiante: el claim sub del JWT. No se consulta a Usuarios. */
    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    @Column(name = "porcentaje_urkund")
    private Double porcentajeUrkund;

    @Column(length = 500)
    private String observacion;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    @Column(name = "actualizada_en", nullable = false)
    private Instant actualizadaEn;

    protected Solicitud() {
    }

    public Solicitud(String titulo, String tutor, Long estudianteId) {
        this.titulo = titulo;
        this.tutor = tutor;
        this.estudianteId = estudianteId;
        this.estado = Estado.REGISTRADA;
        this.creadaEn = Instant.now();
        this.actualizadaEn = this.creadaEn;
    }

    public void cambiarDatos(String titulo, String tutor) {
        if (titulo != null) {
            this.titulo = titulo;
        }
        if (tutor != null) {
            this.tutor = tutor;
        }
        this.actualizadaEn = Instant.now();
    }

    public void registrarUrkund(Double porcentaje) {
        this.porcentajeUrkund = porcentaje;
        this.actualizadaEn = Instant.now();
    }

    public void cambiarEstado(Estado nuevo, String observacion) {
        this.estado = nuevo;
        this.observacion = observacion;
        this.actualizadaEn = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getTutor() {
        return tutor;
    }

    public Long getEstudianteId() {
        return estudianteId;
    }

    public Estado getEstado() {
        return estado;
    }

    public Double getPorcentajeUrkund() {
        return porcentajeUrkund;
    }

    public String getObservacion() {
        return observacion;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public Instant getActualizadaEn() {
        return actualizadaEn;
    }
}
