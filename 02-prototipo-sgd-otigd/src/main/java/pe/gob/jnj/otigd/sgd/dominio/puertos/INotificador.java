package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface INotificador {
    CompletableFuture<Notificacion> notificar(Notificacion notificacion);

    List<Notificacion> listarBandeja(String codigoDestino);

    List<Notificacion> listarTodas();

    List<Notificacion> obtenerColaReintentos();

    void setSimularFallo(boolean simularFallo);

    boolean isSimularFallo();
}
