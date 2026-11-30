package pe.gob.jnj.otigd.sgd.dominio.eventos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Evento de dominio publicado al concretarse una derivación (Patrón Observer).
 * Acumula qué observadores se ejecutaron y cuáles fallaron, para la trazabilidad de la respuesta y la bitácora.
 */
public class EventoExpedienteDerivado {
    private final Expediente expediente;
    private final Derivacion derivacion;
    private final Usuario actor;
    private final String direccionRed;
    private final LocalDateTime fechaEvento;
    private final List<String> observadoresEjecutados = new CopyOnWriteArrayList<>();
    private final Map<String, String> observadoresFallidos = Collections.synchronizedMap(new LinkedHashMap<>());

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

    void registrarEjecucion(String observador) {
        observadoresEjecutados.add(observador);
    }

    void registrarFallo(String observador, RuntimeException causa) {
        observadoresFallidos.put(observador, causa.getClass().getSimpleName()
                + (causa.getMessage() != null ? ": " + causa.getMessage() : ""));
    }

    public Expediente getExpediente() { return expediente; }
    public Derivacion getDerivacion() { return derivacion; }
    public Usuario getActor() { return actor; }
    public String getDireccionRed() { return direccionRed; }
    public LocalDateTime getFechaEvento() { return fechaEvento; }

    public List<String> getObservadoresEjecutados() {
        return List.copyOf(observadoresEjecutados);
    }

    public Map<String, String> getObservadoresFallidos() {
        synchronized (observadoresFallidos) {
            return Map.copyOf(observadoresFallidos);
        }
    }
}
