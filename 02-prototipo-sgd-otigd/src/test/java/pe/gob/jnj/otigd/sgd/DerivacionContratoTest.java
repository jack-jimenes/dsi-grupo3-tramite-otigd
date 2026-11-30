package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.time.Duration;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato v2 de CU03/CU04 (B16, B17): 201 + Location con trazabilidad de patrones, consulta del proveído,
 * polling del estado de la notificación y validación estricta del proveído.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DerivacionContratoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private INotificador notificador;

    @AfterEach
    void restaurar() {
        notificador.setSimularFallo(false);
    }

    private String token(String usuario) throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"clave\":\"" + UsuariosDemo.clave(usuario) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    private static String proveido(String tipoDestino, String tramite, String indicaciones) {
        return """
                {"tipoDestino": "%s", "codigoDestino": "esp.sistemas", "tramite": "%s", "prioridad": "NORMAL",
                 "indicaciones": "%s", "plazoDias": 2, "conformidadSimulada": true}
                """.formatted(tipoDestino, tramite, indicaciones);
    }

    private MvcResult derivar(String token, String cuerpo) throws Exception {
        return mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andReturn();
    }

    /**
     * Consulta el estado de la notificación hasta que deja de estar EN_PROCESO (máx. 3 s, RNF06).
     */
    private JsonNode esperarEstadoFinal(String token, String numero) {
        return await().atMost(Duration.ofSeconds(3)).pollInterval(Duration.ofMillis(50)).until(() -> {
            String json = mockMvc.perform(get("/api/derivaciones/" + numero + "/notificacion").header("X-Session-Token", token))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            return objectMapper.readTree(json);
        }, estado -> !"EN_PROCESO".equals(estado.get("estadoEntrega").asText()));
    }

    @Test
    @DisplayName("DER01: POST /derivar responde 201 con Location, ETag y la trazabilidad de Strategy, State y Observer")
    void derivarResponde201ConTrazabilidad() throws Exception {
        String token = token("mesa.partes");
        int anio = LocalDate.now(java.time.ZoneId.of("America/Lima")).getYear();
        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proveido("USUARIO", "Atención técnica", "Revisar requerimiento")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("/api/derivaciones/PROV-" + anio + "-\\d{4}")))
                .andExpect(header().string("ETag", "\"1\""))
                .andExpect(jsonPath("$.numeroProveido").value(matchesPattern("PROV-" + anio + "-\\d{4}")))
                .andExpect(jsonPath("$.idExpediente").value("EXP-2026-0001"))
                .andExpect(jsonPath("$.estadoActual").value("En trámite"))
                .andExpect(jsonPath("$.plazoAsignadoDias").value(2))
                .andExpect(jsonPath("$.fechaVencimiento").exists())
                .andExpect(jsonPath("$.notificacion.estadoEntrega").exists())
                .andExpect(jsonPath("$.trazabilidad.estrategiaAplicada").value("ReglaPorPrioridad"))
                .andExpect(jsonPath("$.trazabilidad.estadoAnterior").value("Registrado"))
                .andExpect(jsonPath("$.trazabilidad.estadoNuevo").value("En trámite"))
                .andExpect(jsonPath("$.trazabilidad.observadoresEjecutados",
                        containsInAnyOrder("BitacoraAuditoriaObserver", "NotificadorBandejaObserver")))
                .andExpect(jsonPath("$.trazabilidad.observadoresFallidos", hasSize(0)))
                .andExpect(jsonPath("$.trazabilidad.duracionMs").value(greaterThanOrEqualTo(0)));
    }

    @Test
    @DisplayName("DER02: el recurso del Location devuelve el proveído y el polling llega a ENTREGADA")
    void consultaDelProveidoYPolling() throws Exception {
        String token = token("mesa.partes");
        MvcResult r = derivar(token, proveido("USUARIO", "Atención técnica", "Revisar requerimiento"));
        String location = r.getResponse().getHeader("Location");
        String numero = objectMapper.readTree(r.getResponse().getContentAsString()).get("numeroProveido").asText();

        mockMvc.perform(get(location).header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroProveido").value(numero))
                .andExpect(jsonPath("$.codigoDestino").value("esp.sistemas"))
                .andExpect(jsonPath("$.plazoAsignadoDias").value(2));

        JsonNode estado = esperarEstadoFinal(token, numero);
        assertThat(estado.get("estadoEntrega").asText()).isEqualTo("ENTREGADA");
        assertThat(estado.get("intentos").asInt()).isEqualTo(1);
        assertThat(notificador.buscarPorNumeroProveido(numero)).get()
                .satisfies(n -> assertThat(n.getCodigoDestino()).isEqualTo("esp.sistemas"));
    }

    @Test
    @DisplayName("DER03: con el canal caído el polling termina en FALLIDA_EN_COLA tras 3 intentos (flujo 7a)")
    void pollingConCanalCaido() throws Exception {
        notificador.setSimularFallo(true);
        String token = token("mesa.partes");
        MvcResult r = derivar(token, proveido("USUARIO", "Atención técnica", "Revisar requerimiento"));
        assertThat(r.getResponse().getStatus()).isEqualTo(201);
        String numero = objectMapper.readTree(r.getResponse().getContentAsString()).get("numeroProveido").asText();

        JsonNode estado = esperarEstadoFinal(token, numero);
        assertThat(estado.get("estadoEntrega").asText()).isEqualTo("FALLIDA_EN_COLA");
        assertThat(estado.get("intentos").asInt()).isEqualTo(3);
    }

    @Test
    @DisplayName("DER04: un proveído inexistente responde 404 en la consulta y en el polling")
    void proveidoInexistente() throws Exception {
        String token = token("mesa.partes");
        mockMvc.perform(get("/api/derivaciones/PROV-1999-0001").header("X-Session-Token", token))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/derivaciones/PROV-1999-0001/notificacion").header("X-Session-Token", token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    @DisplayName("DER05: tipoDestino fuera del enum responde 400 con el campo y los valores permitidos")
    void tipoDestinoInvalido() throws Exception {
        String token = token("mesa.partes");
        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proveido("DEPARTAMENTO", "Atención", "Revisar")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"))
                .andExpect(jsonPath("$.errores[0].campo").value("tipoDestino"))
                .andExpect(jsonPath("$.errores[0].mensaje").value(org.hamcrest.Matchers.containsString("EQUIPO")));
    }

    @Test
    @DisplayName("DER06: límites de longitud: trámite 150 e indicaciones 1000 se aceptan y se persisten; 151 y 1001 no")
    void limitesDeLongitud() throws Exception {
        String token = token("mesa.partes");
        MvcResult excedido = derivar(token, proveido("USUARIO", "t".repeat(151), "i".repeat(1001)));
        assertThat(excedido.getResponse().getStatus()).isEqualTo(400);
        JsonNode errores = objectMapper.readTree(excedido.getResponse().getContentAsString()).get("errores");
        assertThat(errores).hasSize(2);

        MvcResult enLimite = derivar(token, proveido("USUARIO", "t".repeat(150), "i".repeat(1000)));
        assertThat(enLimite.getResponse().getStatus()).isEqualTo(201);
        String location = enLimite.getResponse().getHeader("Location");
        mockMvc.perform(get(location).header("X-Session-Token", token))
                .andExpect(jsonPath("$.tramite").value("t".repeat(150)))
                .andExpect(jsonPath("$.indicaciones").value("i".repeat(1000)));
        String numero = objectMapper.readTree(enLimite.getResponse().getContentAsString()).get("numeroProveido").asText();
        assertThat(esperarEstadoFinal(token, numero).get("estadoEntrega").asText())
                .as("el mensaje de la notificación con un trámite de 150 caracteres cabe en la columna")
                .isEqualTo("ENTREGADA");
    }
}
