package pe.gob.jnj.otigd.sgd.dominio.reglas;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;

import java.util.List;

/**
 * Contexto del patrón Strategy: selecciona dinámicamente la estrategia de derivación aplicable sin modificar DerivacionService (OCP).
 */
public class SelectorEstrategiaDerivacion {
    private final List<IReglaDerivacion> estrategias;

    public SelectorEstrategiaDerivacion(List<IReglaDerivacion> estrategias) {
        this.estrategias = List.copyOf(estrategias);
    }

    public IReglaDerivacion seleccionar(Expediente exp, DatosProveido proveido) {
        return estrategias.stream()
                .filter(e -> e.aplica(exp, proveido))
                .findFirst()
                .orElseThrow(() -> new ReglaDerivacionException("No existe una estrategia de derivación aplicable al expediente."));
    }
}
