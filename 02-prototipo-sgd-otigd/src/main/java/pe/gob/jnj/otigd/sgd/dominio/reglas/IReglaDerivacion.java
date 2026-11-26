package pe.gob.jnj.otigd.sgd.dominio.reglas;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;

import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Interfaz Strategy para reglas configurables de validación y cálculo de plazos de derivación (RF03, RF06, RNF11).
 */
public interface IReglaDerivacion {

    String getNombreEstrategia();

    boolean aplica(Expediente exp, DatosProveido proveido);

    void validar(Expediente exp, DatosProveido proveido);

    int calcularPlazoMaximoDias(Expediente exp, DatosProveido proveido);

    default LocalDate calcularFechaVencimiento(LocalDate fechaBase, int diasHabiles) {
        LocalDate fecha = fechaBase;
        int restantes = Math.max(0, diasHabiles);
        while (restantes > 0) {
            fecha = fecha.plusDays(1);
            DayOfWeek dia = fecha.getDayOfWeek();
            if (dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY) {
                restantes--;
            }
        }
        return fecha;
    }

    default void validarComun(Expediente exp, DatosProveido proveido, int plazoMaximoDias) {
        if (proveido == null) {
            throw new ReglaDerivacionException("Los datos del proveído son obligatorios.");
        }
        if (proveido.getDestinoUsuario() == null && proveido.getDestinoEquipo() == null) {
            throw new ReglaDerivacionException("Debe especificar un usuario o equipo destinatario.");
        }
        if (proveido.getTramite() == null || proveido.getTramite().isBlank()) {
            throw new ReglaDerivacionException("El tipo de trámite del proveído es obligatorio.");
        }
        if (proveido.getIndicaciones() == null || proveido.getIndicaciones().isBlank()) {
            throw new ReglaDerivacionException("Las indicaciones del proveído son obligatorias.");
        }
        if (!proveido.isConformidadSimulada()) {
            throw new ReglaDerivacionException("Debe confirmar la conformidad del proveído antes de derivar.");
        }
        if (exp.esMismoResponsable(proveido.getDestinoUsuario(), proveido.getDestinoEquipo())) {
            throw new ReglaDerivacionException("El destino no puede coincidir con el responsable actual del expediente.");
        }
        if (proveido.getPlazoDias() < 0) {
            throw new ReglaDerivacionException("El plazo en días hábiles no puede ser negativo.");
        }
        if (proveido.getPlazoDias() > plazoMaximoDias) {
            throw new ReglaDerivacionException(
                    "El plazo solicitado (" + proveido.getPlazoDias() + " días) supera el máximo permitido ("
                            + plazoMaximoDias + " días hábiles) según la regla " + getNombreEstrategia() + "."
            );
        }
    }
}
