package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mi bandeja (CU04, contrato v2): cada usuario ve las notificaciones dirigidas a él o a su equipo y solo puede
 * marcar como leídas las suyas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class NotificacionesMiasTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IBitacora bitacora;

    private String token(String usuario) throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"clave\":\"" + UsuariosDemo.clave(usuario) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    private void derivar(String token, String expediente, String tipo, String destino, String prioridad, int plazo)
            throws Exception {
        mockMvc.perform(post("/api/expedientes/" + expediente + "/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDestino": "%s", "codigoDestino": "%s", "tramite": "Atención", "prioridad": "%s",
                                 "indicaciones": "Revisar", "plazoDias": %d, "conformidadSimulada": true}
                                """.formatted(tipo, destino, prioridad, plazo)))
                .andExpect(status().isCreated());
    }

    /**
     * Consulta "mis notificaciones" hasta tener al menos {@code esperadas} (máx. 3 s; con 0 responde de inmediato).
     */
    private JsonNode mias(String token, boolean soloNoLeidas, int esperadas) {
        return await().atMost(Duration.ofSeconds(3)).pollInterval(Duration.ofMillis(50)).until(() -> {
            String json = mockMvc.perform(get("/api/notificaciones/mias")
                            .param("soloNoLeidas", String.valueOf(soloNoLeidas))
                            .header("X-Session-Token", token))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            return objectMapper.readTree(json);
        }, lista -> lista.size() >= esperadas);
    }

    @Test
    @DisplayName("MIA01: el destinatario ve su notificación y el equipo ve la dirigida al equipo; nadie ve las ajenas")
    void cadaUnoVeLoSuyo() throws Exception {
        String jefe = token("jefatura.otigd");
        derivar(jefe, "EXP-2026-0001", "USUARIO", "esp.sistemas", "NORMAL", 2);
        derivar(jefe, "EXP-2026-0003", "EQUIPO", "INFRA_SEG", "URGENTE", 1);

        JsonNode sistemas = mias(token("esp.sistemas"), false, 1);
        assertThat(sistemas).hasSize(1);
        assertThat(sistemas.get(0).get("idExpediente").asText()).isEqualTo("EXP-2026-0001");
        assertThat(sistemas.get(0).get("leido").asBoolean()).isFalse();

        JsonNode seguridad = mias(token("esp.seguridad"), false, 1);
        assertThat(seguridad).hasSize(1);
        assertThat(seguridad.get(0).get("codigoDestino").asText()).isEqualTo("INFRA_SEG");

        assertThat(mias(token("esp.soporte"), false, 0)).isEmpty();
    }

    @Test
    @DisplayName("MIA02: PATCH leida responde 204 y la notificación deja de aparecer con soloNoLeidas=true")
    void marcarComoLeida() throws Exception {
        derivar(token("mesa.partes"), "EXP-2026-0001", "USUARIO", "esp.sistemas", "NORMAL", 2);
        String sistemas = token("esp.sistemas");
        JsonNode pendientes = mias(sistemas, true, 1);
        assertThat(pendientes).hasSize(1);
        long id = pendientes.get(0).get("id").asLong();

        mockMvc.perform(patch("/api/notificaciones/" + id + "/leida").header("X-Session-Token", sistemas))
                .andExpect(status().isNoContent());

        assertThat(mias(sistemas, true, 0)).isEmpty();
        JsonNode todas = mias(sistemas, false, 1);
        assertThat(todas.get(0).get("leido").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("MIA03: marcar una notificación ajena responde 403 auditado; una inexistente, 404")
    void marcarAjenaOInexistente() throws Exception {
        derivar(token("mesa.partes"), "EXP-2026-0001", "USUARIO", "esp.sistemas", "NORMAL", 2);
        long id = mias(token("esp.sistemas"), false, 1).get(0).get("id").asLong();

        String soporte = token("esp.soporte");
        mockMvc.perform(patch("/api/notificaciones/" + id + "/leida").header("X-Session-Token", soporte))
                .andExpect(status().isForbidden());
        assertThat(bitacora.listarPagina(0, 20, "ACCESO_DENEGADO", "esp.soporte").contenido())
                .anyMatch(r -> r.getDetalle().contains("MARCAR_NOTIFICACION_AJENA"));

        mockMvc.perform(patch("/api/notificaciones/999999/leida").header("X-Session-Token", soporte))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/notificaciones/mias")).andExpect(status().isUnauthorized());
    }
}
