package pe.gob.jnj.otigd.sgd.dominio.estado;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Interfaz del patrón State para el ciclo de vida del Expediente (RF08).
 */
public interface IEstadoExpediente {
    String codigo();

    String nombre();

    Derivacion derivar(Expediente exp, DatosProveido proveido, Plazo plazo, Usuario actor, String numeroProveido, LocalDateTime momento);

    void observar(Expediente exp, String motivo, Usuario actor, LocalDateTime momento);

    void resolver(Expediente exp, String resultado, Usuario actor, LocalDateTime momento);

    void subsanar(Expediente exp, Usuario actor, LocalDateTime momento);

    /**
     * Motivo por el que el estado no admite derivación (vacío si se puede derivar). Lo usan las vistas de consulta
     * para deshabilitar la acción sin intentar la transición.
     */
    Optional<String> motivoNoDerivable();
}
