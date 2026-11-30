package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bandeja de expedientes del contrato v2 (B9): resúmenes paginados, filtros, indicador de vencimiento,
 * derivable según estado (State) y rol, y lectura sin N+1.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ExpedientesConsultaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManagerFactory emf;

    private String tokenMesa;

    @BeforeEach
    void login() throws Exception {
        tokenMesa = token("mesa.partes");
    }

    private String token(String usuario) throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"clave\":\"" + UsuariosDemo.clave(usuario) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    private ResultActions listar(String token, String... params) throws Exception {
        var req = get("/api/expedientes").header("X-Session-Token", token);
        for (int i = 0; i < params.length; i += 2) {
            req = req.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(req);
    }

    @Test
    @DisplayName("EXP01: la lista devuelve resúmenes paginados con indicador de vencimiento y derivable según el estado")
    void listaConResumenes() throws Exception {
        listar(tokenMesa)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamano").value(20))
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.contenido[*].id", contains(
                        "EXP-2026-0001", "EXP-2026-0002", "EXP-2026-0003", "EXP-2026-0004", "EXP-2026-0005")))
                .andExpect(jsonPath("$.contenido[0].estado").value("Registrado"))
                .andExpect(jsonPath("$.contenido[0].tipo").value("Cambio de Software"))
                .andExpect(jsonPath("$.contenido[0].indicadorVencimiento").value("SIN_PLAZO"))
                .andExpect(jsonPath("$.contenido[0].derivable").value(true))
                .andExpect(jsonPath("$.contenido[1].indicadorVencimiento").value("EN_PLAZO"))
                .andExpect(jsonPath("$.contenido[1].responsableActual").value(containsString("esp.sistemas")))
                .andExpect(jsonPath("$.contenido[3].derivable").value(false))
                .andExpect(jsonPath("$.contenido[3].motivoNoDerivable").value(containsString("observado")))
                .andExpect(jsonPath("$.contenido[4].derivable").value(false))
                .andExpect(jsonPath("$.contenido[4].indicadorVencimiento").value("SIN_PLAZO"));
    }

    @Test
    @DisplayName("EXP02: filtros por estado, prioridad, vencimiento y texto (con % y _ tratados como literales)")
    void filtros() throws Exception {
        listar(tokenMesa, "estado", "REGISTRADO").andExpect(jsonPath("$.contenido[*].id",
                contains("EXP-2026-0001", "EXP-2026-0003")));
        listar(tokenMesa, "prioridad", "URGENTE").andExpect(jsonPath("$.contenido[*].id",
                contains("EXP-2026-0002", "EXP-2026-0005")));
        listar(tokenMesa, "vencimiento", "EN_PLAZO").andExpect(jsonPath("$.contenido[*].id", contains("EXP-2026-0002")));
        listar(tokenMesa, "vencimiento", "VENCIDO").andExpect(jsonPath("$.total").value(0));
        listar(tokenMesa, "vencimiento", "SIN_PLAZO").andExpect(jsonPath("$.total").value(4));
        listar(tokenMesa, "q", "tls").andExpect(jsonPath("$.contenido[*].id", contains("EXP-2026-0003")));
        listar(tokenMesa, "q", "exp-2026-000").andExpect(jsonPath("$.total").value(5));
        listar(tokenMesa, "q", "%").andExpect(jsonPath("$.total").value(0));
        listar(tokenMesa, "estado", "EN_TRAMITE", "prioridad", "NORMAL").andExpect(jsonPath("$.total").value(0));
    }

    @Test
    @DisplayName("EXP03: paginación con page y size")
    void paginacion() throws Exception {
        listar(tokenMesa, "page", "1", "size", "2")
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.tamano").value(2))
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.contenido[*].id", contains("EXP-2026-0003", "EXP-2026-0004")));
        listar(tokenMesa, "page", "9", "size", "2").andExpect(jsonPath("$.contenido", hasSize(0)));
    }

    @Test
    @DisplayName("EXP04: para un rol sin permiso de derivación ningún expediente es derivable")
    void rolSinPermisoNoDeriva() throws Exception {
        listar(token("unidad.solicitante"))
                .andExpect(jsonPath("$.contenido[*].derivable", everyItem(is(false))))
                .andExpect(jsonPath("$.contenido[0].motivoNoDerivable").value(containsString("rol")));
    }

    @Test
    @DisplayName("EXP05: filtros inválidos responden 400 VALIDACION_CAMPOS con el campo afectado")
    void filtrosInvalidos() throws Exception {
        listar(tokenMesa, "estado", "ARCHIVADO")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"))
                .andExpect(jsonPath("$.errores[0].campo").value("estado"));
        listar(tokenMesa, "prioridad", "CRITICA")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("prioridad"))
                .andExpect(jsonPath("$.errores[0].mensaje").value(containsString("MUY_URGENTE")));
        listar(tokenMesa, "size", "0").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("EXP06: el detalle es un DTO con derivable, indicador, adjuntos, actuaciones y derivaciones")
    void detalle() throws Exception {
        mockMvc.perform(get("/api/expedientes/EXP-2026-0004").header("X-Session-Token", tokenMesa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("EXP-2026-0004"))
                .andExpect(jsonPath("$.estado").value("Observado"))
                .andExpect(jsonPath("$.derivable").value(false))
                .andExpect(jsonPath("$.indicadorVencimiento").value("SIN_PLAZO"))
                .andExpect(jsonPath("$.motivoObservacion").value(containsString("memorando")))
                .andExpect(jsonPath("$.adjuntos[0].integridadVerificada").value(true))
                .andExpect(jsonPath("$.actuaciones", hasSize(2)));
        mockMvc.perform(get("/api/expedientes/EXP-2026-0002").header("X-Session-Token", tokenMesa))
                .andExpect(jsonPath("$.derivaciones[0].numeroProveido").value(containsString("PROV-")))
                .andExpect(jsonPath("$.derivaciones[0].codigoDestino").value("esp.sistemas"));
        mockMvc.perform(get("/api/expedientes/EXP-0000").header("X-Session-Token", tokenMesa))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("EXP07: la lista se resuelve con 2 sentencias SQL (datos + conteo), sin N+1 por expediente")
    void listaSinNMasUno() throws Exception {
        Statistics estadisticas = emf.unwrap(SessionFactory.class).getStatistics();
        estadisticas.setStatisticsEnabled(true);
        estadisticas.clear();

        listar(tokenMesa).andExpect(status().isOk());

        assertThat(estadisticas.getPrepareStatementCount()).isEqualTo(2);
        estadisticas.setStatisticsEnabled(false);
    }
}
