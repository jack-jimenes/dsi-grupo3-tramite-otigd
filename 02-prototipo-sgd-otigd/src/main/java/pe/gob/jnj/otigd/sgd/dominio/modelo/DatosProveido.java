package pe.gob.jnj.otigd.sgd.dominio.modelo;

/**
 * Datos normalizados del proveído de derivación dentro del dominio (soporta destino Usuario o Equipo).
 */
public class DatosProveido {
    private final Usuario destinoUsuario;
    private final Equipo destinoEquipo;
    private final String tramite;
    private final Prioridad prioridad;
    private final String indicaciones;
    private final int plazoDias;
    private final boolean conformidadSimulada;

    public DatosProveido(
            Usuario destinoUsuario,
            Equipo destinoEquipo,
            String tramite,
            Prioridad prioridad,
            String indicaciones,
            int plazoDias,
            boolean conformidadSimulada) {
        this.destinoUsuario = destinoUsuario;
        this.destinoEquipo = destinoEquipo;
        this.tramite = tramite;
        this.prioridad = prioridad;
        this.indicaciones = indicaciones;
        this.plazoDias = plazoDias;
        this.conformidadSimulada = conformidadSimulada;
    }

    public Usuario getDestinoUsuario() {
        return destinoUsuario;
    }

    public Equipo getDestinoEquipo() {
        return destinoEquipo;
    }

    public String getTramite() {
        return tramite;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public String getIndicaciones() {
        return indicaciones;
    }

    public int getPlazoDias() {
        return plazoDias;
    }

    public boolean isConformidadSimulada() {
        return conformidadSimulada;
    }

    public String getCodigoDestino() {
        if (destinoUsuario != null) {
            return destinoUsuario.getUsername();
        }
        if (destinoEquipo != null) {
            return destinoEquipo.getCodigo();
        }
        return "";
    }

    public String getNombreDestino() {
        if (destinoUsuario != null) {
            return destinoUsuario.getNombreCompleto() + " (" + destinoUsuario.getUsername() + ")";
        }
        if (destinoEquipo != null) {
            return "Equipo " + destinoEquipo.getNombreEquipo() + " (" + destinoEquipo.getSiglas() + ")";
        }
        return "Sin destino";
    }
}
