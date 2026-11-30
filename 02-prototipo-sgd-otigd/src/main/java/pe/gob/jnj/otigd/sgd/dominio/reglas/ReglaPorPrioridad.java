package pe.gob.jnj.otigd.sgd.dominio.reglas;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;

/**
 * Estrategia estándar según la prioridad normativa de la Directiva de Gestión Documental JNJ (Res. 166-2026-DG-JNJ).
 */
public class ReglaPorPrioridad implements IReglaDerivacion {

    private final CalendarioLaboral calendario;

    public ReglaPorPrioridad() {
        this(CalendarioLaboral.sinFeriados());
    }

    public ReglaPorPrioridad(CalendarioLaboral calendario) {
        this.calendario = calendario;
    }

    @Override
    public CalendarioLaboral getCalendarioLaboral() {
        return calendario;
    }

    @Override
    public String getNombreEstrategia() {
        return "ReglaPorPrioridad";
    }

    @Override
    public boolean aplica(Expediente exp, DatosProveido proveido) {
        return exp.getTipoSolicitud() == null
                || !"SEGURIDAD_INFO".equalsIgnoreCase(exp.getTipoSolicitud().getCodigo());
    }

    @Override
    public int calcularPlazoMaximoDias(Expediente exp, DatosProveido proveido) {
        return proveido.getPrioridad().getPlazoMaximoDias();
    }

    @Override
    public void validar(Expediente exp, DatosProveido proveido) {
        if (proveido == null || proveido.getPrioridad() == null) {
            throw new ReglaDerivacionException("La prioridad del proveído es obligatoria.");
        }
        int maximo = calcularPlazoMaximoDias(exp, proveido);
        validarComun(exp, proveido, maximo);
    }
}
