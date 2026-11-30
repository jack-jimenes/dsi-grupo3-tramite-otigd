package pe.gob.jnj.otigd.sgd.infraestructura.notificaciones;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.infraestructura.persistencia.NotificacionEntity;
import pe.gob.jnj.otigd.sgd.infraestructura.persistencia.NotificacionJpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Bandeja receptora de notificaciones internas del destinatario (RF09).
 */
@Component
public class BandejaDestinatario {

    private final NotificacionJpaRepository jpa;

    public BandejaDestinatario(NotificacionJpaRepository jpa) {
        this.jpa = jpa;
    }

    /**
     * Persiste la notificación. Si ya tiene id (reproceso de la cola), actualiza la misma fila en lugar de duplicarla.
     */
    public Notificacion recibir(Notificacion notif) {
        NotificacionEntity entity = notif.getId() != null
                ? jpa.findById(notif.getId()).orElseGet(NotificacionEntity::new)
                : new NotificacionEntity();
        entity.setIdExpediente(notif.getIdExpediente());
        entity.setOrigen(notif.getOrigen());
        entity.setDestino(notif.getDestino());
        entity.setCodigoDestino(notif.getCodigoDestino());
        entity.setNumeroProveido(notif.getNumeroProveido());
        entity.setPrioridad(notif.getPrioridad());
        entity.setPlazoDias(notif.getPlazoDias());
        entity.setFechaVencimiento(notif.getFechaVencimiento());
        entity.setMensaje(notif.getMensaje());
        entity.setFechaEmision(notif.getFechaEmision());
        entity.setLeido(notif.isLeido());
        entity.setEstadoEntrega(notif.getEstadoEntrega());
        entity.setIntentos(notif.getIntentos());

        NotificacionEntity saved = jpa.saveAndFlush(entity);
        notif.setId(saved.getId());
        return notif;
    }

    public List<Notificacion> listarPorDestino(String codigoDestino) {
        return jpa.findByCodigoDestinoOrderByIdDesc(codigoDestino).stream().map(this::toDomain).toList();
    }

    public Optional<Notificacion> buscarPorNumeroProveido(String numeroProveido) {
        return jpa.findFirstByNumeroProveidoOrderByIdDesc(numeroProveido).map(this::toDomain);
    }

    public List<Notificacion> listarParaDestinos(Collection<String> codigosDestino, boolean soloNoLeidas) {
        List<NotificacionEntity> filas = soloNoLeidas
                ? jpa.findByCodigoDestinoInAndLeidoFalseOrderByIdDesc(codigosDestino)
                : jpa.findByCodigoDestinoInOrderByIdDesc(codigosDestino);
        return filas.stream().map(this::toDomain).toList();
    }

    public Optional<Notificacion> buscarPorId(Long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Transactional
    public void marcarLeida(Long id) {
        jpa.findById(id).ifPresent(e -> e.setLeido(true));
    }

    public List<Notificacion> listarTodas() {
        return jpa.findAllByOrderByIdDesc().stream().map(this::toDomain).toList();
    }

    private Notificacion toDomain(NotificacionEntity e) {
        return new Notificacion(
                e.getId(),
                e.getIdExpediente(),
                e.getOrigen(),
                e.getDestino(),
                e.getCodigoDestino(),
                e.getPrioridad(),
                e.getPlazoDias(),
                e.getFechaVencimiento(),
                e.getMensaje(),
                e.getFechaEmision(),
                e.isLeido(),
                e.getEstadoEntrega(),
                e.getIntentos()
        ).asociarProveido(e.getNumeroProveido());
    }
}
