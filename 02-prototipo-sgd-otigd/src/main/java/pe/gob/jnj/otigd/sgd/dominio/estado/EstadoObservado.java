package pe.gob.jnj.otigd.sgd.dominio.estado;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

public class EstadoObservado implements IEstadoExpediente {

    @Override
    public String codigo() {
        return "OBSERVADO";
    }

    @Override
    public String nombre() {
        return "Observado";
    }

    @Override
    public Derivacion derivar(Expediente exp, DatosProveido proveido, Plazo plazo, Usuario actor, String numeroProveido) {
        throw new TransicionEstadoInvalidaException("El expediente " + exp.getIdentificador() + " está en estado Observado y no puede derivarse hasta ser subsanado.");
    }

    @Override
    public void observar(Expediente exp, String motivo, Usuario actor) {
        throw new TransicionEstadoInvalidaException("El expediente ya se encuentra en estado Observado.");
    }

    @Override
    public void resolver(Expediente exp, String resultado, Usuario actor) {
        throw new TransicionEstadoInvalidaException("Un expediente Observado no puede resolverse sin subsanación previa.");
    }

    @Override
    public void subsanar(Expediente exp, Usuario actor) {
        exp.cambiarEstado(new EstadoRegistrado());
        exp.agregarActuacion("Observación subsanada por unidad solicitante; disponible para derivación.", actor);
    }
}
