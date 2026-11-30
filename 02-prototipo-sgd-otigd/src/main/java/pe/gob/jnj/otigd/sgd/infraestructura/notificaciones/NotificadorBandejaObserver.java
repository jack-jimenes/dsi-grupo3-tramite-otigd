package pe.gob.jnj.otigd.sgd.infraestructura.notificaciones;

import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.eventos.EventoExpedienteDerivado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.IObservadorDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

/**
 * Observador concreto (Patrón Observer) que dispara CU04 al recibir el evento de derivación (RF09, RNF06).
 */
@Component
public class NotificadorBandejaObserver implements IObservadorDerivacion {

    private final INotificador notificador;

    public NotificadorBandejaObserver(INotificador notificador) {
        this.notificador = notificador;
    }

    @Override
    public void alDerivarExpediente(EventoExpedienteDerivado evento) {
        Derivacion der = evento.getDerivacion();
        String idExp = evento.getExpediente().getIdentificador();

        Notificacion notificacion = new Notificacion(
                null,
                idExp,
                der.getOrigen(),
                der.getNombreDestino(),
                der.getCodigoDestino(),
                der.getPrioridad(),
                der.getPlazoAsignadoDias(),
                der.getFechaVencimiento(),
                "Se derivó el expediente " + idExp + " (" + der.getTramite()
                        + ") desde " + der.getOrigen()
                        + ". Plazo máximo: " + der.getPlazoAsignadoDias()
                        + " día(s) hábil(es) (vence " + der.getFechaVencimiento() + ").",
                evento.getFechaEvento(),
                false,
                "EN_PROCESO",
                0
        ).asociarProveido(der.getNumeroProveido());

        notificador.notificar(notificacion);
    }
}
