package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDateTime;

public class Actuacion {
    private final LocalDateTime fechaHora;
    private final String descripcionAccion;
    private final String estadoResultante;
    private final String usuarioResponsable;

    public Actuacion(LocalDateTime fechaHora, String descripcionAccion, String estadoResultante, String usuarioResponsable) {
        this.fechaHora = fechaHora;
        this.descripcionAccion = descripcionAccion;
        this.estadoResultante = estadoResultante;
        this.usuarioResponsable = usuarioResponsable;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getDescripcionAccion() {
        return descripcionAccion;
    }

    public String getEstadoResultante() {
        return estadoResultante;
    }

    public String getUsuarioResponsable() {
        return usuarioResponsable;
    }
}
