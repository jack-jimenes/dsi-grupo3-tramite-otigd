package pe.gob.jnj.otigd.sgd.dominio.eventos;

/**
 * Interfaz Subject del patrón Observer.
 */
public interface ISujetoDerivacion {
    void suscribir(IObservadorDerivacion observador);

    void desuscribir(IObservadorDerivacion observador);

    void notificarObservadores(EventoExpedienteDerivado evento);
}
