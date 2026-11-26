package pe.gob.jnj.otigd.sgd.dominio.eventos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDateTime;

/**
 * Evento de dominio publicado al concretarse una derivación (Patrón Observer).
 */
public class EventoExpedienteDerivado {
    private final Expediente expediente;
    private final Derivacion derivacion;
    private final Usuario actor;
    private final String direccionRed;
    private final LocalDateTime fechaEvento;

    public EventoExpedienteDerivado(
            Expediente expediente,
            Derivacion derivacion,
            Usuario actor,
            String direccionRed,
            LocalDateTime fechaEvento) {
        this.expediente = expediente;
        this.derivacion = derivacion;
        this.actor = actor;
        this.direccionRed = direccionRed;
        this.fechaEvento = fechaEvento;
    }

    public Expediente getExpediente() { return expediente; }
    public Derivacion getDerivacion() { return derivacion; }
    public Usuario getActor() { return actor; }
    public String getDireccionRed() { return direccionRed; }
    public LocalDateTime getFechaEvento() { return fechaEvento; }
}
