package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, String> {
}
