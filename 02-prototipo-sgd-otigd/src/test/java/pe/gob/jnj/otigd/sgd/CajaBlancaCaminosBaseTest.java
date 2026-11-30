package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.BandejaDestinatario;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.NotificadorAsincrono;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Caminos base de McCabe para NotificadorAsincrono.procesarConReintentos() (flujo 7a).
 * Grafo de flujo: N = 10, E = 14, V(G) = 14 - 10 + 2 = 6 = 5 predicados + 1.
 * La suite original cubría P1 (CN01), P5 (CB07) y P6 (CN14); estas pruebas cubren P2, P3 y P4.
 */
class CajaBlancaCaminosBaseTest {

    private BandejaDestinatario bandeja;
    private IBitacora bitacora;
    private ThreadPoolExecutor executor;

    @BeforeEach
    void preparar() {
        bandeja = mock(BandejaDestinatario.class);
        bitacora = mock(IBitacora.class);
        executor = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    }

    @AfterEach
    void cerrar() {
        executor.shutdown();
    }

    private Notificacion nuevaNotificacion() {
        return new Notificacion(null, "EXP-1", "Mesa", "Sistemas", "SISTEMAS",
                Prioridad.NORMAL, 2, LocalDate.now(), "Msg", LocalDateTime.now(), false, "EN_PROCESO", 0);
    }

    @Test
    @DisplayName("CB11 (P2: 1-9-10): con maxReintentos = 0 no entra al bucle y no toca bandeja ni bitácora")
    void cb11_sinReintentosConfigurados() {
        // Arrange
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, executor, 0, 0L, 5, 50, Clock.systemUTC());
        // Act
        Notificacion res = notificador.notificar(nuevaNotificacion()).join();
        // Assert
        assertThat(res.getEstadoEntrega()).isEqualTo("EN_PROCESO");
        verifyNoInteractions(bandeja, bitacora);
    }

    @Test
    @DisplayName("CB12 (P3: 1-2-4-5-6-7-10): fallo simulado con maxReintentos = 1 queda FALLIDA_EN_COLA y en bitácora")
    void cb12_falloSimuladoUnSoloIntento() {
        // Arrange
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, executor, 1, 0L, 5, 50, Clock.systemUTC());
        notificador.setSimularFallo(true);
        // Act
        Notificacion res = notificador.notificar(nuevaNotificacion()).join();
        // Assert
        assertThat(res.getEstadoEntrega()).isEqualTo("FALLIDA_EN_COLA");
        assertThat(res.getIntentos()).isEqualTo(1);
        assertThat(notificador.obtenerColaReintentos()).hasSize(1);
        verify(bitacora).registrar(any(RegistroAuditoria.class));
    }

    @Test
    @DisplayName("CB13 (P4: 1-2-3-4-5-6-7-10): si la bandeja está caída en todos los intentos, igual queda FALLIDA_EN_COLA y en bitácora")
    void cb13_bandejaCaidaEnTodosLosIntentos() {
        // Arrange
        when(bandeja.recibir(any(Notificacion.class))).thenThrow(new RuntimeException("Bandeja no disponible"));
        NotificadorAsincrono notificador = new NotificadorAsincrono(bandeja, bitacora, executor, 3, 0L, 5, 50, Clock.systemUTC());
        // Act
        Notificacion res = notificador.notificar(nuevaNotificacion()).join();
        // Assert
        assertThat(res.getEstadoEntrega()).isEqualTo("FALLIDA_EN_COLA");
        assertThat(res.getIntentos()).isEqualTo(3);
        verify(bitacora).registrar(any(RegistroAuditoria.class));
    }
}
