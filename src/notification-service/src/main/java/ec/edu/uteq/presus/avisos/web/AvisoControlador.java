package ec.edu.uteq.presus.avisos.web;

import ec.edu.uteq.presus.avisos.aviso.ServicioAvisos;
import ec.edu.uteq.presus.avisos.comun.Respuesta;
import ec.edu.uteq.presus.avisos.seguridad.UsuarioActual;
import ec.edu.uteq.presus.avisos.web.Dto.AvisoEntrada;
import ec.edu.uteq.presus.avisos.web.Dto.AvisoVista;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador de avisos. Desde fuera se llama como /api/notifications/... a través del gateway. */
@RestController
@RequestMapping("/notifications")
public class AvisoControlador {

    private final ServicioAvisos servicio;

    public AvisoControlador(ServicioAvisos servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Respuesta<List<AvisoVista>> listar(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(required = false) Boolean leido) {
        List<AvisoVista> lista = servicio.listar(UsuarioActual.de(jwt).id(), leido).stream()
                .map(AvisoVista::de).toList();
        return Respuesta.exito(lista, lista.size() + " aviso(s)");
    }

    /** Solo el coordinador, para avisos escritos a mano. Los de estado llegan por RabbitMQ. */
    @PostMapping
    public ResponseEntity<Respuesta<AvisoVista>> crear(@Valid @RequestBody AvisoEntrada e) {
        AvisoVista creado = AvisoVista.de(servicio.crearManual(e.destinatarioId(), e.mensaje()));
        return ResponseEntity.status(HttpStatus.CREATED).body(Respuesta.exito(creado, "Aviso creado"));
    }

    @PutMapping("/{id}/leido")
    public Respuesta<AvisoVista> marcarLeido(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return Respuesta.exito(AvisoVista.de(servicio.marcarLeido(UsuarioActual.de(jwt).id(), id)),
                "Aviso marcado como leído");
    }
}
