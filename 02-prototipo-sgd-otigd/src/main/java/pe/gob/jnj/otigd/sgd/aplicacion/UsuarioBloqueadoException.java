package pe.gob.jnj.otigd.sgd.aplicacion;

/**
 * El usuario superó el máximo de intentos fallidos y está bloqueado temporalmente (HTTP 423).
 */
public class UsuarioBloqueadoException extends RuntimeException {
    private final long segundosRestantes;

    public UsuarioBloqueadoException(long segundosRestantes) {
        super("Usuario bloqueado temporalmente por intentos fallidos. Intente nuevamente en "
                + segundosRestantes + " segundos.");
        this.segundosRestantes = segundosRestantes;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
