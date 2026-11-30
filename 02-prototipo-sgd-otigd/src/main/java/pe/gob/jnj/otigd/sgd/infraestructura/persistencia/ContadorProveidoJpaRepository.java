package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContadorProveidoJpaRepository extends JpaRepository<ContadorProveidoEntity, Integer> {

    /**
     * Crea el contador del año si no existe. ON CONFLICT DO NOTHING es válido en PostgreSQL 15 y en H2 (MODE=PostgreSQL).
     */
    @Modifying
    @Query(value = "INSERT INTO contador_proveido (anio, ultimo_numero) VALUES (:anio, 0) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int asegurarContador(@Param("anio") int anio);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContadorProveidoEntity c where c.anio = :anio")
    Optional<ContadorProveidoEntity> bloquearPorAnio(@Param("anio") int anio);
}
