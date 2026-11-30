package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.ConsultaService;
import pe.gob.jnj.otigd.sgd.dominio.estado.FabricaEstadoExpediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Actuacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.IndicadorVencimiento;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.Pagina;
import pe.gob.jnj.otigd.sgd.dominio.puertos.ResumenExpediente;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExpedienteConsultaController {

    private final ConsultaService consultaService;
    private final AuthService authService;

    public ExpedienteConsultaController(ConsultaService consultaService, AuthService authService) {
        this.consultaService = consultaService;
        this.authService = authService;
    }

    /**
     * Bandeja de expedientes paginada (B9): proyección de resumen, filtros por estado, prioridad, vencimiento y texto.
     */
    @GetMapping("/expedientes")
    public ResponseEntity<PaginaDTO<ExpedienteResumenDTO>> listarExpedientes(
            @RequestParam(value = "estado", required = false)
            @Pattern(regexp = "REGISTRADO|EN_TRAMITE|OBSERVADO|RESUELTO",
                    message = "estado debe ser REGISTRADO, EN_TRAMITE, OBSERVADO o RESUELTO.") String estado,
            @RequestParam(value = "prioridad", required = false) Prioridad prioridad,
            @RequestParam(value = "vencimiento", required = false) IndicadorVencimiento vencimiento,
            @RequestParam(value = "q", required = false) @Size(max = 100, message = "q admite hasta 100 caracteres.") String q,
            @RequestParam(value = "page", defaultValue = "0") @Min(value = 0, message = "page no puede ser negativo.") int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(value = 1, message = "size mínimo 1.") @Max(value = 100, message = "size máximo 100.") int size,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor) {
        Pagina<ResumenExpediente> pagina = consultaService.listarResumenes(estado, prioridad, vencimiento, q, page, size);
        List<ExpedienteResumenDTO> contenido = pagina.contenido().stream()
                .map(r -> ExpedienteResumenDTO.desde(r, consultaService.motivoNoDerivable(r.estadoCodigo(), actor).orElse(null)))
                .toList();
        return ResponseEntity.ok(new PaginaDTO<>(contenido, pagina.pagina(), pagina.tamano(), pagina.total()));
    }

    @GetMapping("/expedientes/{id}")
    public ResponseEntity<ExpedienteDetalleDTO> detalleExpediente(
            @PathVariable("id") String id,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor) {
        Expediente exp = consultaService.obtenerExpediente(id);
        ExpedienteDetalleDTO detalle = ExpedienteDetalleDTO.desde(exp, consultaService.indicadorVencimiento(exp),
                consultaService.motivoNoDerivable(exp.getCodigoEstado(), actor).orElse(null));
        ResponseEntity.BodyBuilder respuesta = ResponseEntity.ok();
        if (exp.getVersion() != null) {
            respuesta.eTag("\"" + exp.getVersion() + "\"");
        }
        return respuesta.body(detalle);
    }

    /**
     * Mi bandeja (CU04): notificaciones dirigidas al usuario autenticado o a su equipo, la más reciente primero.
     */
    @GetMapping("/notificaciones/mias")
    public ResponseEntity<List<NotificacionDTO>> misNotificaciones(
            @RequestParam(value = "soloNoLeidas", defaultValue = "false") boolean soloNoLeidas,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor) {
        return ResponseEntity.ok(consultaService.notificacionesDe(actor, soloNoLeidas).stream()
                .map(NotificacionDTO::desde).toList());
    }

    /**
     * Marca como leída una notificación propia o del equipo; la de otro destinatario responde 403 y se audita.
     */
    @PatchMapping("/notificaciones/{id}/leida")
    public ResponseEntity<Void> marcarLeida(
            @PathVariable("id") Long id,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor,
            HttpServletRequest request) {
        Notificacion notificacion = consultaService.notificacion(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la notificación " + id + "."));
        if (!ConsultaService.destinosDe(actor).contains(notificacion.getCodigoDestino())) {
            throw authService.denegar(actor, "MARCAR_NOTIFICACION_AJENA", notificacion.getIdExpediente(),
                    request.getRemoteAddr(), "La notificación no está dirigida a usted ni a su equipo.");
        }
        consultaService.marcarLeida(id);
        return ResponseEntity.noContent().build();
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

    /**
     * Resumen de la bandeja. derivable/motivoNoDerivable combinan el estado (patrón State) con el rol del usuario.
     */
    public record ExpedienteResumenDTO(String id, Long version, String asunto, String tipoCodigo, String tipo,
                                       String estadoCodigo, String estado, String prioridad, String responsableActual,
                                       LocalDate fechaVencimiento, IndicadorVencimiento indicadorVencimiento,
                                       boolean derivable, String motivoNoDerivable) {
        static ExpedienteResumenDTO desde(ResumenExpediente r, String motivoNoDerivable) {
            return new ExpedienteResumenDTO(r.identificador(), r.version(), r.asunto(), r.tipoCodigo(), r.tipoDenominacion(),
                    r.estadoCodigo(), FabricaEstadoExpediente.desdeCodigo(r.estadoCodigo()).nombre(),
                    r.prioridad() != null ? r.prioridad().name() : null, r.responsableActual(), r.fechaVencimiento(),
                    r.indicadorVencimiento(), motivoNoDerivable == null, motivoNoDerivable);
        }
    }

    public record ExpedienteDetalleDTO(String id, Long version, String asunto, LocalDate fechaRegistro,
                                       String unidadSolicitante, String tipoCodigo, String tipo, int tipoPlazoBaseDias,
                                       String estadoCodigo, String estado, String prioridad, String responsableActual,
                                       LocalDate fechaVencimiento, IndicadorVencimiento indicadorVencimiento,
                                       boolean derivable, String motivoNoDerivable, String motivoObservacion,
                                       String resultadoAtencion, List<AdjuntoDTO> adjuntos,
                                       List<ActuacionDTO> actuaciones, List<DerivacionDTO> derivaciones) {
        static ExpedienteDetalleDTO desde(Expediente e, IndicadorVencimiento indicador, String motivoNoDerivable) {
            return new ExpedienteDetalleDTO(e.getIdentificador(), e.getVersion(), e.getAsunto(), e.getFechaRegistro(),
                    e.getUnidadSolicitante().getNombre() + " (" + e.getUnidadSolicitante().getSiglas() + ")",
                    e.getTipoSolicitud().getCodigo(), e.getTipoSolicitud().getDenominacion(),
                    e.getTipoSolicitud().getPlazoBaseDias(), e.getCodigoEstado(), e.getNombreEstado(),
                    e.getPrioridad().name(), e.getNombreResponsableActual(),
                    e.getPlazoVigente() != null ? e.getPlazoVigente().getFechaVencimiento() : null, indicador,
                    motivoNoDerivable == null, motivoNoDerivable, e.getMotivoObservacion(), e.getResultadoAtencion(),
                    e.getAdjuntos().stream().map(AdjuntoDTO::desde).toList(),
                    e.getActuaciones().stream().map(ActuacionDTO::desde).toList(),
                    e.getDerivaciones().stream().map(DerivacionDTO::desde).toList());
        }
    }

    public record AdjuntoDTO(String nombreArchivo, double tamanoMB, String codigoIntegridadHash, boolean integridadVerificada) {
        static AdjuntoDTO desde(DocumentoAdjunto a) {
            return new AdjuntoDTO(a.getNombreArchivo(), a.getTamanoMB(), a.getCodigoIntegridadHash(), a.verificarIntegridad());
        }
    }

    public record DerivacionDTO(String numeroProveido, LocalDateTime fechaEmision, String origen, String destino,
                                String codigoDestino, String tramite, String prioridad, int plazoAsignadoDias,
                                LocalDate fechaVencimiento, String indicaciones) {
        static DerivacionDTO desde(Derivacion d) {
            return new DerivacionDTO(d.getNumeroProveido(), d.getFechaEmision(), d.getOrigen(), d.getNombreDestino(),
                    d.getCodigoDestino(), d.getTramite(), d.getPrioridad().name(), d.getPlazoAsignadoDias(),
                    d.getFechaVencimiento(), d.getIndicaciones());
        }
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
