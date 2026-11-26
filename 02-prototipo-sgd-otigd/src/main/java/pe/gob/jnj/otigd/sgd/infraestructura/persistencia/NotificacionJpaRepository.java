package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionJpaRepository extends JpaRepository<NotificacionEntity, Long> {
    List<NotificacionEntity> findByCodigoDestinoOrderByIdDesc(String codigoDestino);

    List<NotificacionEntity> findAllByOrderByIdDesc();
}
