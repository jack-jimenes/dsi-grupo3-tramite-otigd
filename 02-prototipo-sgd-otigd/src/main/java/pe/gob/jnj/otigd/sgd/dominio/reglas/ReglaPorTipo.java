package pe.gob.jnj.otigd.sgd.dominio.reglas;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;

/**
 * Estrategia especializada por tipo de solicitud (p. ej. Seguridad de la Información: tope de plazo y competencia técnica).
 */
public class ReglaPorTipo implements IReglaDerivacion {

    private final CalendarioLaboral calendario;

    public ReglaPorTipo() {
        this(CalendarioLaboral.sinFeriados());
    }

    public ReglaPorTipo(CalendarioLaboral calendario) {
        this.calendario = calendario;
    }

    @Override
    public CalendarioLaboral getCalendarioLaboral() {
        return calendario;
    }

    @Override
    public String getNombreEstrategia() {
        return "ReglaPorTipo";
    }

    @Override
    public boolean aplica(Expediente exp, DatosProveido proveido) {
        return exp.getTipoSolicitud() != null
                && "SEGURIDAD_INFO".equalsIgnoreCase(exp.getTipoSolicitud().getCodigo());
    }

    @Override
    public int calcularPlazoMaximoDias(Expediente exp, DatosProveido proveido) {
        int porPrioridad = proveido.getPrioridad().getPlazoMaximoDias();
        int porTipo = exp.getTipoSolicitud().getPlazoBaseDias();
        return Math.min(porPrioridad, porTipo);
    }

    @Override
    public void validar(Expediente exp, DatosProveido proveido) {
        if (proveido == null || proveido.getPrioridad() == null) {
            throw new ReglaDerivacionException("La prioridad del proveído es obligatoria.");
        }
        int maximo = calcularPlazoMaximoDias(exp, proveido);
        validarComun(exp, proveido, maximo);

        boolean destinoEsInfraSeg = (proveido.getDestinoEquipo() != null
                && "INFRA_SEG".equalsIgnoreCase(proveido.getDestinoEquipo().getCodigo()))
                || (proveido.getDestinoUsuario() != null
                && ((proveido.getDestinoUsuario().getEquipo() != null
                && "INFRA_SEG".equalsIgnoreCase(proveido.getDestinoUsuario().getEquipo().getCodigo()))
                || proveido.getDestinoUsuario().getRol() == Rol.JEFATURA_OTIGD));

        if (!destinoEsInfraSeg) {
            throw new ReglaDerivacionException(
                    "Los expedientes de Seguridad de la Información deben derivarse al equipo de Infraestructura y Seguridad de la Información, a uno de sus integrantes o a Jefatura OTIGD."
            );
        }
    }
}
