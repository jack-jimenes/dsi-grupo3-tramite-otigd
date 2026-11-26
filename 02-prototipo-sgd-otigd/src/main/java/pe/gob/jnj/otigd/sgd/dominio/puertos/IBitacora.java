package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;

import java.util.List;

public interface IBitacora {
    RegistroAuditoria registrar(RegistroAuditoria registro);

    List<RegistroAuditoria> listarRecientes();

    List<RegistroAuditoria> listarPorExpediente(String idExpediente);
}
