package pe.gob.jnj.otigd.sgd.aplicacion;

import org.springframework.stereotype.Service;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IPlataformaEstadoStub;

import java.util.List;
import java.util.Map;

/**
 * Servicio de lectura para soportar la verificación end-to-end de CU03 (bandeja, historial y bitácora).
 */
@Service
public class ConsultaService {

    private final IExpedienteRepository repositorio;
    private final INotificador notificador;
    private final IBitacora bitacora;
    private final IPlataformaEstadoStub plataformaStub;

    public ConsultaService(
            IExpedienteRepository repositorio,
            INotificador notificador,
            IBitacora bitacora,
            IPlataformaEstadoStub plataformaStub) {
        this.repositorio = repositorio;
        this.notificador = notificador;
        this.bitacora = bitacora;
        this.plataformaStub = plataformaStub;
    }

    public List<Expediente> listarExpedientes() {
        return repositorio.listarTodos();
    }

    public Expediente obtenerExpediente(String id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new ExpedienteNoEncontradoException("Expediente no encontrado: " + id));
    }

    public List<Usuario> listarUsuarios() {
        return repositorio.listarUsuarios();
    }

    public List<Equipo> listarEquipos() {
        return repositorio.listarEquipos();
    }

    public List<Notificacion> listarBandeja(String codigoDestino) {
        if ("TODOS".equalsIgnoreCase(codigoDestino)) {
            return notificador.listarTodas();
        }
        return notificador.listarBandeja(codigoDestino);
    }

    public List<Notificacion> listarColaReintentos() {
        return notificador.obtenerColaReintentos();
    }

    public List<RegistroAuditoria> listarBitacora() {
        return bitacora.listarRecientes();
    }

    public List<Map<String, Object>> consultarPlataformasStub() {
        return plataformaStub.consultarEstadoPlataformas();
    }
}
