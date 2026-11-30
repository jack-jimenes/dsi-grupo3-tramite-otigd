package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.ConsultaService;
import pe.gob.jnj.otigd.sgd.aplicacion.DerivacionService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;

import java.net.URI;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Controlador REST del vertical slice CU03: Derivar expediente.
 */
@RestController
@RequestMapping("/api")
public class DerivacionController {

    private static final Pattern ETAG_VERSION = Pattern.compile("^(?:W/)?\"?(\\d{1,18})\"?$");

    private final DerivacionService derivacionService;
    private final AuthService authService;
    private final INotificador notificador;
    private final Environment environment;
    private final ConsultaService consultaService;

    public DerivacionController(
            DerivacionService derivacionService,
            AuthService authService,
            INotificador notificador,
            Environment environment,
            ConsultaService consultaService) {
        this.derivacionService = derivacionService;
        this.authService = authService;
        this.notificador = notificador;
        this.environment = environment;
        this.consultaService = consultaService;
    }

    @PostMapping("/expedientes/{id}/derivar")
    public ResponseEntity<DerivacionResponseDTO> derivar(
            @PathVariable("id") String idExpediente,
            @Valid @RequestBody ProveidoDTO dto,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor,
            HttpServletRequest request) {

        DerivacionService.SolicitudDerivacionCommand comando = new DerivacionService.SolicitudDerivacionCommand(
                dto.getTipoDestino().name(),
                dto.getCodigoDestino(),
                dto.getTramite(),
                dto.getPrioridad(),
                dto.getIndicaciones(),
                dto.getPlazoDias(),
                dto.isConformidadSimulada(),
                versionDesdeIfMatch(ifMatch)
        );

        DerivacionService.ResultadoDerivacion resultado = derivacionService.derivarExpediente(
                idExpediente, comando, actor, request.getRemoteAddr()
        );

        String numero = resultado.derivacion().getNumeroProveido();
        DerivacionResponseDTO cuerpo = new DerivacionResponseDTO(
                numero,
                resultado.expediente().getIdentificador(),
                resultado.expediente().getNombreEstado(),
                resultado.expediente().getNombreResponsableActual(),
                resultado.derivacion().getPrioridad().name(),
                resultado.derivacion().getPlazoAsignadoDias(),
                resultado.derivacion().getFechaVencimiento(),
                estadoNotificacion(numero),
                new DerivacionResponseDTO.TrazabilidadDTO(
                        resultado.estrategiaAplicada(),
                        resultado.estadoAnterior(),
                        resultado.expediente().getNombreEstado(),
                        resultado.observadoresEjecutados(),
                        resultado.observadoresFallidos(),
                        resultado.duracionMs())
        );
        ResponseEntity.BodyBuilder respuesta = ResponseEntity.created(URI.create("/api/derivaciones/" + numero));
        if (resultado.expediente().getVersion() != null) {
            respuesta.eTag("\"" + resultado.expediente().getVersion() + "\"");
        }
        return respuesta.body(cuerpo);
    }

    /**
     * Proveído emitido (recurso creado por POST /derivar).
     */
    @GetMapping("/derivaciones/{numeroProveido}")
    public ResponseEntity<ExpedienteConsultaController.DerivacionDTO> proveido(
            @PathVariable("numeroProveido") String numeroProveido) {
        String idExpediente = consultaService.idExpedienteDeProveido(numeroProveido)
                .orElseThrow(() -> proveidoNoEncontrado(numeroProveido));
        return consultaService.obtenerExpediente(idExpediente).getDerivaciones().stream()
                .filter(d -> d.getNumeroProveido().equals(numeroProveido))
                .findFirst()
                .map(d -> ResponseEntity.ok(ExpedienteConsultaController.DerivacionDTO.desde(d)))
                .orElseThrow(() -> proveidoNoEncontrado(numeroProveido));
    }

    /**
     * Estado de entrega de la notificación del proveído (CU04) para consulta por polling.
     * Mientras el despachador asíncrono no la registra en la bandeja, el estado es EN_PROCESO.
     */
    @GetMapping("/derivaciones/{numeroProveido}/notificacion")
    public ResponseEntity<DerivacionResponseDTO.NotificacionEstadoDTO> notificacionDelProveido(
            @PathVariable("numeroProveido") String numeroProveido) {
        if (consultaService.idExpedienteDeProveido(numeroProveido).isEmpty()) {
            throw proveidoNoEncontrado(numeroProveido);
        }
        return ResponseEntity.ok(estadoNotificacion(numeroProveido));
    }

    private DerivacionResponseDTO.NotificacionEstadoDTO estadoNotificacion(String numeroProveido) {
        return consultaService.notificacionDeProveido(numeroProveido)
                .map(n -> new DerivacionResponseDTO.NotificacionEstadoDTO(
                        "ENTREGADA".equals(n.getEstadoEntrega()) || "FALLIDA_EN_COLA".equals(n.getEstadoEntrega())
                                ? n.getEstadoEntrega() : "EN_PROCESO",
                        n.getIntentos()))
                .orElse(new DerivacionResponseDTO.NotificacionEstadoDTO("EN_PROCESO", 0));
    }

    private static ResponseStatusException proveidoNoEncontrado(String numeroProveido) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el proveído " + numeroProveido + ".");
    }

    /**
     * Activa o desactiva el fallo simulado del notificador (flujo 7a). Solo existe con el perfil demo y para Jefatura OTIGD.
     */
    @PostMapping("/demo/simular-fallo")
    public ResponseEntity<Map<String, Object>> configurarFalloNotificador(
            @RequestParam("activo") boolean activo,
            @RequestAttribute(InterceptorSesion.ATRIBUTO_USUARIO) Usuario actor,
            HttpServletRequest request) {
        if (!environment.acceptsProfiles(Profiles.of("demo"))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso no disponible fuera del perfil demo.");
        }
        authService.autorizar(actor, "SIMULAR_FALLO", null, request.getRemoteAddr());
        notificador.setSimularFallo(activo);
        return ResponseEntity.ok(Map.of("activo", notificador.isSimularFallo()));
    }

    static Long versionDesdeIfMatch(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank() || "*".equals(ifMatch.trim())) {
            return null;
        }
        Matcher m = ETAG_VERSION.matcher(ifMatch.trim());
        if (!m.matches()) {
            throw new ReglaDerivacionException("La cabecera If-Match debe contener la versión del expediente, por ejemplo \"3\".");
        }
        return Long.parseLong(m.group(1));
    }
}
