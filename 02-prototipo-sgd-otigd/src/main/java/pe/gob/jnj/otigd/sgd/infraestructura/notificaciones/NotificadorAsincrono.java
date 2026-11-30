package pe.gob.jnj.otigd.sgd.infraestructura.notificaciones;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Despachador asíncrono de notificaciones (RNF06, RNF08) con cola y política de reintentos (flujo excepción 7a).
 */
@Component
public class NotificadorAsincrono implements INotificador {

    private final BandejaDestinatario bandeja;
    private final IBitacora bitacora;
    private final ThreadPoolExecutor executor;
    private final int maxReintentos;
    private final Clock clock;
    private final Queue<Notificacion> colaReintentos = new ConcurrentLinkedQueue<>();
    private volatile boolean simularFallo = false;

    public NotificadorAsincrono(
            BandejaDestinatario bandeja,
            IBitacora bitacora,
            @Qualifier("notificacionExecutor") ThreadPoolExecutor executor,
            @Value("${sgd.notificacion.max-reintentos:3}") int maxReintentos,
            Clock clock) {
        this.bandeja = bandeja;
        this.bitacora = bitacora;
        this.executor = executor;
        this.maxReintentos = maxReintentos;
        this.clock = clock;
    }

    @Override
    public CompletableFuture<Notificacion> notificar(Notificacion notificacion) {
        return CompletableFuture.supplyAsync(() -> procesarConReintentos(notificacion), executor);
    }

    protected Notificacion procesarConReintentos(Notificacion notif) {
        for (int intento = 1; intento <= maxReintentos; intento++) {
            try {
                if (simularFallo) {
                    throw new IllegalStateException("Servicio de notificaciones temporalmente no disponible (simulación flujo 7a)");
                }
                notif.registrarEntrega(intento);
                return bandeja.recibir(notif);
            } catch (RuntimeException ex) {
                notif.registrarPendienteReintento(intento);
                if (intento == 1) {
                    colaReintentos.offer(notif);
                }
                if (intento == maxReintentos) {
                    notif.registrarFallo(intento);
                    try {
                        bandeja.recibir(notif);
                    } catch (RuntimeException bandejaNoDisponible) {
                        // Si la bandeja sigue caída, la notificación queda solo en la cola; la bitácora se registra igual (7a, RNF02).
                    }
                    bitacora.registrar(new RegistroAuditoria(
                            null,
                            "sistema.notificaciones",
                            LocalDateTime.now(clock),
                            "127.0.0.1",
                            "NOTIFICACION_EN_COLA",
                            notif.getIdExpediente(),
                            "Fallo tras " + maxReintentos + " reintentos; notificación en cola para " + notif.getDestino()
                    ));
                    return notif;
                }
            }
        }
        return notif;
    }

    @Override
    public List<Notificacion> listarBandeja(String codigoDestino) {
        return bandeja.listarPorDestino(codigoDestino);
    }

    @Override
    public List<Notificacion> listarTodas() {
        return bandeja.listarTodas();
    }

    @Override
    public List<Notificacion> obtenerColaReintentos() {
        return new ArrayList<>(colaReintentos);
    }

    @Override
    public void setSimularFallo(boolean simularFallo) {
        this.simularFallo = simularFallo;
    }

    @Override
    public boolean isSimularFallo() {
        return simularFallo;
    }
}
