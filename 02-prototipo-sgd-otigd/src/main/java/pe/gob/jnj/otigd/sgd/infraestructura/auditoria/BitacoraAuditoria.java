package pe.gob.jnj.otigd.sgd.infraestructura.auditoria;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.infraestructura.persistencia.RegistroAuditoriaEntity;
import pe.gob.jnj.otigd.sgd.infraestructura.persistencia.RegistroAuditoriaJpaRepository;

import java.util.List;

/**
 * Implementación inalterable (append-only) de la bitácora de auditoría (RNF02).
 */
@Component
public class BitacoraAuditoria implements IBitacora {

    private final RegistroAuditoriaJpaRepository jpa;

    public BitacoraAuditoria(RegistroAuditoriaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public RegistroAuditoria registrar(RegistroAuditoria registro) {
        RegistroAuditoriaEntity entity = new RegistroAuditoriaEntity(
                registro.getUsuario(),
                registro.getFechaHora(),
                registro.getDireccionRed(),
                registro.getAccion(),
                registro.getIdExpediente(),
                registro.getDetalle()
        );
        RegistroAuditoriaEntity saved = jpa.save(entity);
        return toDomain(saved);
    }

    @Override
    public List<RegistroAuditoria> listarRecientes() {
        return jpa.findTop50ByOrderByIdDesc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<RegistroAuditoria> listarPorExpediente(String idExpediente) {
        return jpa.findByIdExpedienteOrderByIdDesc(idExpediente).stream().map(this::toDomain).toList();
    }

    private RegistroAuditoria toDomain(RegistroAuditoriaEntity e) {
        return new RegistroAuditoria(
                e.getId(),
                e.getUsuario(),
                e.getFechaHora(),
                e.getDireccionRed(),
                e.getAccion(),
                e.getIdExpediente(),
                e.getDetalle()
        );
    }
}
