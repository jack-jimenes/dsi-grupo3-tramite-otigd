package pe.gob.jnj.otigd.sgd.dominio.estado;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

/**
 * Interfaz del patrón State para el ciclo de vida del Expediente (RF08).
 */
public interface IEstadoExpediente {
    String codigo();

    String nombre();

    Derivacion derivar(Expediente exp, DatosProveido proveido, Plazo plazo, Usuario actor, String numeroProveido);

    void observar(Expediente exp, String motivo, Usuario actor);

    void resolver(Expediente exp, String resultado, Usuario actor);

    void subsanar(Expediente exp, Usuario actor);
}
