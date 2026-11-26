package pe.gob.jnj.otigd.sgd.dominio.eventos;

/**
 * Interfaz Observer para reaccionar ante la derivación de un expediente.
 */
public interface IObservadorDerivacion {
    void alDerivarExpediente(EventoExpedienteDerivado evento);
}
