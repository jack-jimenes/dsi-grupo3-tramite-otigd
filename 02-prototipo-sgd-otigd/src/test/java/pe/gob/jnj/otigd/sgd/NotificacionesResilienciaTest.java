package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.BandejaDestinatario;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.NotificadorAsincrono;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Resiliencia del despachador de notificaciones (B12, B14): backoff exponencial, reproceso acotado de la cola
 * de reintentos y configuración del pool de hilos.
 */
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class NotificacionesResilienciaTest {

    @Autowired
    private NotificadorAsincrono notificadorReal;

    @Autowired
    private BandejaDestinatario bandejaReal;

    @Autowired
    @Qualifier("notificacionExecutor")
    private ThreadPoolExecutor executorReal;

    private final List<ThreadPoolExecutor> executores = new ArrayList<>();

    @AfterEach
    void cerrar() {
        executores.forEach(ThreadPoolExecutor::shutdownNow);
        notificadorReal.setSimularFallo(false);
    }

    private ThreadPoolExecutor nuevoExecutor() {
        ThreadPoolExecutor e = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
        executores.add(e);
        return e;
    }

    private static Notificacion nueva(String destino) {
        return new Notificacion(null, "EXP-NOT-1", "Mesa de Partes", "Destino " + destino, destino,
                Prioridad.NORMAL, 2, LocalDate.of(2026, 12, 2), "Mensaje de prueba",
                LocalDateTime.of(2026, 11, 30, 9, 0), false, "EN_PROCESO", 0);
    }

    @Test
    @DisplayName("NOT01: los reintentos esperan con backoff exponencial (base 50 ms: 50 y 100 ms)")
    void backoffExponencialEntreIntentos() {
        BandejaDestinatario bandeja = mock(BandejaDestinatario.class);
        List<Long> instantes = new ArrayList<>();
        when(bandeja.recibir(any(Notificacion.class))).thenAnswer(inv -> {
            instantes.add(System.nanoTime());
            if (instantes.size() < 3) {
                throw new IllegalStateException("caída transitoria");
            }
            return inv.getArgument(0);
        });
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, mock(IBitacora.class), nuevoExecutor(),
                3, 50L, 5, 50, Clock.systemUTC());

        Notificacion r = notificador.notificar(nueva("esp.sistemas")).join();

        assertThat(r.getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(r.getIntentos()).isEqualTo(3);
        assertThat((instantes.get(1) - instantes.get(0)) / 1_000_000).isGreaterThanOrEqualTo(50);
        assertThat((instantes.get(2) - instantes.get(1)) / 1_000_000).isGreaterThanOrEqualTo(100);
        assertThat(notificador.obtenerColaReintentos()).as("una entrega exitosa sale de la cola").isEmpty();
    }

    @Test
    @DisplayName("NOT02: el reproceso entrega la notificación en cola cuando el canal se recupera y lo audita")
    void reprocesoEntregaCuandoElCanalSeRecupera() {
        BandejaDestinatario bandeja = mock(BandejaDestinatario.class);
        when(bandeja.recibir(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));
        IBitacora bitacora = mock(IBitacora.class);
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, nuevoExecutor(),
                1, 0L, 2, 50, Clock.systemUTC());
        notificador.setSimularFallo(true);
        Notificacion n = notificador.notificar(nueva("esp.sistemas")).join();
        assertThat(n.getEstadoEntrega()).isEqualTo("FALLIDA_EN_COLA");

        notificador.setSimularFallo(false);
        assertThat(notificador.reprocesarColaReintentos()).isEqualTo(1);

        assertThat(n.getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(n.getIntentos()).isEqualTo(2);
        assertThat(notificador.obtenerColaReintentos()).isEmpty();
        verify(bitacora).registrar(argThat((RegistroAuditoria a) -> "NOTIFICACION_REENTREGADA".equals(a.getAccion())
                && NotificadorAsincrono.USUARIO_SISTEMA.equals(a.getUsuario())
                && NotificadorAsincrono.DIRECCION_INTERNA.equals(a.getDireccionRed())));
    }

    @Test
    @DisplayName("NOT03: tras max-reprocesos fallidos la notificación se descarta de la cola y se audita")
    void reprocesoConLimite() {
        BandejaDestinatario bandeja = mock(BandejaDestinatario.class);
        when(bandeja.recibir(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));
        IBitacora bitacora = mock(IBitacora.class);
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, nuevoExecutor(),
                1, 0L, 2, 50, Clock.systemUTC());
        notificador.setSimularFallo(true);
        Notificacion n = notificador.notificar(nueva("esp.sistemas")).join();

        assertThat(notificador.reprocesarColaReintentos()).isZero();
        assertThat(notificador.obtenerColaReintentos()).containsExactly(n);
        assertThat(notificador.reprocesarColaReintentos()).isZero();

        assertThat(notificador.obtenerColaReintentos()).isEmpty();
        assertThat(n.getEstadoEntrega()).isEqualTo("FALLIDA_EN_COLA");
        assertThat(n.getIntentos()).isEqualTo(3);
        verify(bitacora).registrar(argThat((RegistroAuditoria a) -> "NOTIFICACION_DESCARTADA".equals(a.getAccion())));
    }

    @Test
    @DisplayName("NOT04: el reproceso deja en la cola lo que aún está en su ciclo inicial y respeta el tamaño de lote")
    void reprocesoRespetaEstadosYLote() {
        BandejaDestinatario bandeja = mock(BandejaDestinatario.class);
        when(bandeja.recibir(any(Notificacion.class))).thenAnswer(inv -> inv.getArgument(0));
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, mock(IBitacora.class), nuevoExecutor(),
                1, 0L, 5, 1, Clock.systemUTC());
        notificador.setSimularFallo(true);
        Notificacion a = notificador.notificar(nueva("a")).join();
        Notificacion b = notificador.notificar(nueva("b")).join();
        notificador.setSimularFallo(false);

        assertThat(notificador.reprocesarColaReintentos()).as("lote de 1").isEqualTo(1);
        assertThat(a.getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(notificador.obtenerColaReintentos()).containsExactly(b);
        assertThat(notificador.reprocesarColaReintentos()).isEqualTo(1);
        assertThat(notificador.reprocesarColaReintentos()).isZero();
    }

    @Test
    @DisplayName("NOT05: con la bandeja real, el reproceso actualiza la misma fila (no duplica la notificación)")
    void reprocesoActualizaLaMismaFila() {
        notificadorReal.setSimularFallo(true);
        Notificacion n = notificadorReal.notificar(nueva("esp.reproceso")).join();
        assertThat(n.getId()).isNotNull();
        assertThat(bandejaReal.listarPorDestino("esp.reproceso")).hasSize(1);

        notificadorReal.setSimularFallo(false);
        assertThat(notificadorReal.reprocesarColaReintentos()).isGreaterThanOrEqualTo(1);

        List<Notificacion> filas = bandejaReal.listarPorDestino("esp.reproceso");
        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).getId()).isEqualTo(n.getId());
        assertThat(filas.get(0).getEstadoEntrega()).isEqualTo("ENTREGADA");
        assertThat(filas.get(0).getIntentos()).isEqualTo(4);
    }

    @Test
    @DisplayName("NOT06: el pool usa CallerRunsPolicy y no crea hilos daemon (apagado ordenado)")
    void configuracionDelPool() throws Exception {
        assertThat(executorReal.getRejectedExecutionHandler()).isInstanceOf(ThreadPoolExecutor.CallerRunsPolicy.class);
        Thread hilo = executorReal.getThreadFactory().newThread(() -> { });
        assertThat(hilo.isDaemon()).isFalse();
        assertThat(hilo.getName()).startsWith("otigd-notif-");
    }
}
