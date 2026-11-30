package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface NotificacionJpaRepository extends JpaRepository<NotificacionEntity, Long> {
    List<NotificacionEntity> findByCodigoDestinoOrderByIdDesc(String codigoDestino);

    List<NotificacionEntity> findAllByOrderByIdDesc();

    Optional<NotificacionEntity> findFirstByNumeroProveidoOrderByIdDesc(String numeroProveido);

    List<NotificacionEntity> findByCodigoDestinoInOrderByIdDesc(Collection<String> codigosDestino);

    List<NotificacionEntity> findByCodigoDestinoInAndLeidoFalseOrderByIdDesc(Collection<String> codigosDestino);
}
