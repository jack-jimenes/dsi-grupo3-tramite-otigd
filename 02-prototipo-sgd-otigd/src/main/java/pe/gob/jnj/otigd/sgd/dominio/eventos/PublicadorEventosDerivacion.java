package pe.gob.jnj.otigd.sgd.dominio.eventos;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Sujeto concreto del patrón Observer. Aísla fallos de observadores secundarios para garantizar la atomicidad de la derivación.
 */
public class PublicadorEventosDerivacion implements ISujetoDerivacion {
    private final List<IObservadorDerivacion> observadores = new CopyOnWriteArrayList<>();

    @Override
    public void suscribir(IObservadorDerivacion observador) {
        if (observador != null && !observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    @Override
    public void desuscribir(IObservadorDerivacion observador) {
        observadores.remove(observador);
    }

    @Override
    public void notificarObservadores(EventoExpedienteDerivado evento) {
        for (IObservadorDerivacion observador : observadores) {
            observador.alDerivarExpediente(evento);
        }
    }

    public int cantidadObservadores() {
        return observadores.size();
    }
}
