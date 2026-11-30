package pe.gob.jnj.otigd.sgd.dominio.eventos;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Sujeto concreto del patrón Observer. Cada observador se ejecuta aislado: si uno falla, el fallo queda
 * registrado en el evento y los demás observadores igual reciben la notificación (B7).
 */
public class PublicadorEventosDerivacion implements ISujetoDerivacion {
    private static final System.Logger LOG = System.getLogger(PublicadorEventosDerivacion.class.getName());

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
            String nombre = nombreDe(observador);
            try {
                observador.alDerivarExpediente(evento);
                evento.registrarEjecucion(nombre);
            } catch (RuntimeException ex) {
                evento.registrarFallo(nombre, ex);
                LOG.log(System.Logger.Level.WARNING, "El observador " + nombre + " falló al procesar la derivación", ex);
            }
        }
    }

    public int cantidadObservadores() {
        return observadores.size();
    }

    private static String nombreDe(IObservadorDerivacion observador) {
        String simple = observador.getClass().getSimpleName();
        return simple.isEmpty() || simple.contains("$$") ? observador.getClass().getName() : simple;
    }
}
