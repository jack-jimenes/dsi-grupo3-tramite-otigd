package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDateTime;

/**
 * Entrada inmutable de bitácora de auditoría (RNF02).
 */
public class RegistroAuditoria {
    private final Long id;
    private final String usuario;
    private final LocalDateTime fechaHora;
    private final String direccionRed;
    private final String accion;
    private final String idExpediente;
    private final String detalle;

    public RegistroAuditoria(
            Long id,
            String usuario,
            LocalDateTime fechaHora,
            String direccionRed,
            String accion,
            String idExpediente,
            String detalle) {
        this.id = id;
        this.usuario = usuario;
        this.fechaHora = fechaHora;
        this.direccionRed = direccionRed;
        this.accion = accion;
        this.idExpediente = idExpediente;
        this.detalle = detalle;
    }

    public Long getId() {
        return id;
    }

    public String getUsuario() {
        return usuario;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getDireccionRed() {
        return direccionRed;
    }

    public String getAccion() {
        return accion;
    }

    public String getIdExpediente() {
        return idExpediente;
    }

    public String getDetalle() {
        return detalle;
    }
}
