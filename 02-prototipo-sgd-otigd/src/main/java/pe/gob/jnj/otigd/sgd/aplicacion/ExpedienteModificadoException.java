package pe.gob.jnj.otigd.sgd.aplicacion;

/**
 * La versión del expediente enviada por el cliente ya no es la vigente (HTTP 409).
 */
public class ExpedienteModificadoException extends RuntimeException {
    public static final String MENSAJE = "El expediente fue modificado por otro usuario; recargue y vuelva a intentar.";

    public ExpedienteModificadoException() {
        super(MENSAJE);
    }
}
