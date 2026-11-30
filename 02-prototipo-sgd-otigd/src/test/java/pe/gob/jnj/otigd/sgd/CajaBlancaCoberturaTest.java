package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.DerivacionService;
import pe.gob.jnj.otigd.sgd.aplicacion.SesionInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoEnTramite;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoObservado;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoRegistrado;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoResuelto;
import pe.gob.jnj.otigd.sgd.dominio.estado.FabricaEstadoExpediente;
import pe.gob.jnj.otigd.sgd.dominio.estado.TransicionEstadoInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.eventos.EventoExpedienteDerivado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.PublicadorEventosDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.TipoSolicitud;
import pe.gob.jnj.otigd.sgd.dominio.modelo.UnidadSolicitante;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorPrioridad;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorTipo;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.BandejaDestinatario;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.NotificadorAsincrono;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.support.TransactionOperations;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Casos de prueba de Caja Blanca (CB01-CB10): cobertura de ramas, decisiones y caminos independientes.
 */
class CajaBlancaCoberturaTest {

    private static final LocalDateTime MOMENTO = LocalDateTime.of(2026, 11, 20, 9, 0);
    private static final Clock RELOJ_FIJO = Clock.fixed(Instant.parse("2026-11-26T15:00:00Z"), ZoneId.of("America/Lima"));

    private final Equipo eqSis = new Equipo("SISTEMAS", "Sistemas", "SIS");
    private final Equipo eqSeg = new Equipo("INFRA_SEG", "Infraestructura y Seguridad", "ISI");
    private final Usuario actor = new Usuario("mesa.partes", "Lucía Mendoza", "mesa@jnj.gob.pe", Rol.OPERADOR_MESA_PARTES, null);
    private final Usuario destSis = new Usuario("esp.sistemas", "Valeria Torres", "vtorres@jnj.gob.pe", Rol.EQUIPO_OTIGD, eqSis);
    private final Usuario destSeg = new Usuario("esp.seguridad", "Diego Salazar", "dsalazar@jnj.gob.pe", Rol.EQUIPO_OTIGD, eqSeg);

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    private static AuthService nuevoAuthService(IExpedienteRepository repo, IBitacora bitacora, Clock clock) {
        return new AuthService(repo, bitacora, clock, ENCODER, 15, 5, 10);
    }

    /** Reloj de prueba que avanza bajo control del test (reemplaza al antiguo hook setUltimaActividadParaPrueba). */
    static final class RelojAjustable extends Clock {
        private Instant instante;
        private final ZoneId zona;

        RelojAjustable(Instant inicio) {
            this(inicio, ZoneId.of("America/Lima"));
        }

        private RelojAjustable(Instant inicio, ZoneId zona) {
            this.instante = inicio;
            this.zona = zona;
        }

        void avanzar(Duration d) {
            instante = instante.plus(d);
        }

        @Override public ZoneId getZone() { return zona; }
        @Override public Clock withZone(ZoneId z) { return new RelojAjustable(instante, z); }
        @Override public Instant instant() { return instante; }
    }

    private Expediente nuevoExp(String codigoTipo, String codigoEstado) {
        return new Expediente(
                "EXP-TEST-1",
                "Asunto de prueba",
                LocalDate.of(2026, 11, 20),
                new UnidadSolicitante("Dirección General", "DG", "dg@jnj.gob.pe"),
                new TipoSolicitud(codigoTipo, codigoTipo, 1),
                Prioridad.NORMAL,
                FabricaEstadoExpediente.desdeCodigo(codigoEstado),
                null,
                null,
                null,
                null,
                null,
                List.of(new DocumentoAdjunto("doc.pdf", 1.0, "a".repeat(64))),
                List.of(),
                List.of()
        );
    }

    @Test
    @DisplayName("CB01: Cobertura completa de transiciones del patrón State (Registrado -> En trámite -> Observado -> Registrado -> En trámite -> Resuelto)")
    void cb01_ramasCompletasPatronState() {
        Expediente exp = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        DatosProveido prov = new DatosProveido(destSis, null, "Evaluación", Prioridad.NORMAL, "Revisar", 2, true);
        Plazo plazo = new Plazo(LocalDate.of(2026, 11, 24), 2);

        assertThatThrownBy(() -> exp.resolver("No aplica", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.subsanar(actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);

        exp.derivar(prov, plazo, actor, "PROV-1", MOMENTO);
        assertThat(exp.getEstadoActual()).isInstanceOf(EstadoEnTramite.class);

        // Reasignación dentro de En trámite
        DatosProveido reasignacion = new DatosProveido(destSeg, null, "Apoyo", Prioridad.URGENTE, "Reasignar", 1, true);
        exp.derivar(reasignacion, plazo, actor, "PROV-2", MOMENTO);
        assertThat(exp.getCodigoEstado()).isEqualTo("EN_TRAMITE");

        // En trámite -> Observado -> Registrado
        assertThatThrownBy(() -> exp.subsanar(actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        exp.observar("Falta firma", actor, MOMENTO);
        assertThat(exp.getEstadoActual()).isInstanceOf(EstadoObservado.class);
        assertThatThrownBy(() -> exp.derivar(prov, plazo, actor, "PROV-3", MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.observar("Otra", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.resolver("Cerrar", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);

        exp.subsanar(actor, MOMENTO);
        assertThat(exp.getEstadoActual()).isInstanceOf(EstadoRegistrado.class);

        // Registrado -> En trámite -> Resuelto (estado final)
        exp.derivar(prov, plazo, actor, "PROV-4", MOMENTO);
        exp.resolver("Atendido satisfactoriamente", actor, MOMENTO);
        assertThat(exp.getEstadoActual()).isInstanceOf(EstadoResuelto.class);
        assertThatThrownBy(() -> exp.derivar(prov, plazo, actor, "PROV-5", MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.observar("Obs", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.resolver("Dup", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> exp.subsanar(actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
    }

    @Test
    @DisplayName("CB02: Cobertura de ramas inválidas en observación/resolución vacía y FabricaEstadoExpediente")
    void cb02_ramasValidacionMotivosYFabrica() {
        Expediente expReg = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        assertThatThrownBy(() -> expReg.observar("  ", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);

        Expediente expTra = nuevoExp("CAMBIO_SOFTWARE", "EN_TRAMITE");
        assertThatThrownBy(() -> expTra.observar("", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);
        assertThatThrownBy(() -> expTra.resolver(" ", actor, MOMENTO)).isInstanceOf(TransicionEstadoInvalidaException.class);

        assertThatThrownBy(() -> FabricaEstadoExpediente.desdeCodigo(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FabricaEstadoExpediente.desdeCodigo("OTRO")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CB03: Cobertura de ramas de Strategy (ReglaPorPrioridad vs ReglaPorTipo y salto de fin de semana)")
    void cb03_ramasStrategyYCalculoDiasHabiles() {
        ReglaPorPrioridad reglaPrio = new ReglaPorPrioridad();
        ReglaPorTipo reglaTipo = new ReglaPorTipo();
        SelectorEstrategiaDerivacion selector = new SelectorEstrategiaDerivacion(List.of(reglaTipo, reglaPrio));

        Expediente expSoft = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        Expediente expSeg = nuevoExp("SEGURIDAD_INFO", "REGISTRADO");

        DatosProveido provNormal = new DatosProveido(destSis, null, "Evaluación", Prioridad.NORMAL, "Ind", 2, true);
        assertThat(selector.seleccionar(expSoft, provNormal)).isSameAs(reglaPrio);
        assertThat(selector.seleccionar(expSeg, provNormal)).isSameAs(reglaTipo);

        // ReglaPorTipo debe limitar NORMAL (2) al plazo base de SEGURIDAD_INFO (1) y exigir equipo INFRA_SEG/Jefatura
        assertThat(reglaTipo.calcularPlazoMaximoDias(expSeg, provNormal)).isEqualTo(1);
        assertThatThrownBy(() -> reglaTipo.validar(expSeg, provNormal)).isInstanceOf(ReglaDerivacionException.class);

        DatosProveido provSegValido = new DatosProveido(null, eqSeg, "Evaluación", Prioridad.NORMAL, "Revisar TLS", 1, true);
        reglaTipo.validar(expSeg, provSegValido);

        // Viernes 27/11/2026 + 1 día hábil => Lunes 30/11/2026 (salta sábado y domingo)
        LocalDate viernes = LocalDate.of(2026, 11, 27);
        assertThat(reglaPrio.calcularFechaVencimiento(viernes, 1)).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(reglaPrio.calcularFechaVencimiento(viernes, 0)).isEqualTo(viernes);
    }

    @Test
    @DisplayName("CB04: Ramas de validación común en IReglaDerivacion (conformidad, nulo, trámite vacío)")
    void cb04_ramasValidacionComunStrategy() {
        ReglaPorPrioridad regla = new ReglaPorPrioridad();
        Expediente exp = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");

        assertThatThrownBy(() -> regla.validar(exp, null)).isInstanceOf(ReglaDerivacionException.class);
        assertThatThrownBy(() -> regla.validar(exp, new DatosProveido(null, null, "T", Prioridad.NORMAL, "I", 1, true)))
                .isInstanceOf(ReglaDerivacionException.class);
        assertThatThrownBy(() -> regla.validar(exp, new DatosProveido(destSis, null, " ", Prioridad.NORMAL, "I", 1, true)))
                .isInstanceOf(ReglaDerivacionException.class);
        assertThatThrownBy(() -> regla.validar(exp, new DatosProveido(destSis, null, "T", Prioridad.NORMAL, "I", 1, false)))
                .isInstanceOf(ReglaDerivacionException.class);
        assertThatThrownBy(() -> regla.validar(exp, new DatosProveido(destSis, null, "T", Prioridad.NORMAL, "I", -1, true)))
                .isInstanceOf(ReglaDerivacionException.class)
                .hasMessageContaining("negativo");
    }

    @Test
    @DisplayName("CB05: Excepción 6a en DerivacionService - fallo de persistencia revierte/aborta y NO notifica a observadores")
    void cb05_falloPersistenciaNoDisparaObserver() {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        IBitacora bitacora = mock(IBitacora.class);
        AuthService authService = nuevoAuthService(repo, bitacora, RELOJ_FIJO);
        SelectorEstrategiaDerivacion selector = new SelectorEstrategiaDerivacion(List.of(new ReglaPorTipo(), new ReglaPorPrioridad()));
        PublicadorEventosDerivacion publicador = mock(PublicadorEventosDerivacion.class);

        Expediente exp = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        when(repo.buscarPorId("EXP-TEST-1")).thenReturn(Optional.of(exp));
        when(repo.buscarUsuarioPorUsername("esp.sistemas")).thenReturn(Optional.of(destSis));
        when(repo.guardar(any())).thenThrow(new RuntimeException("Error simulado de base de datos"));

        DerivacionService service = new DerivacionService(repo, authService, selector, publicador, RELOJ_FIJO,
                TransactionOperations.withoutTransaction(), bitacora);
        DerivacionService.SolicitudDerivacionCommand cmd = new DerivacionService.SolicitudDerivacionCommand(
                "USUARIO", "esp.sistemas", "Evaluación", Prioridad.NORMAL, "Indicaciones", 2, true
        );

        assertThatThrownBy(() -> service.derivarExpediente("EXP-TEST-1", cmd, actor, "127.0.0.1"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Error simulado");

        verify(publicador, never()).notificarObservadores(any(EventoExpedienteDerivado.class));
        verify(bitacora).registrar(org.mockito.ArgumentMatchers.argThat((RegistroAuditoria r) ->
                "DERIVACION_FALLIDA".equals(r.getAccion()) && r.getDetalle().contains("Error simulado")));
    }

    @Test
    @DisplayName("CB06: Expiración de sesión por inactividad >= 15 minutos (RNF01)")
    void cb06_expiracionSesionQuinceMinutos() {
        IExpedienteRepository repo = mock(IExpedienteRepository.class);
        IBitacora bitacora = mock(IBitacora.class);
        when(repo.buscarUsuarioPorUsername("mesa.partes")).thenReturn(Optional.of(actor));
        when(repo.obtenerHashClave("mesa.partes")).thenReturn(Optional.of(ENCODER.encode("Clave#Prueba1")));

        RelojAjustable reloj = new RelojAjustable(Instant.parse("2026-11-26T15:00:00Z"));
        AuthService authService = nuevoAuthService(repo, bitacora, reloj);
        AuthService.SesionActiva sesion = authService.autenticar("mesa.partes", "Clave#Prueba1", "127.0.0.1");

        // A los 14 min sigue vigente; la validación renueva la actividad
        reloj.avanzar(Duration.ofMinutes(14));
        assertThat(authService.validarSesion(sesion.getToken(), "127.0.0.1")).isSameAs(actor);

        // 15 min sin actividad desde la última validación: expira
        reloj.avanzar(Duration.ofMinutes(15));
        assertThatThrownBy(() -> authService.validarSesion(sesion.getToken(), "127.0.0.1"))
                .isInstanceOf(SesionInvalidaException.class)
                .hasMessageContaining("15 minutos");
        verify(bitacora, times(2)).registrar(any(RegistroAuditoria.class));
    }

    @Test
    @DisplayName("CB07: Loop de reintentos en NotificadorAsincrono (éxito en intento 2 tras fallo transitorio)")
    void cb07_reintentoExitosoTrasFalloTransitorio() {
        BandejaDestinatario bandeja = mock(BandejaDestinatario.class);
        IBitacora bitacora = mock(IBitacora.class);
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<>());

        AtomicInteger llamadas = new AtomicInteger(0);
        when(bandeja.recibir(any(Notificacion.class))).thenAnswer(inv -> {
            if (llamadas.incrementAndGet() == 1) {
                throw new RuntimeException("Fallo transitorio en primer intento");
            }
            return inv.getArgument(0);
        });

        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, executor, 3, 0L, 5, 50, RELOJ_FIJO);
        Notificacion notif = new Notificacion(
                null, "EXP-1", "Mesa", "Sistemas", "SISTEMAS",
                Prioridad.NORMAL, 2, LocalDate.now(), "Msg", LocalDateTime.now(), false, "EN_PROCESO", 0
        );

        Notificacion res = notificador.notificar(notif).join();
        assertThat(res.getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(res.getIntentos()).isEqualTo(2);
        executor.shutdown();
    }

    @Test
    @DisplayName("CB08: Cobertura de Plazo y DocumentoAdjunto (vencido, próximo a vencer, hash SHA-256)")
    void cb08_plazoYDocumentoAdjunto() {
        LocalDate hoy = LocalDate.of(2026, 11, 26);
        Plazo porVencer = new Plazo(hoy.plusDays(1), 2);
        Plazo vencido = new Plazo(hoy.minusDays(1), 2);

        assertThat(porVencer.estaProximoAVencer(hoy)).isTrue();
        assertThat(porVencer.estaVencido(hoy)).isFalse();
        assertThat(vencido.estaVencido(hoy)).isTrue();

        // Vector de prueba FIPS 180-2: SHA-256("abc")
        String sha256Abc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        byte[] abc = "abc".getBytes(StandardCharsets.UTF_8);
        assertThat(DocumentoAdjunto.calcularHash(abc)).isEqualTo(sha256Abc);

        DocumentoAdjunto valido = new DocumentoAdjunto("a.pdf", 1.2, sha256Abc, abc);
        DocumentoAdjunto validoMayusculas = new DocumentoAdjunto("a.pdf", 1.2, sha256Abc.toUpperCase(), abc);
        DocumentoAdjunto alterado = new DocumentoAdjunto("a.pdf", 1.2, sha256Abc, "abd".getBytes(StandardCharsets.UTF_8));
        DocumentoAdjunto hashMalFormado = new DocumentoAdjunto("b.pdf", 1.2, "corto", abc);
        DocumentoAdjunto sinContenido = new DocumentoAdjunto("c.pdf", 1.2, sha256Abc);
        assertThat(valido.verificarIntegridad()).isTrue();
        assertThat(validoMayusculas.verificarIntegridad()).isTrue();
        assertThat(alterado.verificarIntegridad()).isFalse();
        assertThat(hashMalFormado.verificarIntegridad()).isFalse();
        assertThat(sinContenido.verificarIntegridad()).isFalse();
        assertThat(DocumentoAdjunto.desdeContenido("d.pdf", 0.1, abc).verificarIntegridad()).isTrue();
        assertThatThrownBy(() -> DocumentoAdjunto.calcularHash((byte[]) null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CB09: Cobertura de PublicadorEventosDerivacion (suscribir, desuscribir, evitar duplicados)")
    void cb09_publicadorEventos() {
        PublicadorEventosDerivacion pub = new PublicadorEventosDerivacion();
        List<String> recibidos = new ArrayList<>();
        pe.gob.jnj.otigd.sgd.dominio.eventos.IObservadorDerivacion obs = ev -> recibidos.add(ev.getExpediente().getIdentificador());

        pub.suscribir(obs);
        pub.suscribir(obs);
        pub.suscribir(null);
        assertThat(pub.cantidadObservadores()).isEqualTo(1);

        Expediente exp = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        pub.notificarObservadores(new EventoExpedienteDerivado(exp, null, actor, "127.0.0.1", LocalDateTime.now()));
        assertThat(recibidos).containsExactly("EXP-TEST-1");

        pub.desuscribir(obs);
        assertThat(pub.cantidadObservadores()).isZero();
    }

    @Test
    @DisplayName("CB10: SelectorEstrategiaDerivacion sin estrategia compatible lanza excepción")
    void cb10_selectorSinEstrategia() {
        SelectorEstrategiaDerivacion vacio = new SelectorEstrategiaDerivacion(List.of());
        Expediente exp = nuevoExp("CAMBIO_SOFTWARE", "REGISTRADO");
        DatosProveido prov = new DatosProveido(destSis, null, "Evaluación", Prioridad.NORMAL, "Ind", 2, true);

        assertThatThrownBy(() -> vacio.seleccionar(exp, prov))
                .isInstanceOf(ReglaDerivacionException.class);
    }
}
