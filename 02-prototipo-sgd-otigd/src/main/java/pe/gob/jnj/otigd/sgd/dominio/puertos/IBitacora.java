package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;

import java.util.List;

public interface IBitacora {
    RegistroAuditoria registrar(RegistroAuditoria registro);

    List<RegistroAuditoria> listarRecientes();

    List<RegistroAuditoria> listarPorExpediente(String idExpediente);

    /**
     * Consulta paginada para Jefatura OTIGD; accion y usuario son filtros opcionales (null = sin filtro).
     */
    Pagina<RegistroAuditoria> listarPagina(int pagina, int tamano, String accion, String usuario);
}
