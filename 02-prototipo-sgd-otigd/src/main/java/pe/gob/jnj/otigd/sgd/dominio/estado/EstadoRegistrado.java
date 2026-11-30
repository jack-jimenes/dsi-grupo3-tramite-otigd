package pe.gob.jnj.otigd.sgd.dominio.estado;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDateTime;
import java.util.Optional;

public class EstadoRegistrado implements IEstadoExpediente {

    @Override
    public String codigo() {
        return "REGISTRADO";
    }

    @Override
    public String nombre() {
        return "Registrado";
    }

    @Override
    public Derivacion derivar(Expediente exp, DatosProveido proveido, Plazo plazo, Usuario actor, String numeroProveido, LocalDateTime momento) {
        Derivacion derivacion = new Derivacion(
                numeroProveido,
                momento,
                proveido.getTramite(),
                proveido.getIndicaciones(),
                proveido.getPlazoDias(),
                plazo.getFechaVencimiento(),
                actor.getNombreCompleto(),
                proveido.getDestinoUsuario(),
                proveido.getDestinoEquipo(),
                proveido.getPrioridad()
        );
        exp.asignarResponsable(proveido.getDestinoUsuario(), proveido.getDestinoEquipo(), plazo, proveido.getPrioridad());
        exp.registrarDerivacion(derivacion);
        exp.cambiarEstado(new EstadoEnTramite());
        exp.agregarActuacion(
                "Derivado (" + numeroProveido + ") hacia " + proveido.getNombreDestino()
                        + " con prioridad " + proveido.getPrioridad().name()
                        + " y plazo máximo " + plazo.getFechaVencimiento(),
                actor, momento
        );
        return derivacion;
    }

    @Override
    public void observar(Expediente exp, String motivo, Usuario actor, LocalDateTime momento) {
        if (motivo == null || motivo.isBlank()) {
            throw new TransicionEstadoInvalidaException("Debe registrar el motivo de la observación.");
        }
        exp.setMotivoObservacion(motivo.trim());
        exp.cambiarEstado(new EstadoObservado());
        exp.agregarActuacion("Observado en Mesa de Partes: " + motivo.trim(), actor, momento);
    }

    @Override
    public void resolver(Expediente exp, String resultado, Usuario actor, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("Un expediente en estado Registrado debe derivarse antes de resolverse.");
    }

    @Override
    public Optional<String> motivoNoDerivable() {
        return Optional.empty();
    }

    @Override
    public void subsanar(Expediente exp, Usuario actor, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("El expediente en estado Registrado no requiere subsanación.");
    }
}
