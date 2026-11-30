package pe.gob.jnj.otigd.sgd.dominio.modelo;

import pe.gob.jnj.otigd.sgd.dominio.estado.IEstadoExpediente;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Entidad raíz del agregado Expediente. Delega las transiciones de ciclo de vida en IEstadoExpediente (Patrón State).
 */
public class Expediente {
    private final String identificador;
    private final String asunto;
    private final LocalDate fechaRegistro;
    private final UnidadSolicitante unidadSolicitante;
    private final TipoSolicitud tipoSolicitud;
    private Prioridad prioridad;
    private IEstadoExpediente estadoActual;
    private Usuario responsableActualUsuario;
    private Equipo responsableActualEquipo;
    private Plazo plazoVigente;
    private String motivoObservacion;
    private String resultadoAtencion;
    private final List<DocumentoAdjunto> adjuntos;
    private final List<Actuacion> actuaciones;
    private final List<Derivacion> derivaciones;
    private Long version;

    public Expediente(
            String identificador,
            String asunto,
            LocalDate fechaRegistro,
            UnidadSolicitante unidadSolicitante,
            TipoSolicitud tipoSolicitud,
            Prioridad prioridad,
            IEstadoExpediente estadoActual,
            Usuario responsableActualUsuario,
            Equipo responsableActualEquipo,
            Plazo plazoVigente,
            String motivoObservacion,
            String resultadoAtencion,
            List<DocumentoAdjunto> adjuntos,
            List<Actuacion> actuaciones,
            List<Derivacion> derivaciones) {
        this.identificador = identificador;
        this.asunto = asunto;
        this.fechaRegistro = fechaRegistro;
        this.unidadSolicitante = unidadSolicitante;
        this.tipoSolicitud = tipoSolicitud;
        this.prioridad = prioridad;
        this.estadoActual = estadoActual;
        this.responsableActualUsuario = responsableActualUsuario;
        this.responsableActualEquipo = responsableActualEquipo;
        this.plazoVigente = plazoVigente;
        this.motivoObservacion = motivoObservacion;
        this.resultadoAtencion = resultadoAtencion;
        this.adjuntos = new ArrayList<>(adjuntos != null ? adjuntos : List.of());
        this.actuaciones = new ArrayList<>(actuaciones != null ? actuaciones : List.of());
        this.derivaciones = new ArrayList<>(derivaciones != null ? derivaciones : List.of());
    }

    public Derivacion derivar(DatosProveido proveido, Plazo plazoCalculado, Usuario actor, String numeroProveido, LocalDateTime momento) {
        return estadoActual.derivar(this, proveido, plazoCalculado, actor, numeroProveido, momento);
    }

    public void observar(String motivo, Usuario actor, LocalDateTime momento) {
        estadoActual.observar(this, motivo, actor, momento);
    }

    public void resolver(String resultado, Usuario actor, LocalDateTime momento) {
        estadoActual.resolver(this, resultado, actor, momento);
    }

    public void subsanar(Usuario actor, LocalDateTime momento) {
        estadoActual.subsanar(this, actor, momento);
    }

    public void cambiarEstado(IEstadoExpediente nuevoEstado) {
        this.estadoActual = nuevoEstado;
    }

    public void asignarResponsable(Usuario usuario, Equipo equipo, Plazo plazo, Prioridad nuevaPrioridad) {
        this.responsableActualUsuario = usuario;
        this.responsableActualEquipo = equipo;
        this.plazoVigente = plazo;
        if (nuevaPrioridad != null) {
            this.prioridad = nuevaPrioridad;
        }
    }

    public void registrarDerivacion(Derivacion derivacion) {
        this.derivaciones.add(derivacion);
    }

    public Actuacion agregarActuacion(String descripcion, Usuario actor, LocalDateTime momento) {
        Actuacion act = new Actuacion(
                momento,
                descripcion,
                getNombreEstado(),
                actor != null ? actor.getNombreCompleto() : "Sistema"
        );
        this.actuaciones.add(act);
        return act;
    }

    public boolean esMismoResponsable(Usuario destinoUsuario, Equipo destinoEquipo) {
        if (destinoUsuario != null && responsableActualUsuario != null) {
            return destinoUsuario.getUsername().equalsIgnoreCase(responsableActualUsuario.getUsername());
        }
        if (destinoEquipo != null && responsableActualEquipo != null && responsableActualUsuario == null) {
            return destinoEquipo.getCodigo().equalsIgnoreCase(responsableActualEquipo.getCodigo());
        }
        return false;
    }

    public String getNombreResponsableActual() {
        if (responsableActualUsuario != null) {
            return responsableActualUsuario.getNombreCompleto() + " (" + responsableActualUsuario.getUsername() + ")";
        }
        if (responsableActualEquipo != null) {
            return "Equipo " + responsableActualEquipo.getNombreEquipo();
        }
        return "Sin asignar";
    }

    public String getNombreEstado() {
        return estadoActual.nombre();
    }

    public String getCodigoEstado() {
        return estadoActual.codigo();
    }

    public void setMotivoObservacion(String motivoObservacion) {
        this.motivoObservacion = motivoObservacion;
    }

    public void setResultadoAtencion(String resultadoAtencion) {
        this.resultadoAtencion = resultadoAtencion;
    }

    public String getIdentificador() { return identificador; }
    public String getAsunto() { return asunto; }
    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public UnidadSolicitante getUnidadSolicitante() { return unidadSolicitante; }
    public TipoSolicitud getTipoSolicitud() { return tipoSolicitud; }
    public Prioridad getPrioridad() { return prioridad; }
    public IEstadoExpediente getEstadoActual() { return estadoActual; }
    public Usuario getResponsableActualUsuario() { return responsableActualUsuario; }
    public Equipo getResponsableActualEquipo() { return responsableActualEquipo; }
    public Plazo getPlazoVigente() { return plazoVigente; }
    public String getMotivoObservacion() { return motivoObservacion; }
    public String getResultadoAtencion() { return resultadoAtencion; }
    public List<DocumentoAdjunto> getAdjuntos() { return Collections.unmodifiableList(adjuntos); }
    public List<Actuacion> getActuaciones() { return Collections.unmodifiableList(actuaciones); }
    public List<Derivacion> getDerivaciones() { return Collections.unmodifiableList(derivaciones); }

    /**
     * Versión de concurrencia optimista del agregado (null si aún no se ha persistido).
     */
    public Long getVersion() { return version; }

    public void asignarVersion(Long version) { this.version = version; }
}
