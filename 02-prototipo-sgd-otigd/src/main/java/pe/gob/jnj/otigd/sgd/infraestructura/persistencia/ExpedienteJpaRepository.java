package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExpedienteJpaRepository extends JpaRepository<ExpedienteEntity, String> {

    @Query("select d.expediente.identificador from DerivacionEntity d where d.numeroProveido = :numero")
    Optional<String> idExpedientePorProveido(@Param("numero") String numeroProveido);
}
