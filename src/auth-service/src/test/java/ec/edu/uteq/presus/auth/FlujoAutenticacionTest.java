package ec.edu.uteq.presus.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Flujo 1 de la guía: registro → login → JWT, más validación y renovación con rotación. */
@SpringBootTest
@AutoConfigureMockMvc
class FlujoAutenticacionTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void registroLoginValidacionYRenovacion() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana Torres\",\"correo\":\"Ana@Prueba.local\",\"contrasena\":\"segura-123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("success")))
                .andExpect(jsonPath("$.data.rol", is("ESTUDIANTE")))
                .andExpect(jsonPath("$.data.correo", is("ana@prueba.local")));

        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@prueba.local\",\"contrasena\":\"segura-123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is("error")));

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"ana@prueba.local\",\"contrasena\":\"otra-cosa\"}"))
                .andExpect(status().isUnauthorized());

        JsonNode tokens = data(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"ana@prueba.local\",\"contrasena\":\"segura-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tipo", is("Bearer")))
                .andExpect(jsonPath("$.data.expiraEn", is(3600)))
                .andReturn().getResponse().getContentAsString());

        mvc.perform(get("/auth/validate").header("Authorization", "Bearer " + tokens.get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rol", is("ESTUDIANTE")))
                .andExpect(header().string("X-Usuario-Rol", "ESTUDIANTE"));

        mvc.perform(get("/auth/validate")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is("error")));
        mvc.perform(get("/auth/validate").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());

        String renovacion = tokens.get("tokenRenovacion").asText();
        String cuerpo = "{\"tokenRenovacion\":\"" + renovacion + "\"}";
        JsonNode nuevos = data(mvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());

        // Reusar el token ya cambiado anula todas las sesiones, también el token nuevo
        mvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tokenRenovacion\":\"" + nuevos.get("tokenRenovacion").asText() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void coordinadorCreadoAlArrancarYJwksPublico() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"coordinador@prueba.local\",\"contrasena\":\"clave-de-prueba-123\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty", is("RSA")))
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    private JsonNode data(String respuesta) throws Exception {
        return json.readTree(respuesta).get("data");
    }
}
