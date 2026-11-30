package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RegistroAuditoriaJpaRepository extends JpaRepository<RegistroAuditoriaEntity, Long> {
    List<RegistroAuditoriaEntity> findTop50ByOrderByIdDesc();

    List<RegistroAuditoriaEntity> findByIdExpedienteOrderByIdDesc(String idExpediente);

    @Query("select r from RegistroAuditoriaEntity r "
            + "where (:accion is null or r.accion = :accion) "
            + "and (:usuario is null or r.usuario = :usuario) "
            + "order by r.id desc")
    Page<RegistroAuditoriaEntity> buscarPagina(@Param("accion") String accion,
                                               @Param("usuario") String usuario,
                                               Pageable pageable);
}
