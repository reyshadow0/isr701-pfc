package ec.edu.uteq.presus.auth.token;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Token de renovación: solo se guarda su hash SHA-256, nunca el valor que recibe el cliente. */
@Entity
@Table(name = "tokens_renovacion")
public class TokenRenovacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, unique = true, length = 64)
    private String hash;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    /** Cuándo se cambió por uno nuevo; si llega otra vez, alguien lo copió. */
    @Column(name = "usado_en")
    private Instant usadoEn;

    @Column(nullable = false)
    private boolean anulado;

    protected TokenRenovacion() {
    }

    public TokenRenovacion(Long usuarioId, String hash, Instant expiraEn) {
        this.usuarioId = usuarioId;
        this.hash = hash;
        this.expiraEn = expiraEn;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }

    public boolean yaUsado() {
        return usadoEn != null || anulado;
    }

    public void marcarUsado() {
        this.usadoEn = Instant.now();
    }

    public void anular() {
        this.anulado = true;
    }
}
