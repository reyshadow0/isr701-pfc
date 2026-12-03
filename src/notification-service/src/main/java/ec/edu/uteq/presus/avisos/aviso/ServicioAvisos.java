package ec.edu.uteq.presus.avisos.aviso;

import ec.edu.uteq.presus.avisos.comun.ErrorNegocio;
import ec.edu.uteq.presus.avisos.eventos.EstadoCambiado;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestor de avisos: los crea (por evento o a mano) y los muestra solo a su destinatario. */
@Service
public class ServicioAvisos {

    private final AvisoRepositorio avisos;

    public ServicioAvisos(AvisoRepositorio avisos) {
        this.avisos = avisos;
    }

    /** Devuelve false si el evento ya se había procesado. */
    @Transactional
    public boolean crearDesde(EstadoCambiado e) {
        if (avisos.existsByEventoId(e.eventoId())) {
            return false;
        }
        avisos.save(Aviso.deEvento(e.eventoId(), e.estudianteId(), e.solicitudId(), mensajePara(e)));
        return true;
    }

    @Transactional
    public Aviso crearManual(Long destinatarioId, String mensaje) {
        return avisos.save(Aviso.manual(destinatarioId, mensaje.trim()));
    }

    @Transactional(readOnly = true)
    public List<Aviso> listar(Long destinatarioId, Boolean leido) {
        return leido == null
                ? avisos.findByDestinatarioIdOrderByIdDesc(destinatarioId)
                : avisos.findByDestinatarioIdAndLeidoOrderByIdDesc(destinatarioId, leido);
    }

    @Transactional
    public Aviso marcarLeido(Long usuarioId, Long id) {
        Aviso aviso = avisos.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "No existe el aviso " + id));
        if (!aviso.getDestinatarioId().equals(usuarioId)) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "El aviso es de otro usuario");
        }
        aviso.marcarLeido();
        return aviso;
    }

    /** Identifica la solicitud y no lleva notas (HU-11). */
    private static String mensajePara(EstadoCambiado e) {
        String solicitud = "Tu solicitud " + e.solicitudId();
        return switch (e.estadoNuevo()) {
            case "REGISTRADA" -> solicitud + " quedó registrada.";
            case "EN_REVISION" -> solicitud + " está en revisión.";
            case "APROBADA" -> solicitud + " fue aprobada.";
            case "OBSERVADA" -> solicitud + " tiene una observación: " + e.observacion();
            default -> throw new IllegalArgumentException("Estado desconocido: " + e.estadoNuevo());
        };
    }
}
