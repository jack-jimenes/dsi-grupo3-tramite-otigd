package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RNF06 (T1): la derivación y la entrega de la notificación al destinatario se completan en ≤ 3 s, medidas de punta a
 * punta (desde el POST hasta que el polling informa ENTREGADA), sin carga y con 50 usuarios simultáneos (RNF08).
 * La medición es en proceso (MockMvc + H2), no una prueba de carga de red.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RendimientoDerivacionTest {

    private static final long LIMITE_MS = 3000;
    private static final int USUARIOS = 50;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IExpedienteRepository repositorio;

    private String token(String usuario) throws Exception {
        String json = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"clave\":\"" + UsuariosDemo.clave(usuario) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    private void sembrar(String id) {
        repositorio.guardar(new Expediente(id, "Expediente ficticio para medición de tiempos " + id, LocalDate.now(),
                new UnidadSolicitante("Dirección General", "DG", "dg@jnj-simulado.gob.pe"),
                new TipoSolicitud("CAMBIO_SOFTWARE", "Cambio de Software", 2), Prioridad.NORMAL, new EstadoRegistrado(),
                null, null, null, null, null,
                List.of(DocumentoAdjunto.desdeContenido("anexo.pdf", 0.5, ("contenido " + id).getBytes())),
                List.of(new Actuacion(LocalDateTime.now(), "Registrado para medición", "Registrado", "Sistema")),
                List.of()));
    }

    /**
     * Deriva un expediente y espera la entrega de su notificación. Devuelve el tiempo total en milisegundos.
     */
    private long derivarYEsperarEntrega(String token, String idExpediente) throws Exception {
        long inicio = System.nanoTime();
        MvcResult r = mockMvc.perform(post("/api/expedientes/" + idExpediente + "/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDestino": "USUARIO", "codigoDestino": "esp.sistemas", "tramite": "Atención técnica",
                                 "prioridad": "NORMAL", "indicaciones": "Medición RNF06", "plazoDias": 2,
                                 "conformidadSimulada": true}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String numero = objectMapper.readTree(r.getResponse().getContentAsString()).get("numeroProveido").asText();
        await().atMost(Duration.ofMillis(LIMITE_MS)).pollInterval(Duration.ofMillis(20)).until(() -> {
            String json = mockMvc.perform(get("/api/derivaciones/" + numero + "/notificacion")
                            .header("X-Session-Token", token))
                    .andReturn().getResponse().getContentAsString();
            return "ENTREGADA".equals(objectMapper.readTree(json).get("estadoEntrega").asText());
        });
        return Duration.ofNanos(System.nanoTime() - inicio).toMillis();
    }

    private static String resumen(List<Long> tiempos) {
        List<Long> orden = new ArrayList<>(tiempos);
        Collections.sort(orden);
        long promedio = Math.round(orden.stream().mapToLong(Long::longValue).average().orElse(0));
        long p95 = orden.get(Math.max(0, (int) Math.ceil(orden.size() * 0.95) - 1));
        return "n=" + orden.size() + ", min=" + orden.get(0) + " ms, promedio=" + promedio + " ms, p95=" + p95
                + " ms, max=" + orden.get(orden.size() - 1) + " ms";
    }

    @Test
    @DisplayName("REN01: sin carga, cada derivación con su notificación entregada termina en ≤ 3 s (5 mediciones)")
    void derivacionSecuencialDentroDelLimite() throws Exception {
        String token = token("mesa.partes");
        List<Long> tiempos = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            String id = String.format("EXP-REN-S%02d", i);
            sembrar(id);
            tiempos.add(derivarYEsperarEntrega(token, id));
        }
        System.out.println("[RNF06] secuencial: " + resumen(tiempos));
        assertThat(tiempos).allMatch(t -> t <= LIMITE_MS);
    }

    @Test
    @DisplayName("REN02: con 50 usuarios simultáneos, cada derivación con su notificación entregada termina en ≤ 3 s")
    void derivacionConcurrenteDentroDelLimite() throws Exception {
        List<String> tokens = new ArrayList<>();
        for (int i = 1; i <= USUARIOS; i++) {
            sembrar(String.format("EXP-REN-C%03d", i));
            tokens.add(token(i % 2 == 0 ? "mesa.partes" : "jefatura.otigd"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(USUARIOS);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Long>> futuros = new ArrayList<>();
        for (int i = 1; i <= USUARIOS; i++) {
            String id = String.format("EXP-REN-C%03d", i);
            String token = tokens.get(i - 1);
            futuros.add(pool.submit(() -> {
                largada.await();
                return derivarYEsperarEntrega(token, id);
            }));
        }
        long inicioLote = System.nanoTime();
        largada.countDown();
        List<Long> tiempos = new ArrayList<>();
        for (Future<Long> f : futuros) {
            tiempos.add(f.get(30, TimeUnit.SECONDS));
        }
        long lote = Duration.ofNanos(System.nanoTime() - inicioLote).toMillis();
        pool.shutdownNow();

        System.out.println("[RNF06] " + USUARIOS + " concurrentes: " + resumen(tiempos) + ", lote completo=" + lote + " ms");
        assertThat(tiempos).hasSize(USUARIOS).allMatch(t -> t <= LIMITE_MS);
    }
}
