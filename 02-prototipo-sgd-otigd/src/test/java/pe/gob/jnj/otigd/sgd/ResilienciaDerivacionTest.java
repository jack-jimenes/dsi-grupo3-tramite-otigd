package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionOperations;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.DerivacionService;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoRegistrado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.EventoExpedienteDerivado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.IObservadorDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.eventos.PublicadorEventosDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.TipoSolicitud;
import pe.gob.jnj.otigd.sgd.dominio.modelo.UnidadSolicitante;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorPrioridad;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorTipo;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Resiliencia del patrón Observer en CU03 (B6, B7): el fallo de un observador no impide que los demás
 * se ejecuten ni revierte la derivación ya confirmada, y queda registrado en la bitácora.
 */
class ResilienciaDerivacionTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-26T15:00:00Z"), ZoneId.of("America/Lima"));
    private final Usuario actor = new Usuario("mesa.partes", "Lucía Mendoza", "m@x", Rol.OPERADOR_MESA_PARTES, null);
    private final Usuario destino = new Usuario("esp.sistemas", "Valeria Torres", "v@x", Rol.EQUIPO_OTIGD,
            new Equipo("SISTEMAS", "Sistemas", "SIS"));

    private static final class ObservadorQueFalla implements IObservadorDerivacion {
        @Override
        public void alDerivarExpediente(EventoExpedienteDerivado evento) {
            throw new IllegalStateException("bitácora no disponible");
        }
    }

    private static final class ObservadorQueAnota implements IObservadorDerivacion {
        private final List<String> recibidos = new ArrayList<>();

        @Override
        public void alDerivarExpediente(EventoExpedienteDerivado evento) {
            recibidos.add(evento.getExpediente().getIdentificador());
        }
    }

    private Expediente nuevoExpediente() {
        return new Expediente("EXP-RES-1", "Asunto", LocalDate.of(2026, 11, 20),
                new UnidadSolicitante("Dirección General", "DG", "dg@x"),
                new TipoSolicitud("CAMBIO_SOFTWARE", "Cambio de Software", 2),
                Prioridad.NORMAL, new EstadoRegistrado(), null, null, null, null, null,
                List.of(new DocumentoAdjunto("a.pdf", 1.0, "0".repeat(64))), List.of(), List.of());
    }

    @Test
    @DisplayName("RES01: un observador que falla no impide que el siguiente se ejecute; el evento registra ambos resultados")
    void observadorQueFallaNoBloqueaALosDemas() {
        PublicadorEventosDerivacion publicador = new PublicadorEventosDerivacion();
        ObservadorQueAnota anotador = new ObservadorQueAnota();
        publicador.suscribir(new ObservadorQueFalla());
        publicador.suscribir(anotador);

        EventoExpedienteDerivado evento = new EventoExpedienteDerivado(nuevoExpediente(), null, actor, "127.0.0.1",
                LocalDateTime.now(RELOJ));
        publicador.notificarObservadores(evento);

        assertThat(anotador.recibidos).containsExactly("EXP-RES-1");
        assertThat(evento.getObservadoresEjecutados()).containsExactly("ObservadorQueAnota");
        assertThat(evento.getObservadoresFallidos()).containsOnlyKeys("ObservadorQueFalla");
        assertThat(evento.getObservadoresFallidos().get("ObservadorQueFalla")).contains("bitácora no disponible");
    }

    @Test
    @DisplayName("RES02: la derivación confirmada se mantiene si un observador falla, y el fallo se audita como OBSERVADOR_FALLIDO")
    void derivacionConfirmadaSobreviveAlFalloDeUnObservador() {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        IBitacora bitacora = mock(IBitacora.class);
        Expediente exp = nuevoExpediente();
        when(repo.buscarPorId("EXP-RES-1")).thenReturn(Optional.of(exp));
        when(repo.buscarUsuarioPorUsername("esp.sistemas")).thenReturn(Optional.of(destino));
        when(repo.siguienteNumeroProveido(2026)).thenReturn("PROV-2026-0042");
        when(repo.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        PublicadorEventosDerivacion publicador = new PublicadorEventosDerivacion();
        ObservadorQueAnota anotador = new ObservadorQueAnota();
        publicador.suscribir(new ObservadorQueFalla());
        publicador.suscribir(anotador);

        AuthService auth = new AuthService(repo, bitacora, RELOJ, new BCryptPasswordEncoder(4), 15, 5, 10);
        DerivacionService servicio = new DerivacionService(repo, auth,
                new SelectorEstrategiaDerivacion(List.of(new ReglaPorTipo(), new ReglaPorPrioridad())),
                publicador, RELOJ, TransactionOperations.withoutTransaction(), bitacora);

        DerivacionService.ResultadoDerivacion r = servicio.derivarExpediente("EXP-RES-1",
                new DerivacionService.SolicitudDerivacionCommand("USUARIO", "esp.sistemas", "Atención", Prioridad.NORMAL,
                        "Revisar", 2, true), actor, "127.0.0.1");

        assertThat(r.derivacion().getNumeroProveido()).isEqualTo("PROV-2026-0042");
        assertThat(r.estadoAnterior()).isEqualTo("Registrado");
        assertThat(r.expediente().getNombreEstado()).isEqualTo("En trámite");
        assertThat(r.observadoresEjecutados()).containsExactly("ObservadorQueAnota");
        assertThat(r.observadoresFallidos()).containsExactly("ObservadorQueFalla");
        assertThat(r.duracionMs()).isGreaterThanOrEqualTo(0);
        assertThat(anotador.recibidos).containsExactly("EXP-RES-1");
        verify(bitacora).registrar(argThat((RegistroAuditoria a) ->
                "OBSERVADOR_FALLIDO".equals(a.getAccion()) && a.getDetalle().contains("PROV-2026-0042")));
    }

    @Test
    @DisplayName("RES03: si la propia bitácora falla al auditar el error, la excepción original de la derivación se conserva")
    void falloDeBitacoraNoOcultaLaExcepcionOriginal() {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        IBitacora bitacora = mock(IBitacora.class);
        when(repo.buscarPorId("EXP-NO")).thenReturn(Optional.empty());
        when(bitacora.registrar(any())).thenThrow(new IllegalStateException("BD de auditoría caída"));

        AuthService auth = new AuthService(repo, mock(IBitacora.class), RELOJ, new BCryptPasswordEncoder(4), 15, 5, 10);
        DerivacionService servicio = new DerivacionService(repo, auth,
                new SelectorEstrategiaDerivacion(List.of(new ReglaPorPrioridad())),
                new PublicadorEventosDerivacion(), RELOJ, TransactionOperations.withoutTransaction(), bitacora);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> servicio.derivarExpediente("EXP-NO",
                        new DerivacionService.SolicitudDerivacionCommand("USUARIO", "esp.sistemas", "T", Prioridad.NORMAL,
                                "I", 1, true), actor, "127.0.0.1"))
                .isInstanceOf(pe.gob.jnj.otigd.sgd.aplicacion.ExpedienteNoEncontradoException.class);
    }
}
