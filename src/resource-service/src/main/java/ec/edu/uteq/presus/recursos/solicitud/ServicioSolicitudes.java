package ec.edu.uteq.presus.recursos.solicitud;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uteq.presus.recursos.comun.ErrorNegocio;
import ec.edu.uteq.presus.recursos.eventos.EstadoCambiado;
import ec.edu.uteq.presus.recursos.eventos.EventoPendiente;
import ec.edu.uteq.presus.recursos.eventos.EventoPendienteRepositorio;
import ec.edu.uteq.presus.recursos.seguridad.UsuarioActual;
import ec.edu.uteq.presus.recursos.web.Dto.SolicitudActualizacion;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Gestor de expedientes: reglas de quién puede hacer qué con cada solicitud. */
@Service
public class ServicioSolicitudes {

    private static final String ESTUDIANTE = "ESTUDIANTE";
    private static final String DIRECTOR = "DIRECTOR";

    private final SolicitudRepositorio solicitudes;
    private final EventoPendienteRepositorio outbox;
    private final ObjectMapper json;

    public ServicioSolicitudes(SolicitudRepositorio solicitudes, EventoPendienteRepositorio outbox, ObjectMapper json) {
        this.solicitudes = solicitudes;
        this.outbox = outbox;
        this.json = json;
    }

    /** El estudiante ve solo las suyas; los demás roles ven todas. */
    @Transactional(readOnly = true)
    public List<Solicitud> listar(UsuarioActual usuario, Estado estado) {
        if (usuario.es(ESTUDIANTE)) {
            return estado == null
                    ? solicitudes.findByEstudianteIdOrderByIdAsc(usuario.id())
                    : solicitudes.findByEstudianteIdAndEstadoOrderByIdAsc(usuario.id(), estado);
        }
        return estado == null ? solicitudes.findAllByOrderByIdAsc() : solicitudes.findByEstadoOrderByIdAsc(estado);
    }

    @Transactional(readOnly = true)
    public Solicitud obtener(UsuarioActual usuario, Long id) {
        Solicitud s = buscar(id);
        if (usuario.es(ESTUDIANTE) && !s.getEstudianteId().equals(usuario.id())) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "La solicitud es de otro estudiante");
        }
        return s;
    }

    /** Guarda la solicitud y deja EstadoCambiado en el outbox (sin estado anterior), en la misma transacción. */
    @Transactional
    public Solicitud crear(UsuarioActual usuario, String titulo, String tutor) {
        Solicitud s = solicitudes.save(new Solicitud(titulo.trim(), tutor.trim(), usuario.id()));
        dejarEnOutbox(s, null, null);
        return s;
    }

    /** El estudiante dueño cambia título y tutor; el director registra el porcentaje de URKUND. */
    @Transactional
    public Solicitud actualizar(UsuarioActual usuario, Long id, SolicitudActualizacion cambios) {
        Solicitud s = buscar(id);
        boolean cambiaDatos = cambios.titulo() != null || cambios.tutor() != null;
        if (usuario.es(ESTUDIANTE)) {
            duenio(usuario, s);
            if (cambios.porcentajeUrkund() != null) {
                throw new ErrorNegocio(HttpStatus.FORBIDDEN, "Solo el director registra el porcentaje de URKUND");
            }
            if (s.getEstado() != Estado.REGISTRADA && s.getEstado() != Estado.OBSERVADA) {
                throw new ErrorNegocio(HttpStatus.CONFLICT,
                        "Solo se cambian los datos de una solicitud REGISTRADA u OBSERVADA");
            }
            s.cambiarDatos(cambios.titulo(), cambios.tutor());
        } else if (usuario.es(DIRECTOR)) {
            if (cambiaDatos) {
                throw new ErrorNegocio(HttpStatus.FORBIDDEN, "El director solo registra el porcentaje de URKUND");
            }
            if (cambios.porcentajeUrkund() == null) {
                throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Falta porcentajeUrkund");
            }
            s.registrarUrkund(cambios.porcentajeUrkund());
        } else {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "Tu rol no permite cambiar la solicitud");
        }
        return s;
    }

    @Transactional
    public void eliminar(UsuarioActual usuario, Long id) {
        Solicitud s = buscar(id);
        duenio(usuario, s);
        if (s.getEstado() != Estado.REGISTRADA) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "Solo se elimina una solicitud REGISTRADA");
        }
        solicitudes.delete(s);
    }

    /**
     * Cambia el estado y deja EstadoCambiado en la tabla outbox, en la misma transacción. Si la base confirma, el
     * evento sale aunque RabbitMQ esté caído en ese momento.
     */
    @Transactional
    public Solicitud cambiarEstado(Long id, Estado nuevo, String observacion) {
        Solicitud s = buscar(id);
        Estado anterior = s.getEstado();
        if (!anterior.puedePasarA(nuevo)) {
            throw new ErrorNegocio(HttpStatus.CONFLICT, "No se puede pasar de " + anterior + " a " + nuevo);
        }
        if (nuevo == Estado.OBSERVADA && (observacion == null || observacion.isBlank())) {
            throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "Para OBSERVADA hace falta la observación");
        }
        s.cambiarEstado(nuevo, observacion);
        dejarEnOutbox(s, anterior, observacion);
        return s;
    }

    private void dejarEnOutbox(Solicitud s, Estado anterior, String observacion) {
        EstadoCambiado evento = new EstadoCambiado(UUID.randomUUID(), EstadoCambiado.TIPO, 1, Instant.now(),
                s.getId(), s.getEstudianteId(), anterior == null ? null : anterior.name(), s.getEstado().name(),
                observacion);
        outbox.save(new EventoPendiente(evento.eventoId(), EstadoCambiado.TIPO, EstadoCambiado.CLAVE_ENRUTAMIENTO,
                aJson(evento)));
    }

    private Solicitud buscar(Long id) {
        return solicitudes.findById(id)
                .orElseThrow(() -> new ErrorNegocio(HttpStatus.NOT_FOUND, "No existe la solicitud " + id));
    }

    private static void duenio(UsuarioActual usuario, Solicitud s) {
        if (!s.getEstudianteId().equals(usuario.id())) {
            throw new ErrorNegocio(HttpStatus.FORBIDDEN, "La solicitud es de otro estudiante");
        }
    }

    private String aJson(Object evento) {
        try {
            return json.writeValueAsString(evento);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo convertir el evento a JSON", e);
        }
    }
}
