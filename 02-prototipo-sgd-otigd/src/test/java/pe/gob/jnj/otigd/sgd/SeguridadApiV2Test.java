package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de seguridad y del contrato API v2 (Fase 1): sesión obligatoria, RBAC, bloqueo por intentos,
 * control de versión, integridad SHA-256, cabeceras de seguridad y errores ProblemDetail.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SeguridadApiV2Test {

    private static final String PROVEIDO_VALIDO = """
            {
              "tipoDestino": "USUARIO",
              "codigoDestino": "esp.sistemas",
              "tramite": "Atención técnica",
              "prioridad": "NORMAL",
              "indicaciones": "Revisar requerimiento",
              "plazoDias": 2,
              "conformidadSimulada": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IBitacora bitacora;

    @Autowired
    private INotificador notificador;

    private String login(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"clave\":\"" + UsuariosDemo.clave(username) + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @DisplayName("SEG01: sin X-Session-Token la API responde 401 ProblemDetail con correlationId")
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(get("/api/expedientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("urn:sgd-otigd:problema:sesion-invalida"))
                .andExpect(jsonPath("$.title").value("Sesión inválida"))
                .andExpect(jsonPath("$.detail").value(notNullValue()))
                .andExpect(jsonPath("$.correlationId").value(notNullValue()))
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));

        for (String ruta : new String[]{"/api/catalogos", "/api/bitacora", "/api/stubs/plataformas", "/api/auth/session"}) {
            mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .contentType(MediaType.APPLICATION_JSON).content(PROVEIDO_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEG02: token inexistente responde 401 y el correlationId recibido se devuelve")
    void tokenInventadoResponde401() throws Exception {
        mockMvc.perform(get("/api/expedientes")
                        .header("X-Session-Token", "token-que-no-existe")
                        .header("X-Correlation-Id", "prueba-seg02"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Correlation-Id", "prueba-seg02"))
                .andExpect(jsonPath("$.correlationId").value("prueba-seg02"));
    }

    @Test
    @DisplayName("SEG03: clave incorrecta y usuario inexistente reciben el mismo 401 genérico")
    void credencialesInvalidasMismoMensaje() throws Exception {
        String claveMala = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"esp.seguridad\",\"clave\":\"otigd2026\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String usuarioInexistente = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"no.existe\",\"clave\":\"Cualquiera#1\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(claveMala).get("detail").asText())
                .isEqualTo(objectMapper.readTree(usuarioInexistente).get("detail").asText())
                .isEqualTo("Usuario o clave incorrectos.");
    }

    @Test
    @DisplayName("SEG04: tras 5 intentos fallidos el usuario queda bloqueado (423 + Retry-After) y se audita")
    void bloqueoTrasCincoIntentosFallidos() throws Exception {
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"esp.soporte\",\"clave\":\"Incorrecta#" + i + "\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // Incluso con la clave correcta, mientras dure el bloqueo
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"esp.soporte\",\"clave\":\"" + UsuariosDemo.clave("esp.soporte") + "\"}"))
                .andExpect(status().isLocked())
                .andExpect(header().string("Retry-After", notNullValue()))
                .andExpect(jsonPath("$.codigo").value("USUARIO_BLOQUEADO"))
                .andExpect(jsonPath("$.segundosRestantes").value(greaterThan(0)));

        assertThat(bitacora.listarPagina(0, 100, "USUARIO_BLOQUEADO", "esp.soporte").total()).isEqualTo(1);
        assertThat(bitacora.listarPagina(0, 100, "LOGIN_FALLIDO", "esp.soporte").total()).isEqualTo(5);
        assertThat(bitacora.listarPagina(0, 100, "LOGIN_BLOQUEADO", "esp.soporte").total()).isEqualTo(1);
    }

    @Test
    @DisplayName("SEG05: la bitácora es solo para JEFATURA_OTIGD (403 auditado para otros roles)")
    void bitacoraSoloJefatura() throws Exception {
        String tokenMesa = login("mesa.partes");
        mockMvc.perform(get("/api/bitacora").header("X-Session-Token", tokenMesa))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        assertThat(bitacora.listarPagina(0, 50, "ACCESO_DENEGADO", "mesa.partes").contenido())
                .anyMatch(r -> r.getDetalle().contains("CONSULTAR_BITACORA"));

        String tokenJefe = login("jefatura.otigd");
        mockMvc.perform(get("/api/bitacora").param("size", "5").header("X-Session-Token", tokenJefe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamano").value(5))
                .andExpect(jsonPath("$.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.contenido", hasSize(lessThanOrEqualTo(5))))
                .andExpect(jsonPath("$.contenido[0].accion").value(notNullValue()));

        mockMvc.perform(get("/api/bitacora").param("accion", "LOGIN_EXITOSO").header("X-Session-Token", tokenJefe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[*].accion", everyItem(is("LOGIN_EXITOSO"))));

        mockMvc.perform(get("/api/bitacora").param("size", "500").header("X-Session-Token", tokenJefe))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"))
                .andExpect(jsonPath("$.errores[0].campo").value("size"));
    }

    @Test
    @DisplayName("SEG06: If-Match con versión desactualizada responde 409; If-Match mal formado responde 400")
    void versionDesactualizadaResponde409() throws Exception {
        String token = login("mesa.partes");
        MvcResult detalle = mockMvc.perform(get("/api/expedientes/EXP-2026-0001").header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();
        assertThat(detalle.getResponse().getHeader("ETag")).isEqualTo("\"0\"");

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .header("If-Match", "\"7\"")
                        .contentType(MediaType.APPLICATION_JSON).content(PROVEIDO_VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("EXPEDIENTE_MODIFICADO"))
                .andExpect(jsonPath("$.detail").value("El expediente fue modificado por otro usuario; recargue y vuelva a intentar."));

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .header("If-Match", "version-siete")
                        .contentType(MediaType.APPLICATION_JSON).content(PROVEIDO_VALIDO))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("SEG07: catálogos en DTOs, sin correo institucional ni usuarios solicitantes")
    void catalogosSinDatosSensibles() throws Exception {
        String token = login("mesa.partes");
        MvcResult res = mockMvc.perform(get("/api/catalogos").header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destinatarios", hasSize(5)))
                .andExpect(jsonPath("$.equipos", hasSize(3)))
                .andExpect(jsonPath("$.prioridades", hasSize(3)))
                .andExpect(jsonPath("$.prioridades[0].plazoMaximoDias").value(0))
                .andReturn();
        String json = res.getResponse().getContentAsString();
        assertThat(json).doesNotContain("correo").doesNotContain("@jnj-simulado").doesNotContain("unidad.solicitante");
    }

    @Test
    @DisplayName("SEG08: login devuelve el contrato v2; session informa segundos restantes; logout 204 invalida el token")
    void cicloDeSesionCompleto() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jefatura.otigd\",\"clave\":\"" + UsuariosDemo.clave("jefatura.otigd") + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(notNullValue()))
                .andExpect(jsonPath("$.username").value("jefatura.otigd"))
                .andExpect(jsonPath("$.nombreCompleto").value(notNullValue()))
                .andExpect(jsonPath("$.rol").value("JEFATURA_OTIGD"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(900))
                .andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/auth/session").header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("jefatura.otigd"))
                .andExpect(jsonPath("$.segundosRestantes").value(greaterThan(890)));

        mockMvc.perform(post("/api/auth/logout").header("X-Session-Token", token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/session").header("X-Session-Token", token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEG09: validación devuelve la lista completa de errores por campo")
    void validacionConListaCompletaDeErrores() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION_CAMPOS"))
                .andExpect(jsonPath("$.errores", hasSize(2)));

        String token = login("mesa.partes");
        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoDestino\":\"USUARIO\",\"codigoDestino\":\"\",\"tramite\":\"\",\"prioridad\":\"NORMAL\",\"indicaciones\":\"\",\"plazoDias\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasSize(3)))
                .andExpect(jsonPath("$.errores[*].campo", everyItem(not(is("prioridad")))));

        mockMvc.perform(post("/api/expedientes/EXP-2026-0001/derivar")
                        .header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FORMATO_INVALIDO"));
    }

    @Test
    @DisplayName("SEG10: cabeceras de seguridad en API y contenido estático")
    void cabecerasDeSeguridad() throws Exception {
        for (String ruta : new String[]{"/api/expedientes", "/index.html"}) {
            mockMvc.perform(get(ruta))
                    .andExpect(header().string("Content-Security-Policy",
                            org.hamcrest.Matchers.allOf(
                                    org.hamcrest.Matchers.containsString("default-src 'self'"),
                                    org.hamcrest.Matchers.containsString("script-src 'self'"),
                                    not(org.hamcrest.Matchers.containsString("unsafe-inline")))))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("Referrer-Policy", "same-origin"))
                    .andExpect(header().string("X-Frame-Options", "DENY"));
        }
    }

    @Test
    @DisplayName("SEG11: simular-fallo exige rol Jefatura (perfil demo activo por defecto)")
    void simularFalloSoloJefatura() throws Exception {
        String tokenMesa = login("mesa.partes");
        mockMvc.perform(post("/api/demo/simular-fallo").param("activo", "true").header("X-Session-Token", tokenMesa))
                .andExpect(status().isForbidden());
        assertThat(notificador.isSimularFallo()).isFalse();

        String tokenJefe = login("jefatura.otigd");
        try {
            mockMvc.perform(post("/api/demo/simular-fallo").param("activo", "true").header("X-Session-Token", tokenJefe))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(true));
            assertThat(notificador.isSimularFallo()).isTrue();
        } finally {
            notificador.setSimularFallo(false);
        }
    }

    @Test
    @DisplayName("SEG12: los adjuntos sembrados verifican su integridad SHA-256 en el detalle")
    void adjuntosConIntegridadVerificada() throws Exception {
        String token = login("mesa.partes");
        MvcResult res = mockMvc.perform(get("/api/expedientes/EXP-2026-0003").header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adjuntos[0].integridadVerificada").value(true))
                .andReturn();
        JsonNode adjunto = objectMapper.readTree(res.getResponse().getContentAsString()).get("adjuntos").get(0);
        assertThat(adjunto.get("codigoIntegridadHash").asText()).hasSize(64).isNotEqualTo(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
        assertThat(adjunto.has("contenidoSimulado")).isFalse();
    }

    @Test
    @DisplayName("SEG14: la bandeja por código ya no existe (la reemplaza /notificaciones/mias) y las actuaciones salen como DTO")
    void bandejaRetiradaYActuacionesEnDTO() throws Exception {
        String tokenJefe = login("jefatura.otigd");
        mockMvc.perform(get("/api/bandeja/TODOS").header("X-Session-Token", tokenJefe))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/expedientes/EXP-2026-0002").header("X-Session-Token", tokenJefe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actuaciones[0].descripcionAccion").value(notNullValue()))
                .andExpect(jsonPath("$.actuaciones[0].estadoResultante").value("Registrado"));
    }

    @Test
    @DisplayName("SEG15: los stubs de plataformas del Estado se consultan con sesión y siguen siendo simulados (RNF10)")
    void stubsDePlataformas() throws Exception {
        mockMvc.perform(get("/api/stubs/plataformas").header("X-Session-Token", login("mesa.partes")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].plataforma", org.hamcrest.Matchers.containsInAnyOrder(
                        "PIDE", "MESA DIGITAL PERÚ", "CASILLA ÚNICA PERÚ", "SGD PERÚ")))
                .andExpect(jsonPath("$[*].estado", everyItem(is("STUB_ACTIVO"))));
    }

    @Test
    @DisplayName("SEG16: el actuator solo expone /actuator/health, sin sesión y sin detalles internos (B18)")
    void actuatorSoloHealth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        for (String ruta : new String[]{"/actuator/env", "/actuator/beans", "/actuator/configprops", "/actuator/metrics"}) {
            mockMvc.perform(get(ruta)).andExpect(status().isNotFound());
        }
    }

    @Test
    @DisplayName("SEG13: la purga programada elimina sesiones inactivas y la audita")
    void purgaDeSesionesVencidas() {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        IBitacora bitacoraMock = mock(IBitacora.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        Usuario usuario = new Usuario("mesa.partes", "Operador", "x@y", Rol.OPERADOR_MESA_PARTES, null);
        when(repo.buscarUsuarioPorUsername("mesa.partes")).thenReturn(Optional.of(usuario));
        when(repo.obtenerHashClave("mesa.partes")).thenReturn(Optional.of(encoder.encode("Clave#1")));
        when(bitacoraMock.registrar(any())).thenAnswer(inv -> inv.getArgument(0));

        CajaBlancaCoberturaTest.RelojAjustable reloj = new CajaBlancaCoberturaTest.RelojAjustable(Instant.parse("2026-11-26T15:00:00Z"));
        AuthService auth = new AuthService(repo, bitacoraMock, reloj, encoder, 15, 5, 10);
        auth.autenticar("mesa.partes", "Clave#1", "127.0.0.1");
        auth.autenticar("mesa.partes", "Clave#1", "127.0.0.1");
        assertThat(auth.sesionesActivas()).isEqualTo(2);

        reloj.avanzar(Duration.ofMinutes(10));
        assertThat(auth.purgarSesionesVencidas()).isZero();

        reloj.avanzar(Duration.ofMinutes(6));
        assertThat(auth.purgarSesionesVencidas()).isEqualTo(2);
        assertThat(auth.sesionesActivas()).isZero();
        org.mockito.Mockito.verify(bitacoraMock, org.mockito.Mockito.times(2))
                .registrar(org.mockito.ArgumentMatchers.argThat((RegistroAuditoria r) ->
                        "SESION_CERRADA".equals(r.getAccion()) && r.getDetalle().contains("purgada")));
    }
}
