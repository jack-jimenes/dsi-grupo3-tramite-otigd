package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Notificación interna emitida por CU04 al derivar un expediente (RF09: id, origen, destino, prioridad, plazo).
 */
public class Notificacion {
    private Long id;
    private final String idExpediente;
    private final String origen;
    private final String destino;
    private final String codigoDestino;
    private final Prioridad prioridad;
    private final int plazoDias;
    private final LocalDate fechaVencimiento;
    private final String mensaje;
    private final LocalDateTime fechaEmision;
    private boolean leido;
    private String estadoEntrega;
    private int intentos;
    private String numeroProveido;

    public Notificacion(
            Long id,
            String idExpediente,
            String origen,
            String destino,
            String codigoDestino,
            Prioridad prioridad,
            int plazoDias,
            LocalDate fechaVencimiento,
            String mensaje,
            LocalDateTime fechaEmision,
            boolean leido,
            String estadoEntrega,
            int intentos) {
        this.id = id;
        this.idExpediente = idExpediente;
        this.origen = origen;
        this.destino = destino;
        this.codigoDestino = codigoDestino;
        this.prioridad = prioridad;
        this.plazoDias = plazoDias;
        this.fechaVencimiento = fechaVencimiento;
        this.mensaje = mensaje;
        this.fechaEmision = fechaEmision;
        this.leido = leido;
        this.estadoEntrega = estadoEntrega;
        this.intentos = intentos;
    }

    /**
     * Vincula la notificación con el proveído que la originó (consulta de estado de entrega por número de proveído).
     */
    public Notificacion asociarProveido(String numeroProveido) {
        this.numeroProveido = numeroProveido;
        return this;
    }

    public String getNumeroProveido() {
        return numeroProveido;
    }

    public void marcarLeida() {
        this.leido = true;
    }

    public void registrarEntrega(int intentosUsados) {
        this.intentos = intentosUsados;
        this.estadoEntrega = "ENTREGADA";
    }

    public void registrarPendienteReintento(int intentosUsados) {
        this.intentos = intentosUsados;
        this.estadoEntrega = "PENDIENTE_REINTENTO";
    }

    public void registrarFallo(int intentosUsados) {
        this.intentos = intentosUsados;
        this.estadoEntrega = "FALLIDA_EN_COLA";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdExpediente() {
        return idExpediente;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public String getCodigoDestino() {
        return codigoDestino;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public int getPlazoDias() {
        return plazoDias;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public String getMensaje() {
        return mensaje;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public boolean isLeido() {
        return leido;
    }

    public String getEstadoEntrega() {
        return estadoEntrega;
    }

    public int getIntentos() {
        return intentos;
    }
}
