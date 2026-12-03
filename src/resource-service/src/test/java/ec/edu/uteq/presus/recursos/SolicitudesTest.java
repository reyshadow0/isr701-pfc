package ec.edu.uteq.presus.recursos;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uteq.presus.recursos.eventos.EventoPendiente;
import ec.edu.uteq.presus.recursos.eventos.EventoPendienteRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Reglas de resource-service con tokens simulados (la firma real la prueba el flujo completo con Docker). */
@SpringBootTest
@AutoConfigureMockMvc
class SolicitudesTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    EventoPendienteRepositorio outbox;

    private static JwtRequestPostProcessor usuario(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id)).claim("rol", rol))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/resources")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is("error")));
    }

    @Test
    void cicloDeUnaSolicitud() throws Exception {
        String cuerpo = "{\"titulo\":\"Sistema de reservas\",\"tutor\":\"Ing. Juan Pérez\"}";
        String creada = mvc.perform(post("/resources").with(usuario(7, "ESTUDIANTE"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.estado", is("REGISTRADA")))
                .andExpect(jsonPath("$.data.estudianteId", is(7)))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(creada).at("/data/id").asLong();

        // Solo el estudiante crea; otro estudiante no ve la solicitud ajena
        mvc.perform(post("/resources").with(usuario(1, "COORDINADOR"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isForbidden());
        mvc.perform(get("/resources/" + id).with(usuario(8, "ESTUDIANTE"))).andExpect(status().isForbidden());
        mvc.perform(get("/resources").with(usuario(8, "ESTUDIANTE"))).andExpect(jsonPath("$.data", hasSize(0)));
        mvc.perform(get("/resources/999").with(usuario(1, "COORDINADOR"))).andExpect(status().isNotFound());

        // El director registra URKUND; el estudiante no
        mvc.perform(put("/resources/" + id).with(usuario(7, "ESTUDIANTE"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"porcentajeUrkund\":5}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/resources/" + id).with(usuario(3, "DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"porcentajeUrkund\":12.5}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.porcentajeUrkund", is(12.5)));

        // Cambio de estado: solo el coordinador, solo los cambios permitidos, y deja el evento en el outbox
        String aRevision = "{\"estado\":\"EN_REVISION\"}";
        mvc.perform(patch("/resources/" + id + "/estado").with(usuario(7, "ESTUDIANTE"))
                .contentType(MediaType.APPLICATION_JSON).content(aRevision)).andExpect(status().isForbidden());
        mvc.perform(patch("/resources/" + id + "/estado").with(usuario(1, "COORDINADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/resources/" + id + "/estado").with(usuario(1, "COORDINADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(aRevision))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.estado", is("EN_REVISION")));

        List<EventoPendiente> eventos = outbox.findTop50ByEnviadoEnIsNullOrderByCreadoEnAsc();
        assertThat(eventos).hasSize(2); // uno al crear y otro al cambiar el estado
        assertThat(json.readTree(eventos.get(0).getCarga()).get("estadoAnterior").isNull()).isTrue();
        assertThat(json.readTree(eventos.get(0).getCarga()).get("estadoNuevo").asText()).isEqualTo("REGISTRADA");
        assertThat(json.readTree(eventos.get(1).getCarga()).get("estadoAnterior").asText()).isEqualTo("REGISTRADA");
        assertThat(json.readTree(eventos.get(1).getCarga()).get("estadoNuevo").asText()).isEqualTo("EN_REVISION");
        assertThat(eventos.get(0).getClaveEnrutamiento()).isEqualTo("solicitud.estado-cambiado");

        // Ya no está REGISTRADA: ni se cambian los datos ni se elimina
        mvc.perform(put("/resources/" + id).with(usuario(7, "ESTUDIANTE"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Otro\"}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/resources/" + id).with(usuario(7, "ESTUDIANTE"))).andExpect(status().isConflict());
    }
}
