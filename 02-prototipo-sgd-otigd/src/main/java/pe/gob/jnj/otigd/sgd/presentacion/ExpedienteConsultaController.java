package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.ConsultaService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Actuacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;
import pe.gob.jnj.otigd.sgd.dominio.puertos.Pagina;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExpedienteConsultaController {

    private final ConsultaService consultaService;
    private final INotificador notificador;
    private final AuthService authService;

    public ExpedienteConsultaController(ConsultaService consultaService, INotificador notificador, AuthService authService) {
        this.consultaService = consultaService;
        this.notificador = notificador;
        this.authService = authService;
    }

    @GetMapping("/expedientes")
    public ResponseEntity<List<Map<String, Object>>> listarExpedientes() {
        List<Map<String, Object>> salida = consultaService.listarExpedientes().stream()
                .map(this::toResumen)
                .toList();
        return ResponseEntity.ok(salida);
    }

    @GetMapping("/expedientes/{id}")
    public ResponseEntity<Map<String, Object>> detalleExpediente(@PathVariable("id") String id) {
        Expediente exp = consultaService.obtenerExpediente(id);
        Map<String, Object> detalle = new LinkedHashMap<>(toResumen(exp));
        detalle.put("asunto", exp.getAsunto());
        detalle.put("unidadSolicitante", exp.getUnidadSolicitante().getNombre() + " (" + exp.getUnidadSolicitante().getSiglas() + ")");
        detalle.put("tipoSolicitud", exp.getTipoSolicitud().getDenominacion());
        detalle.put("tipoCodigo", exp.getTipoSolicitud().getCodigo());
        detalle.put("tipoPlazoBaseDias", exp.getTipoSolicitud().getPlazoBaseDias());
        detalle.put("motivoObservacion", exp.getMotivoObservacion());
        detalle.put("resultadoAtencion", exp.getResultadoAtencion());
        detalle.put("adjuntos", exp.getAdjuntos().stream().map(a -> Map.of(
                "nombreArchivo", a.getNombreArchivo(),
                "tamanoMB", a.getTamanoMB(),
                "codigoIntegridadHash", a.getCodigoIntegridadHash(),
                "integridadVerificada", a.verificarIntegridad()
        )).toList());
        detalle.put("actuaciones", exp.getActuaciones().stream().map(ActuacionDTO::desde).toList());
        detalle.put("derivaciones", exp.getDerivaciones().stream().map(d -> Map.of(
                "numeroProveido", d.getNumeroProveido(),
                "fechaEmision", d.getFechaEmision().toString(),
                "origen", d.getOrigen(),
                "destino", d.getNombreDestino(),
                "tramite", d.getTramite(),
                "prioridad", d.getPrioridad().name(),
                "plazoAsignadoDias", d.getPlazoAsignadoDias(),
                "fechaVencimiento", d.getFechaVencimiento().toString(),
                "indicaciones", d.getIndicaciones()
        )).toList());
        ResponseEntity.BodyBuilder respuesta = ResponseEntity.ok();
        if (exp.getVersion() != null) {
            respuesta.eTag("\"" + exp.getVersion() + "\"");
        }
        return respuesta.body(detalle);
    }

    /**
     * Bandeja de notificaciones (CU04). Cada usuario ve la suya y la de su equipo; las bandejas ajenas,
     * la vista TODOS y la cola de reintentos son solo para Jefatura OTIGD.
     */
    @GetMapping("/bandeja/{codigoDestino}")
    public ResponseEntity<Map<String, Object>> bandeja(
            @PathVariable("codigoDestino") String codigoDestino,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor,
            HttpServletRequest request) {
        boolean propia = codigoDestino.equalsIgnoreCase(actor.getUsername())
                || (actor.getEquipo() != null && codigoDestino.equalsIgnoreCase(actor.getEquipo().getCodigo()));
        if (!propia) {
            authService.autorizar(actor, "VER_BANDEJA_AJENA", null, request.getRemoteAddr());
        }
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("notificaciones", consultaService.listarBandeja(codigoDestino).stream().map(NotificacionDTO::desde).toList());
        if (actor.tienePermiso("VER_BANDEJA_AJENA")) {
            salida.put("colaReintentos", consultaService.listarColaReintentos().stream().map(NotificacionDTO::desde).toList());
            salida.put("simularFallo", notificador.isSimularFallo());
        }
        return ResponseEntity.ok(salida);
    }

    /**
     * Bitácora de auditoría (RNF02), paginada y restringida a Jefatura OTIGD.
     */
    @GetMapping("/bitacora")
    public ResponseEntity<PaginaDTO<RegistroBitacoraDTO>> bitacora(
            @RequestParam(value = "page", defaultValue = "0") @Min(value = 0, message = "page no puede ser negativo.") int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(value = 1, message = "size mínimo 1.") @Max(value = 100, message = "size máximo 100.") int size,
            @RequestParam(value = "accion", required = false) @Size(max = 40, message = "accion admite hasta 40 caracteres.") String accion,
            @RequestParam(value = "usuario", required = false) @Size(max = 64, message = "usuario admite hasta 64 caracteres.") String usuario,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor,
            HttpServletRequest request) {
        authService.autorizar(actor, "CONSULTAR_BITACORA", null, request.getRemoteAddr());
        Pagina<RegistroAuditoria> pagina = consultaService.listarBitacora(page, size, accion, usuario);
        return ResponseEntity.ok(new PaginaDTO<>(
                pagina.contenido().stream().map(RegistroBitacoraDTO::desde).toList(),
                pagina.pagina(), pagina.tamano(), pagina.total()));
    }

    @GetMapping("/catalogos")
    public ResponseEntity<CatalogosDTO> catalogos() {
        List<DestinatarioDTO> destinatarios = consultaService.listarUsuarios().stream()
                .filter(u -> u.getRol() != Rol.UNIDAD_SOLICITANTE)
                .map(u -> new DestinatarioDTO(u.getUsername(), u.getNombreCompleto(), u.getRol().name(),
                        u.getEquipo() != null ? u.getEquipo().getCodigo() : null))
                .toList();
        List<EquipoDTO> equipos = consultaService.listarEquipos().stream()
                .map(e -> new EquipoDTO(e.getCodigo(), e.getNombreEquipo(), e.getSiglas()))
                .toList();
        List<PrioridadDTO> prioridades = Arrays.stream(Prioridad.values())
                .map(p -> new PrioridadDTO(p.name(), p.getEtiqueta(), p.getPlazoMaximoDias()))
                .toList();
        return ResponseEntity.ok(new CatalogosDTO(destinatarios, equipos, prioridades));
    }

    @GetMapping("/stubs/plataformas")
    public ResponseEntity<List<Map<String, Object>>> plataformasStub() {
        return ResponseEntity.ok(consultaService.consultarPlataformasStub());
    }

    private Map<String, Object> toResumen(Expediente e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("identificador", e.getIdentificador());
        m.put("version", e.getVersion());
        m.put("asunto", e.getAsunto());
        m.put("fechaRegistro", e.getFechaRegistro().toString());
        m.put("tipoCodigo", e.getTipoSolicitud().getCodigo());
        m.put("tipoSolicitud", e.getTipoSolicitud().getDenominacion());
        m.put("tipoPlazoBaseDias", e.getTipoSolicitud().getPlazoBaseDias());
        m.put("prioridad", e.getPrioridad().name());
        m.put("estadoCodigo", e.getCodigoEstado());
        m.put("estadoNombre", e.getNombreEstado());
        m.put("responsableActual", e.getNombreResponsableActual());
        m.put("responsableUsuario", e.getResponsableActualUsuario() != null ? e.getResponsableActualUsuario().getUsername() : null);
        m.put("responsableEquipo", e.getResponsableActualEquipo() != null ? e.getResponsableActualEquipo().getCodigo() : null);
        m.put("fechaVencimiento", e.getPlazoVigente() != null ? e.getPlazoVigente().getFechaVencimiento().toString() : null);
        return m;
    }

    public record PaginaDTO<T>(List<T> contenido, int pagina, int tamano, long total) {
    }

    public record RegistroBitacoraDTO(Long id, LocalDateTime fechaHora, String usuario, String direccionRed,
                                      String accion, String idExpediente, String detalle) {
        static RegistroBitacoraDTO desde(RegistroAuditoria r) {
            return new RegistroBitacoraDTO(r.getId(), r.getFechaHora(), r.getUsuario(), r.getDireccionRed(),
                    r.getAccion(), r.getIdExpediente(), r.getDetalle());
        }
    }

    public record ActuacionDTO(LocalDateTime fechaHora, String descripcionAccion, String estadoResultante,
                               String usuarioResponsable) {
        static ActuacionDTO desde(Actuacion a) {
            return new ActuacionDTO(a.getFechaHora(), a.getDescripcionAccion(), a.getEstadoResultante(), a.getUsuarioResponsable());
        }
    }

    public record NotificacionDTO(Long id, String idExpediente, String origen, String destino, String codigoDestino,
                                  String prioridad, int plazoDias, LocalDate fechaVencimiento, String mensaje,
                                  LocalDateTime fechaEmision, boolean leido, String estadoEntrega, int intentos) {
        static NotificacionDTO desde(Notificacion n) {
            return new NotificacionDTO(n.getId(), n.getIdExpediente(), n.getOrigen(), n.getDestino(), n.getCodigoDestino(),
                    n.getPrioridad() != null ? n.getPrioridad().name() : null, n.getPlazoDias(), n.getFechaVencimiento(),
                    n.getMensaje(), n.getFechaEmision(), n.isLeido(), n.getEstadoEntrega(), n.getIntentos());
        }
    }

    public record DestinatarioDTO(String username, String nombreCompleto, String rol, String equipo) {
    }

    public record EquipoDTO(String codigo, String nombre, String siglas) {
    }

    public record PrioridadDTO(String codigo, String etiqueta, int plazoMaximoDias) {
    }

    public record CatalogosDTO(List<DestinatarioDTO> destinatarios, List<EquipoDTO> equipos, List<PrioridadDTO> prioridades) {
    }
}
