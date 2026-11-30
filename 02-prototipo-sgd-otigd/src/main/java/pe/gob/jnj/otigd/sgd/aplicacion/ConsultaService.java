package pe.gob.jnj.otigd.sgd.aplicacion;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.jnj.otigd.sgd.dominio.estado.FabricaEstadoExpediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.IndicadorVencimiento;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IPlataformaEstadoStub;
import pe.gob.jnj.otigd.sgd.dominio.puertos.Pagina;
import pe.gob.jnj.otigd.sgd.dominio.puertos.ResumenExpediente;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de lectura para soportar la verificación end-to-end de CU03 (bandeja, historial y bitácora).
 * Todas las consultas son transacciones de solo lectura (B9).
 */
@Service
@Transactional(readOnly = true)
public class ConsultaService {

    private static final String SIN_PERMISO_DERIVAR = "Su rol no tiene permiso para derivar expedientes.";

    private final IExpedienteRepository repositorio;
    private final INotificador notificador;
    private final IBitacora bitacora;
    private final IPlataformaEstadoStub plataformaStub;
    private final Clock clock;

    public ConsultaService(
            IExpedienteRepository repositorio,
            INotificador notificador,
            IBitacora bitacora,
            IPlataformaEstadoStub plataformaStub,
            Clock clock) {
        this.repositorio = repositorio;
        this.notificador = notificador;
        this.bitacora = bitacora;
        this.plataformaStub = plataformaStub;
        this.clock = clock;
    }

    public Pagina<ResumenExpediente> listarResumenes(String estadoCodigo, Prioridad prioridad,
                                                     IndicadorVencimiento vencimiento, String texto,
                                                     int pagina, int tamano) {
        return repositorio.buscarResumenes(
                new IExpedienteRepository.FiltroResumen(estadoCodigo, prioridad, vencimiento, texto, hoy()),
                pagina, tamano);
    }

    public Expediente obtenerExpediente(String id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new ExpedienteNoEncontradoException("Expediente no encontrado: " + id));
    }

    /**
     * Motivo por el que el actor no puede derivar un expediente en ese estado (vacío si puede).
     * El estado lo decide el patrón State; el permiso, el RBAC del usuario.
     */
    public Optional<String> motivoNoDerivable(String estadoCodigo, Usuario actor) {
        if (actor == null || !actor.tienePermiso("DERIVAR")) {
            return Optional.of(SIN_PERMISO_DERIVAR);
        }
        return FabricaEstadoExpediente.desdeCodigo(estadoCodigo).motivoNoDerivable();
    }

    public IndicadorVencimiento indicadorVencimiento(Expediente expediente) {
        return IndicadorVencimiento.calcular(
                expediente.getPlazoVigente() != null ? expediente.getPlazoVigente().getFechaVencimiento() : null,
                expediente.getCodigoEstado(), hoy());
    }

    public Optional<String> idExpedienteDeProveido(String numeroProveido) {
        return repositorio.buscarIdExpedientePorProveido(numeroProveido);
    }

    public Optional<Notificacion> notificacionDeProveido(String numeroProveido) {
        return notificador.buscarPorNumeroProveido(numeroProveido);
    }

    public LocalDate hoy() {
        return LocalDate.now(clock);
    }

    public List<Usuario> listarUsuarios() {
        return repositorio.listarUsuarios();
    }

    public List<Equipo> listarEquipos() {
        return repositorio.listarEquipos();
    }

    /**
     * Códigos de destino que corresponden al usuario: su username y, si pertenece a uno, el código de su equipo.
     */
    public static Set<String> destinosDe(Usuario actor) {
        Set<String> destinos = new LinkedHashSet<>();
        destinos.add(actor.getUsername());
        if (actor.getEquipo() != null) {
            destinos.add(actor.getEquipo().getCodigo());
        }
        return destinos;
    }

    public List<Notificacion> notificacionesDe(Usuario actor, boolean soloNoLeidas) {
        return notificador.listarParaDestinos(destinosDe(actor), soloNoLeidas);
    }

    public Optional<Notificacion> notificacion(Long id) {
        return notificador.buscarPorId(id);
    }

    /**
     * Única escritura del servicio de consulta: marcar una notificación como leída (CU04).
     */
    @Transactional
    public void marcarLeida(Long id) {
        notificador.marcarLeida(id);
    }

    public Pagina<RegistroAuditoria> listarBitacora(int pagina, int tamano, String accion, String usuario) {
        return bitacora.listarPagina(pagina, tamano, accion, usuario);
    }

    public List<Map<String, Object>> consultarPlataformasStub() {
        return plataformaStub.consultarEstadoPlataformas();
    }
}
