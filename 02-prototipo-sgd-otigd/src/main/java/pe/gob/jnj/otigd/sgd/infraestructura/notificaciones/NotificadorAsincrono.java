package pe.gob.jnj.otigd.sgd.infraestructura.notificaciones;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Despachador asíncrono de notificaciones (RNF06, RNF08) con cola y política de reintentos (flujo excepción 7a).
 * Los reintentos esperan con backoff exponencial corto y la cola se reprocesa periódicamente con un límite (B12).
 */
@Component
public class NotificadorAsincrono implements INotificador {

    /** Usuario técnico con el que el despachador registra sus eventos en la bitácora. */
    public static final String USUARIO_SISTEMA = "sistema.notificaciones";
    /** Dirección de red de los eventos generados internamente por el servidor. */
    public static final String DIRECCION_INTERNA = "127.0.0.1";

    private static final String ENTREGADA = "ENTREGADA";
    private static final String FALLIDA_EN_COLA = "FALLIDA_EN_COLA";
    private static final System.Logger LOG = System.getLogger(NotificadorAsincrono.class.getName());

    private final BandejaDestinatario bandeja;
    private final IBitacora bitacora;
    private final ThreadPoolExecutor executor;
    private final int maxReintentos;
    private final long backoffInicialMs;
    private final int maxReprocesos;
    private final int loteReproceso;
    private final Clock clock;
    private final Queue<Notificacion> colaReintentos = new ConcurrentLinkedQueue<>();
    private volatile boolean simularFallo = false;

    @Autowired
    public NotificadorAsincrono(
            BandejaDestinatario bandeja,
            IBitacora bitacora,
            @Qualifier("notificacionExecutor") ThreadPoolExecutor executor,
            @Value("${sgd.notificacion.max-reintentos:3}") int maxReintentos,
            @Value("${sgd.notificacion.backoff-inicial-ms:100}") long backoffInicialMs,
            @Value("${sgd.notificacion.max-reprocesos:5}") int maxReprocesos,
            @Value("${sgd.notificacion.lote-reproceso:50}") int loteReproceso,
            Clock clock) {
        this.bandeja = bandeja;
        this.bitacora = bitacora;
        this.executor = executor;
        this.maxReintentos = maxReintentos;
        this.backoffInicialMs = backoffInicialMs;
        this.maxReprocesos = maxReprocesos;
        this.loteReproceso = loteReproceso;
        this.clock = clock;
    }

    @Override
    public CompletableFuture<Notificacion> notificar(Notificacion notificacion) {
        return CompletableFuture.supplyAsync(() -> procesarConReintentos(notificacion), executor);
    }

    /**
     * Grafo de flujo documentado para caja blanca (V(G) = 6). La espera entre intentos y la limpieza de la cola
     * son sentencias secuenciales delegadas en métodos auxiliares, por lo que no agregan predicados.
     */
    protected Notificacion procesarConReintentos(Notificacion notif) {
        for (int intento = 1; intento <= maxReintentos; intento++) {
            try {
                if (simularFallo) {
                    throw new IllegalStateException("Servicio de notificaciones temporalmente no disponible (simulación flujo 7a)");
                }
                notif.registrarEntrega(intento);
                Notificacion entregada = bandeja.recibir(notif);
                colaReintentos.remove(notif);
                return entregada;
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
                    auditar("NOTIFICACION_EN_COLA", notif,
                            "Fallo tras " + maxReintentos + " reintentos; notificación en cola para " + notif.getDestino());
                    return notif;
                }
                esperarAntesDeReintentar(intento);
            }
        }
        return notif;
    }

    /**
     * Backoff exponencial: con 100 ms de base espera 100, 200, 400 ms... antes de los intentos 2, 3, 4...
     */
    long calcularEspera(int intentoFallido) {
        if (backoffInicialMs <= 0) {
            return 0;
        }
        return backoffInicialMs << Math.min(intentoFallido - 1, 10);
    }

    private void esperarAntesDeReintentar(int intentoFallido) {
        long espera = calcularEspera(intentoFallido);
        if (espera <= 0) {
            return;
        }
        try {
            Thread.sleep(espera);
        } catch (InterruptedException interrumpido) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Reprocesa la cola de reintentos (flujo 7a): entrega las notificaciones FALLIDA_EN_COLA si el canal se recuperó;
     * tras max-reprocesos intentos adicionales la notificación se descarta y se audita.
     *
     * @return cantidad de notificaciones entregadas en esta pasada
     */
    @Scheduled(fixedDelayString = "${sgd.notificacion.reproceso-ms:30000}", initialDelayString = "${sgd.notificacion.reproceso-ms:30000}")
    public int reprocesarColaReintentos() {
        int entregadas = 0;
        int lote = Math.min(colaReintentos.size(), loteReproceso);
        for (int i = 0; i < lote; i++) {
            Notificacion notif = colaReintentos.poll();
            if (notif == null) {
                break;
            }
            if (ENTREGADA.equals(notif.getEstadoEntrega())) {
                continue;
            }
            if (!FALLIDA_EN_COLA.equals(notif.getEstadoEntrega())) {
                colaReintentos.offer(notif);
                continue;
            }
            int intento = notif.getIntentos() + 1;
            try {
                if (simularFallo) {
                    throw new IllegalStateException("Servicio de notificaciones aún no disponible (simulación flujo 7a)");
                }
                notif.registrarEntrega(intento);
                bandeja.recibir(notif);
                entregadas++;
                auditar("NOTIFICACION_REENTREGADA", notif, "Entregada en el reproceso de la cola (intento " + intento + ")");
            } catch (RuntimeException ex) {
                notif.registrarFallo(intento);
                if (intento >= maxReintentos + maxReprocesos) {
                    auditar("NOTIFICACION_DESCARTADA", notif, "Se agotaron " + maxReprocesos
                            + " reprocesos; requiere atención manual para " + notif.getDestino());
                } else {
                    colaReintentos.offer(notif);
                }
            }
        }
        return entregadas;
    }

    private void auditar(String accion, Notificacion notif, String detalle) {
        try {
            bitacora.registrar(new RegistroAuditoria(null, USUARIO_SISTEMA, LocalDateTime.now(clock), DIRECCION_INTERNA,
                    accion, notif.getIdExpediente(), detalle));
        } catch (RuntimeException ex) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo registrar " + accion + " en la bitácora", ex);
        }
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
    public List<Notificacion> listarParaDestinos(Collection<String> codigosDestino, boolean soloNoLeidas) {
        return bandeja.listarParaDestinos(codigosDestino, soloNoLeidas);
    }

    @Override
    public Optional<Notificacion> buscarPorId(Long id) {
        return bandeja.buscarPorId(id);
    }

    @Override
    public void marcarLeida(Long id) {
        bandeja.marcarLeida(id);
    }

    @Override
    public Optional<Notificacion> buscarPorNumeroProveido(String numeroProveido) {
        return bandeja.buscarPorNumeroProveido(numeroProveido);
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
