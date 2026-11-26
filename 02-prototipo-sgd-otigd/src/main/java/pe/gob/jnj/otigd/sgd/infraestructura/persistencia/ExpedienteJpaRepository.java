package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExpedienteJpaRepository extends JpaRepository<ExpedienteEntity, String> {
    @Query("select count(d) from DerivacionEntity d")
    long contarDerivacionesTotales();
}
