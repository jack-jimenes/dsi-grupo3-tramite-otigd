package pe.gob.jnj.otigd.sgd.infraestructura.auditoria;

import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.eventos.EventoExpedienteDerivado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.IObservadorDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;

/**
 * Observador concreto (Patrón Observer) encargado de registrar en la bitácora cada derivación realizada (RNF02).
 */
@Component
public class BitacoraAuditoriaObserver implements IObservadorDerivacion {

    private final IBitacora bitacora;

    public BitacoraAuditoriaObserver(IBitacora bitacora) {
        this.bitacora = bitacora;
    }

    @Override
    public void alDerivarExpediente(EventoExpedienteDerivado evento) {
        Derivacion der = evento.getDerivacion();
        bitacora.registrar(new RegistroAuditoria(
                null,
                evento.getActor().getUsername(),
                evento.getFechaEvento(),
                evento.getDireccionRed(),
                "DERIVACION_EXITOSA",
                evento.getExpediente().getIdentificador(),
                "Proveído " + der.getNumeroProveido() + " hacia " + der.getNombreDestino()
                        + " | Prioridad: " + der.getPrioridad().name()
                        + " | Vence: " + der.getFechaVencimiento()
        ));
    }
}
