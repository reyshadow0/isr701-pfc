package ec.edu.uteq.presus.avisos;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.uteq.presus.avisos.eventos.ConsumidorEstadoCambiado;
import ec.edu.uteq.presus.avisos.eventos.EstadoCambiado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Reglas de notification-service sin RabbitMQ: el evento se entrega a mano al consumidor. */
@SpringBootTest
@AutoConfigureMockMvc
class AvisosTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    ConsumidorEstadoCambiado consumidor;

    private static JwtRequestPostProcessor usuario(long id, String rol) {
        return jwt().jwt(j -> j.subject(String.valueOf(id)).claim("rol", rol))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Test
    void elEventoRepetidoCreaUnSoloAviso() throws Exception {
        EstadoCambiado evento = json.readValue("""
                {"eventoId":"5f0c2f5e-7a38-4c55-9d0e-2b1c6a1f7e43","tipo":"EstadoCambiado","version":1,
                 "ocurridoEn":"2026-12-03T15:20:31Z","solicitudId":7,"estudianteId":12,
                 "estadoAnterior":"EN_REVISION","estadoNuevo":"OBSERVADA","observacion":"Falta el capítulo 3"}
                """, EstadoCambiado.class);
        consumidor.recibir(evento);
        consumidor.recibir(evento);

        String lista = mvc.perform(get("/notifications").with(usuario(12, "ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].origen", is("EVENTO")))
                .andExpect(jsonPath("$.data[0].mensaje", is("Tu solicitud 7 tiene una observación: Falta el capítulo 3")))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(lista).at("/data/0/id").asLong();

        // Solo el destinatario lo marca como leído
        mvc.perform(put("/notifications/" + id + "/leido").with(usuario(13, "ESTUDIANTE")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/notifications/" + id + "/leido").with(usuario(12, "ESTUDIANTE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.leido", is(true)));
        mvc.perform(get("/notifications?leido=false").with(usuario(12, "ESTUDIANTE")))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void soloElCoordinadorCreaAvisosAMano() throws Exception {
        String cuerpo = "{\"destinatarioId\":20,\"mensaje\":\"La predefensa pasa a la sala 3\"}";
        mvc.perform(post("/notifications").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/notifications").with(usuario(20, "ESTUDIANTE"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isForbidden());
        mvc.perform(post("/notifications").with(usuario(1, "COORDINADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.origen", is("MANUAL")));
        mvc.perform(get("/notifications").with(usuario(20, "ESTUDIANTE"))).andExpect(jsonPath("$.data", hasSize(1)));
    }
}
