package ec.edu.uteq.presus.recursos.web;

import ec.edu.uteq.presus.recursos.comun.Respuesta;
import ec.edu.uteq.presus.recursos.seguridad.UsuarioActual;
import ec.edu.uteq.presus.recursos.solicitud.Estado;
import ec.edu.uteq.presus.recursos.solicitud.ServicioSolicitudes;
import ec.edu.uteq.presus.recursos.web.Dto.CambioEstado;
import ec.edu.uteq.presus.recursos.web.Dto.SolicitudActualizacion;
import ec.edu.uteq.presus.recursos.web.Dto.SolicitudEntrada;
import ec.edu.uteq.presus.recursos.web.Dto.SolicitudVista;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador de solicitudes. Desde fuera se llama como /api/resources/... a través del gateway. */
@RestController
@RequestMapping("/resources")
public class SolicitudControlador {

    private final ServicioSolicitudes servicio;

    public SolicitudControlador(ServicioSolicitudes servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Respuesta<List<SolicitudVista>> listar(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestParam(required = false) Estado estado) {
        List<SolicitudVista> lista = servicio.listar(UsuarioActual.de(jwt), estado).stream()
                .map(SolicitudVista::de).toList();
        return Respuesta.exito(lista, lista.size() + " solicitud(es)");
    }

    @PostMapping
    public ResponseEntity<Respuesta<SolicitudVista>> crear(@AuthenticationPrincipal Jwt jwt,
                                                           @Valid @RequestBody SolicitudEntrada e) {
        var creada = servicio.crear(UsuarioActual.de(jwt), e.titulo(), e.tutor());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Respuesta.exito(SolicitudVista.de(creada), "Solicitud registrada"));
    }

    @GetMapping("/{id}")
    public Respuesta<SolicitudVista> obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return Respuesta.exito(SolicitudVista.de(servicio.obtener(UsuarioActual.de(jwt), id)), "Solicitud encontrada");
    }

    @PutMapping("/{id}")
    public Respuesta<SolicitudVista> actualizar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                @Valid @RequestBody SolicitudActualizacion cambios) {
        return Respuesta.exito(SolicitudVista.de(servicio.actualizar(UsuarioActual.de(jwt), id, cambios)),
                "Solicitud actualizada");
    }

    @DeleteMapping("/{id}")
    public Respuesta<Void> eliminar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        servicio.eliminar(UsuarioActual.de(jwt), id);
        return Respuesta.exito(null, "Solicitud eliminada");
    }

    @PatchMapping("/{id}/estado")
    public Respuesta<SolicitudVista> cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstado c) {
        return Respuesta.exito(SolicitudVista.de(servicio.cambiarEstado(id, c.estado(), c.observacion())),
                "Estado cambiado a " + c.estado());
    }
}
