package pe.gob.jnj.otigd.sgd;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.SesionInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los textos que llegan al usuario (mensajes de error, historial y detalle de la bitácora) usan lenguaje de
 * negocio: no citan requisitos (RNF01), clases de diseño (ReglaPorTipo) ni códigos internos de equipo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MensajesUsuarioTest {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static void sinJerga(String texto) {
        assertThat(texto).doesNotContain("RNF", "ReglaPor", "flujo 7a", "INFRA_SEG");
    }

    private AuthService authServiceConReloj(IBitacora bitacora, CajaBlancaCoberturaTest.RelojAjustable reloj) {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        Usuario actor = new Usuario("mesa.partes", "Lucía Mendoza", "mesa@jnj.gob.pe", Rol.OPERADOR_MESA_PARTES, null);
        when(repo.buscarUsuarioPorUsername("mesa.partes")).thenReturn(Optional.of(actor));
        when(repo.obtenerHashClave("mesa.partes")).thenReturn(Optional.of(ENCODER.encode("Clave#Prueba1")));
        return new AuthService(repo, bitacora, reloj, ENCODER, 15, 5, 10);
    }

    private String detalleSesionCerrada(IBitacora bitacora) {
        ArgumentCaptor<RegistroAuditoria> captor = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(bitacora, atLeastOnce()).registrar(captor.capture());
        return captor.getAllValues().stream()
                .filter(r -> "SESION_CERRADA".equals(r.getAccion()))
                .map(RegistroAuditoria::getDetalle)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("MSG01: el cierre de sesión por inactividad se registra en la bitácora sin citar requisitos")
    void cierrePorInactividadSinJerga() {
        IBitacora bitacora = mock(IBitacora.class);
        var reloj = new CajaBlancaCoberturaTest.RelojAjustable(Instant.parse("2026-11-30T15:00:00Z"));
        AuthService auth = authServiceConReloj(bitacora, reloj);
        String token = auth.autenticar("mesa.partes", "Clave#Prueba1", "127.0.0.1").getToken();

        reloj.avanzar(Duration.ofMinutes(16));
        assertThatThrownBy(() -> auth.validarSesion(token, "127.0.0.1")).isInstanceOf(SesionInvalidaException.class);

        String detalle = detalleSesionCerrada(bitacora);
        assertThat(detalle).isEqualTo("Sesión cerrada por inactividad de 15 minutos");
        sinJerga(detalle);
    }

    @Test
    @DisplayName("MSG02: la purga de sesiones vencidas se registra en la bitácora sin citar requisitos")
    void purgaSinJerga() {
        IBitacora bitacora = mock(IBitacora.class);
        var reloj = new CajaBlancaCoberturaTest.RelojAjustable(Instant.parse("2026-11-30T15:00:00Z"));
        AuthService auth = authServiceConReloj(bitacora, reloj);
        auth.autenticar("mesa.partes", "Clave#Prueba1", "127.0.0.1");

        reloj.avanzar(Duration.ofMinutes(16));
        assertThat(auth.purgarSesionesVencidas()).isEqualTo(1);

        String detalle = detalleSesionCerrada(bitacora);
        assertThat(detalle).isEqualTo("Sesión purgada por inactividad de 15 minutos");
        sinJerga(detalle);
    }

    @Test
    @DisplayName("MSG03: el historial y el rechazo por regla de Seguridad de la Información usan lenguaje de negocio")
    void historialYReglaSinJerga() throws Exception {
        String login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"mesa.partes\",\"clave\":\"" + UsuariosDemo.clave("mesa.partes") + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(login).get("token").asText();

        mockMvc.perform(get("/api/expedientes/EXP-2026-0003").header("X-Session-Token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actuaciones[*].descripcionAccion", everyItem(not(containsString("ReglaPor")))));

        String error = mockMvc.perform(post("/api/expedientes/EXP-2026-0003/derivar").header("X-Session-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoDestino\":\"EQUIPO\",\"codigoDestino\":\"SISTEMAS\",\"tramite\":\"Revision\","
                                + "\"prioridad\":\"NORMAL\",\"indicaciones\":\"Atender\",\"plazoDias\":1,\"conformidadSimulada\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("REGLA_DERIVACION"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String detalle = objectMapper.readTree(error).get("detail").asText();
        assertThat(detalle).contains("Infraestructura y Seguridad de la Información");
        sinJerga(detalle);
    }
}
