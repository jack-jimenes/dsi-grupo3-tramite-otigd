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
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Casos de prueba de Caja Negra (CN01-CN14): partición de equivalencia y valores límite sobre CU03.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CajaNegraDerivacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private INotificador notificador;

    @Autowired
    private IBitacora bitacora;

    @AfterEach
    void limpiar() {
        notificador.setSimularFallo(false);
    }

    private String login(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"clave\":\"" + UsuariosDemo.clave(username) + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    /**
     * Espera a que el despachador asíncrono registre al menos {@code minimo} notificaciones (máx. 3 s, RNF06).
     */
    private void esperarNotificaciones(int minimo) {
        await().atMost(Duration.ofSeconds(3)).pollInterval(Duration.ofMillis(50))
                .until(() -> notificador.listarTodas().size() >= minimo);
    }

    @Test
    @DisplayName("CN01: Derivación válida a Usuario con prioridad NORMAL en límite superior (2 días)")
    void cn01_derivacionValidaUsuarioNormalLimiteSuperior() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención técnica de software",
                  "prioridad": "NORMAL",
                  "indicaciones": "Evaluar requerimiento en módulo de consultas",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoActual").value("En trámite"))
                .andExpect(jsonPath("$.trazabilidad.estrategiaAplicada").value("ReglaPorPrioridad"))
                .andExpect(jsonPath("$.plazoAsignadoDias").value(2));

        esperarNotificaciones(1);
        assertThat(notificador.listarBandeja("esp.sistemas")).hasSize(1);
        assertThat(notificador.listarBandeja("esp.sistemas").get(0).getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(bitacora.listarPorExpediente("EXP-2026-0001"))
                .anyMatch(r -> "DERIVACION_EXITOSA".equals(r.getAccion()) && r.getDetalle().contains("Valeria Torres"));
    }

    @Test
    @DisplayName("CN02: Derivación válida a Equipo (flujo alterno 3a) con URGENTE (1 día)")
    void cn02_derivacionValidaEquipoUrgente() throws Exception {
        String token = login("jefatura.otigd");
        String body = """
                {
                  "tipoDestino": "EQUIPO",
                  "codigoDestino": "INFRA_SEG",
                  "tramite": "Revisión de seguridad",
                  "prioridad": "URGENTE",
                  "indicaciones": "Validar reglas TLS 1.3 en servidor",
                  "plazoDias": 1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0003/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoActual").value("En trámite"))
                .andExpect(jsonPath("$.trazabilidad.estrategiaAplicada").value("ReglaPorTipo"))
                .andExpect(jsonPath("$.plazoAsignadoDias").value(1));

        esperarNotificaciones(1);
        assertThat(notificador.listarBandeja("INFRA_SEG")).hasSize(1);
    }

    @Test
    @DisplayName("CN03: Valor límite inferior MUY_URGENTE (0 días - en el día)")
    void cn03_derivacionMuyUrgenteCeroDias() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Incidencia crítica",
                  "prioridad": "MUY_URGENTE",
                  "indicaciones": "Atención inmediata en el día",
                  "plazoDias": 0,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plazoAsignadoDias").value(0));
    }

    @Test
    @DisplayName("CN04: Flujo alterno 4a - plazo menor al propuesto (NORMAL con 1 día)")
    void cn04_plazoMenorAlPropuesto() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención prioritaria interna",
                  "prioridad": "NORMAL",
                  "indicaciones": "Se acorta el plazo a 1 día hábil",
                  "plazoDias": 1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plazoAsignadoDias").value(1));
    }

    @Test
    @DisplayName("CN05: Valor límite superior inválido - NORMAL con 3 días (> 2 máx.; lo rechaza la validación del proveído, RNF09)")
    void cn05_plazoSuperaMaximoNormal() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención",
                  "prioridad": "NORMAL",
                  "indicaciones": "Prueba de límite superior inválido",
                  "plazoDias": 3,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"));
    }

    @Test
    @DisplayName("CN06: Valor límite negativo - plazo -1 días (lo rechaza la validación del proveído, RNF09)")
    void cn06_plazoNegativo() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención",
                  "prioridad": "NORMAL",
                  "indicaciones": "Prueba límite negativo",
                  "plazoDias": -1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"));
    }

    @Test
    @DisplayName("CN07: Valor límite MUY_URGENTE con 1 día (> 0 máx.)")
    void cn07_muyUrgenteSuperaCeroDias() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención urgente",
                  "prioridad": "MUY_URGENTE",
                  "indicaciones": "Debe fallar por superar 0 días",
                  "plazoDias": 1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REGLA_DERIVACION"));
    }

    @Test
    @DisplayName("CN08: Excepción 5a - destino coincide con responsable actual")
    void cn08_mismoResponsableActual() throws Exception {
        String token = login("jefatura.otigd");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Reasignación inválida",
                  "prioridad": "URGENTE",
                  "indicaciones": "Intento de derivar al mismo responsable actual",
                  "plazoDias": 1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0002/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REGLA_DERIVACION"));
    }

    @Test
    @DisplayName("CN09: Excepción 1b (State) - expediente en estado Observado no se deriva")
    void cn09_expedienteObservadoNoDeriva() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.soporte",
                  "tramite": "Derivación sobre observado",
                  "prioridad": "NORMAL",
                  "indicaciones": "Debe bloquearse por patrón State",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0004/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ESTADO_INVALIDO"));
    }

    @Test
    @DisplayName("CN10: Excepción 1b (State) - expediente en estado Resuelto no se deriva")
    void cn10_expedienteResueltoNoDeriva() throws Exception {
        String token = login("jefatura.otigd");
        String body = """
                {
                  "tipoDestino": "EQUIPO",
                  "codigoDestino": "INFRA_SEG",
                  "tramite": "Derivación sobre resuelto",
                  "prioridad": "URGENTE",
                  "indicaciones": "Debe bloquearse por patrón State",
                  "plazoDias": 1,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0005/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ESTADO_INVALIDO"));
    }

    @Test
    @DisplayName("CN11: Excepción 2a (RBAC) - rol UNIDAD_SOLICITANTE sin permiso de derivación")
    void cn11_rolSinPermisoDerivar() throws Exception {
        String token = login("unidad.solicitante");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Intento no autorizado",
                  "prioridad": "NORMAL",
                  "indicaciones": "Debe retornar 403 y auditar intento",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        assertThat(bitacora.listarPorExpediente("EXP-2026-0001"))
                .anyMatch(r -> "ACCESO_DENEGADO".equals(r.getAccion()));
    }

    @Test
    @DisplayName("CN12: Excepción 1a - identificador de expediente inexistente")
    void cn12_expedienteInexistente() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención",
                  "prioridad": "NORMAL",
                  "indicaciones": "Expediente no existe",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-9999-0000/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("EXPEDIENTE_NO_ENCONTRADO"));
    }

    @Test
    @DisplayName("CN13: Excepción 4c (RNF09) - campos obligatorios vacíos")
    void cn13_camposObligatoriosVacios() throws Exception {
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Atención",
                  "prioridad": "NORMAL",
                  "indicaciones": "",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"));
    }

    @Test
    @DisplayName("CN14: Excepción 7a (Observer/cola) - fallo de notificador conserva derivación y registra 3 reintentos")
    void cn14_falloNotificadorMantieneDerivacionYEncola() throws Exception {
        notificador.setSimularFallo(true);
        String token = login("mesa.partes");
        String body = """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "esp.sistemas",
                  "tramite": "Evaluación técnica",
                  "prioridad": "NORMAL",
                  "indicaciones": "Demostración de resiliencia en notificación asíncrona",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """;

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoActual").value("En trámite"));

        esperarNotificaciones(1);
        assertThat(notificador.obtenerColaReintentos()).isNotEmpty();
        assertThat(notificador.listarBandeja("esp.sistemas").get(0).getEstadoEntrega()).isEqualTo("FALLIDA_EN_COLA");
        assertThat(notificador.listarBandeja("esp.sistemas").get(0).getIntentos()).isEqualTo(3);
    }
}
