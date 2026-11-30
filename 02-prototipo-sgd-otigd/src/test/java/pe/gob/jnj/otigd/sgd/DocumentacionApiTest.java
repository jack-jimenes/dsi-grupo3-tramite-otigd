package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * La documentación OpenAPI y la consola H2 solo existen en el perfil dev (B2b, B17).
 */
class DocumentacionApiTest {

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class PerfilPorDefecto {
        @Autowired
        private MockMvc mockMvc;

        @Test
        @DisplayName("DOC01: sin el perfil dev no se publica /v3/api-docs ni Swagger UI")
        void sinDocumentacion() throws Exception {
            mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
            mockMvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
        }
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @ActiveProfiles({"demo", "dev"})
    class PerfilDev {
        @Autowired
        private MockMvc mockMvc;

        @Test
        @DisplayName("DOC02: con el perfil dev /v3/api-docs describe el contrato v2 y la cabecera de sesión")
        void conDocumentacion() throws Exception {
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("/api/expedientes/{id}/derivar")))
                    .andExpect(content().string(containsString("/api/notificaciones/mias")))
                    .andExpect(content().string(containsString("X-Session-Token")));
        }
    }
}
