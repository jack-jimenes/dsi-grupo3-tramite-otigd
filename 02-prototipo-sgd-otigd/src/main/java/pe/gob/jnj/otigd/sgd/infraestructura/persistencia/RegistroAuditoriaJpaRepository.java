package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroAuditoriaJpaRepository extends JpaRepository<RegistroAuditoriaEntity, Long> {
    List<RegistroAuditoriaEntity> findTop50ByOrderByIdDesc();

    List<RegistroAuditoriaEntity> findByIdExpedienteOrderByIdDesc(String idExpediente);
}
