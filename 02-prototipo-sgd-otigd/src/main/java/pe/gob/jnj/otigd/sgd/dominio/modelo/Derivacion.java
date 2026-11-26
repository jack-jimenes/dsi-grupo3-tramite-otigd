package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Derivacion {
    private final String numeroProveido;
    private final LocalDateTime fechaEmision;
    private final String tramite;
    private final String indicaciones;
    private final int plazoAsignadoDias;
    private final LocalDate fechaVencimiento;
    private final String origen;
    private final Usuario destinatarioUsuario;
    private final Equipo destinatarioEquipo;
    private final Prioridad prioridad;

    public Derivacion(
            String numeroProveido,
            LocalDateTime fechaEmision,
            String tramite,
            String indicaciones,
            int plazoAsignadoDias,
            LocalDate fechaVencimiento,
            String origen,
            Usuario destinatarioUsuario,
            Equipo destinatarioEquipo,
            Prioridad prioridad) {
        this.numeroProveido = numeroProveido;
        this.fechaEmision = fechaEmision;
        this.tramite = tramite;
        this.indicaciones = indicaciones;
        this.plazoAsignadoDias = plazoAsignadoDias;
        this.fechaVencimiento = fechaVencimiento;
        this.origen = origen;
        this.destinatarioUsuario = destinatarioUsuario;
        this.destinatarioEquipo = destinatarioEquipo;
        this.prioridad = prioridad;
    }

    public String getCodigoDestino() {
        if (destinatarioUsuario != null) {
            return destinatarioUsuario.getUsername();
        }
        if (destinatarioEquipo != null) {
            return destinatarioEquipo.getCodigo();
        }
        return "";
    }

    public String getNombreDestino() {
        if (destinatarioUsuario != null) {
            return destinatarioUsuario.getNombreCompleto();
        }
        if (destinatarioEquipo != null) {
            return "Equipo " + destinatarioEquipo.getNombreEquipo();
        }
        return "";
    }

    public String getNumeroProveido() {
        return numeroProveido;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public String getTramite() {
        return tramite;
    }

    public String getIndicaciones() {
        return indicaciones;
    }

    public int getPlazoAsignadoDias() {
        return plazoAsignadoDias;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public String getOrigen() {
        return origen;
    }

    public Usuario getDestinatarioUsuario() {
        return destinatarioUsuario;
    }

    public Equipo getDestinatarioEquipo() {
        return destinatarioEquipo;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }
}
