package pe.gob.jnj.otigd.sgd.dominio.estado;

import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDateTime;
import java.util.Optional;

public class EstadoResuelto implements IEstadoExpediente {

    @Override
    public String codigo() {
        return "RESUELTO";
    }

    @Override
    public String nombre() {
        return "Resuelto";
    }

    @Override
    public Derivacion derivar(Expediente exp, DatosProveido proveido, Plazo plazo, Usuario actor, String numeroProveido, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("El expediente " + exp.getIdentificador() + " ya se encuentra Resuelto y no admite nuevas derivaciones.");
    }

    @Override
    public void observar(Expediente exp, String motivo, Usuario actor, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("Un expediente Resuelto no puede pasar a Observado.");
    }

    @Override
    public void resolver(Expediente exp, String resultado, Usuario actor, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("El expediente ya se encuentra Resuelto.");
    }

    @Override
    public Optional<String> motivoNoDerivable() {
        return Optional.of("El expediente ya fue resuelto y no admite nuevas derivaciones.");
    }

    @Override
    public void subsanar(Expediente exp, Usuario actor, LocalDateTime momento) {
        throw new TransicionEstadoInvalidaException("Un expediente Resuelto no puede subsanarse.");
    }
}
