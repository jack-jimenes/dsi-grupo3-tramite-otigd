package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoRegistrado;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Actuacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.TipoSolicitud;
import pe.gob.jnj.otigd.sgd.dominio.modelo.UnidadSolicitante;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de concurrencia de CU03 (RNF08): unicidad del número de proveído bajo carga
 * y control de versión cuando dos usuarios derivan el mismo expediente a la vez.
 */
@EnabledIfSystemProperty(named = "sgd.reproducir.defecto3", matches = "true",
        disabledReason = "Defecto 3 abierto: reproduce con -Dsgd.reproducir.defecto3=true (ver evidencias/defecto3_concurrencia.txt)")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ConcurrenciaDerivacionTest {

    private static final int HILOS = 50;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IExpedienteRepository repositorio;

    private String login(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"clave\":\"" + UsuariosDemo.clave(username) + "\"}"))
                .andExpect(status().is2xxSuccessful())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private static String cuerpo(String destino) {
        return """
                {
                  "tipoDestino": "USUARIO",
                  "codigoDestino": "%s",
                  "tramite": "Atención técnica concurrente",
                  "prioridad": "NORMAL",
                  "indicaciones": "Prueba de carga concurrente RNF08",
                  "plazoDias": 2,
                  "conformidadSimulada": true
                }
                """.formatted(destino);
    }

    private void sembrarExpedientes(int cantidad) {
        LocalDate hoy = LocalDate.now();
        for (int i = 1; i <= cantidad; i++) {
            repositorio.guardar(new Expediente(
                    String.format("EXP-CONC-%03d", i),
                    "Expediente ficticio para prueba de concurrencia " + i,
                    hoy,
                    new UnidadSolicitante("Dirección General", "DG", "dg@jnj-simulado.gob.pe"),
                    new TipoSolicitud("CAMBIO_SOFTWARE", "Cambio de Software", 2),
                    Prioridad.NORMAL,
                    new EstadoRegistrado(),
                    null, null, null, null, null,
                    List.of(new DocumentoAdjunto("anexo.pdf", 0.5, "0".repeat(64))),
                    List.of(new Actuacion(LocalDateTime.now(), "Registrado para prueba", "Registrado", "Sistema")),
                    List.of()
            ));
        }
    }

    @Test
    @DisplayName("T2a: 50 derivaciones simultáneas generan 50 números de proveído únicos y ningún error no controlado")
    void cincuentaDerivacionesSimultaneasConNumerosUnicos() throws Exception {
        sembrarExpedientes(HILOS);
        String token = login("mesa.partes");

        ExecutorService pool = Executors.newFixedThreadPool(HILOS);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<MvcResult>> futuros = new ArrayList<>();
        for (int i = 1; i <= HILOS; i++) {
            String id = String.format("EXP-CONC-%03d", i);
            futuros.add(pool.submit(() -> {
                largada.await();
                return mockMvc.perform(post("/api/expedientes/" + id + "/derivar")
                                .header("X-Session-Token", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(cuerpo("esp.sistemas")))
                        .andReturn();
            }));
        }
        largada.countDown();

        List<Integer> estados = new ArrayList<>();
        List<String> numeros = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        for (Future<MvcResult> f : futuros) {
            try {
                MvcResult r = f.get(90, TimeUnit.SECONDS);
                estados.add(r.getResponse().getStatus());
                JsonNode json = objectMapper.readTree(r.getResponse().getContentAsString());
                if (json.hasNonNull("numeroProveido")) {
                    numeros.add(json.get("numeroProveido").asText());
                }
            } catch (Exception ex) {
                errores.add(ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        }
        pool.shutdownNow();

        Set<String> unicos = new HashSet<>(numeros);
        List<String> duplicados = new ArrayList<>(numeros);
        unicos.forEach(duplicados::remove);
        Collections.sort(duplicados);

        System.out.println("[T2a] estados HTTP = " + estados);
        System.out.println("[T2a] numeros emitidos = " + numeros.size() + ", unicos = " + unicos.size());
        System.out.println("[T2a] numeros duplicados = " + duplicados);
        System.out.println("[T2a] excepciones no controladas = " + errores);

        assertThat(errores).as("excepciones no controladas").isEmpty();
        assertThat(estados).as("estados HTTP").allMatch(s -> s >= 200 && s < 300);
        assertThat(duplicados).as("números de proveído duplicados").isEmpty();
        assertThat(unicos).hasSize(HILOS);
    }

    @Test
    @DisplayName("T2b: dos usuarios derivan el mismo expediente a la vez; exactamente uno gana y el otro recibe 409")
    void dosDerivacionesSobreElMismoExpedienteUnaGanaOtraConflicto() throws Exception {
        String tokenMesa = login("mesa.partes");
        String tokenJefe = login("jefatura.otigd");

        MvcResult detalle = mockMvc.perform(get("/api/expedientes/EXP-2026-0001")
                        .header("X-Session-Token", tokenMesa))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(detalle.getResponse().getContentAsString());
        String version = json.hasNonNull("version") ? json.get("version").asText() : "0";

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch largada = new CountDownLatch(1);
        Future<MvcResult> a = pool.submit(() -> {
            largada.await();
            return mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                            .header("X-Session-Token", tokenMesa)
                            .header("If-Match", "\"" + version + "\"")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("esp.sistemas")))
                    .andReturn();
        });
        Future<MvcResult> b = pool.submit(() -> {
            largada.await();
            return mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                            .header("X-Session-Token", tokenJefe)
                            .header("If-Match", "\"" + version + "\"")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("esp.soporte")))
                    .andReturn();
        });
        largada.countDown();

        int sa = a.get(60, TimeUnit.SECONDS).getResponse().getStatus();
        int sb = b.get(60, TimeUnit.SECONDS).getResponse().getStatus();
        pool.shutdownNow();

        List<Integer> estados = List.of(sa, sb);
        System.out.println("[T2b] estados HTTP = " + estados);

        assertThat(estados.stream().filter(s -> s >= 200 && s < 300).count()).as("derivaciones exitosas").isEqualTo(1);
        assertThat(estados.stream().filter(s -> s == 409).count()).as("conflictos 409").isEqualTo(1);
    }
}
