package pe.gob.jnj.otigd.sgd.presentacion;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.beans.TypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pe.gob.jnj.otigd.sgd.aplicacion.AccesoDenegadoException;
import pe.gob.jnj.otigd.sgd.aplicacion.ExpedienteModificadoException;
import pe.gob.jnj.otigd.sgd.aplicacion.ExpedienteNoEncontradoException;
import pe.gob.jnj.otigd.sgd.aplicacion.SesionInvalidaException;
import pe.gob.jnj.otigd.sgd.aplicacion.UsuarioBloqueadoException;
import pe.gob.jnj.otigd.sgd.configuracion.ConfiguracionArquitectura;
import pe.gob.jnj.otigd.sgd.dominio.estado.TransicionEstadoInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Traduce las excepciones a ProblemDetail (RFC 9457) con type, title, status, detail, correlationId y,
 * en validación, la lista completa de errores por campo. Nunca expone la stack trace.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TIPO_BASE = "urn:sgd-otigd:problema:";

    @ExceptionHandler(SesionInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleSesion(SesionInvalidaException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.UNAUTHORIZED, "SESION_INVALIDA", "Sesión inválida", ex.getMessage(), req);
    }

    @ExceptionHandler(UsuarioBloqueadoException.class)
    public ResponseEntity<ProblemDetail> handleBloqueo(UsuarioBloqueadoException ex, HttpServletRequest req) {
        ProblemDetail pd = problema(HttpStatus.LOCKED, "USUARIO_BLOQUEADO", "Usuario bloqueado", ex.getMessage(), req);
        pd.setProperty("segundosRestantes", ex.getSegundosRestantes());
        return ResponseEntity.status(HttpStatus.LOCKED)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosRestantes()))
                .body(pd);
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ProblemDetail> handleAcceso(AccesoDenegadoException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "Acceso denegado", ex.getMessage(), req);
    }

    @ExceptionHandler(ExpedienteNoEncontradoException.class)
    public ResponseEntity<ProblemDetail> handleNoEncontrado(ExpedienteNoEncontradoException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.NOT_FOUND, "EXPEDIENTE_NO_ENCONTRADO", "Expediente no encontrado", ex.getMessage(), req);
    }

    @ExceptionHandler(TransicionEstadoInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleEstado(TransicionEstadoInvalidaException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.CONFLICT, "ESTADO_INVALIDO", "Transición de estado inválida", ex.getMessage(), req);
    }

    @ExceptionHandler({ExpedienteModificadoException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ProblemDetail> handleVersion(RuntimeException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.CONFLICT, "EXPEDIENTE_MODIFICADO", "Expediente modificado",
                ExpedienteModificadoException.MENSAJE, req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegridad(DataIntegrityViolationException ex, HttpServletRequest req) {
        LOG.warn("Violación de integridad de datos [{}]: {}", correlacion(req), ex.getMostSpecificCause().getMessage());
        return respuesta(HttpStatus.CONFLICT, "CONFLICTO_DATOS", "Conflicto de datos",
                "La operación entra en conflicto con otra registrada al mismo tiempo; recargue y vuelva a intentar.", req);
    }

    @ExceptionHandler(ReglaDerivacionException.class)
    public ResponseEntity<ProblemDetail> handleRegla(ReglaDerivacionException ex, HttpServletRequest req) {
        return respuesta(HttpStatus.BAD_REQUEST, "REGLA_DERIVACION", "Regla de derivación incumplida", ex.getMessage(), req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGenerico(Exception ex, HttpServletRequest req) {
        LOG.error("Error no controlado [{}]", correlacion(req), ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO", "Error interno",
                "Ocurrió un error inesperado. Comunique el identificador de correlación a soporte.", req);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> Map.of("campo", err.getField(), "mensaje", mensaje(err)))
                .toList();
        return validacion(errores, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errores = ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream().map(e -> Map.of(
                        "campo", r.getMethodParameter().getParameterName() != null ? r.getMethodParameter().getParameterName() : "parametro",
                        "mensaje", e.getDefaultMessage() != null ? e.getDefaultMessage() : "Valor inválido.")))
                .toList();
        return validacion(errores, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String campo = ex instanceof MethodArgumentTypeMismatchException m ? m.getName()
                : (ex.getPropertyName() != null ? ex.getPropertyName() : "parametro");
        Class<?> tipo = ex.getRequiredType();
        String mensaje = tipo != null && tipo.isEnum()
                ? "Valor no permitido. Use uno de: " + Arrays.toString(tipo.getEnumConstants()) + "."
                : "Valor no permitido para " + campo + ".";
        return validacion(List.of(Map.of("campo", campo, "mensaje", mensaje)), request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.getCause() instanceof InvalidFormatException invalido && invalido.getTargetType() != null
                && invalido.getTargetType().isEnum() && !invalido.getPath().isEmpty()) {
            String campo = invalido.getPath().get(invalido.getPath().size() - 1).getFieldName();
            return validacion(List.of(Map.of("campo", campo != null ? campo : "cuerpo", "mensaje",
                    "Valor no permitido. Use uno de: " + Arrays.toString(invalido.getTargetType().getEnumConstants()) + ".")), request);
        }
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "FORMATO_INVALIDO", "Formato de solicitud inválido",
                "El cuerpo de la solicitud no es un JSON válido o contiene valores no permitidos.", servlet(request));
        return ResponseEntity.badRequest().body(pd);
    }

    /**
     * Completa los ProblemDetail que genera Spring MVC (404, 405, 415...) con type, codigo y correlationId.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> respuesta = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (respuesta != null && respuesta.getBody() instanceof ProblemDetail pd) {
            if (pd.getProperties() == null || !pd.getProperties().containsKey("codigo")) {
                String codigo = HttpStatus.resolve(statusCode.value()) != null
                        ? HttpStatus.resolve(statusCode.value()).name() : "ERROR_HTTP";
                pd.setType(URI.create(TIPO_BASE + codigo.toLowerCase().replace('_', '-')));
                pd.setProperty("codigo", codigo);
            }
            pd.setProperty("correlationId", correlacion(servlet(request)));
        }
        return respuesta;
    }

    private ResponseEntity<Object> validacion(List<Map<String, String>> errores, WebRequest request) {
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "VALIDACION_CAMPOS", "Datos inválidos",
                errores.isEmpty() ? "Datos del proveído incompletos o inválidos."
                        : errores.size() + " campo(s) con errores de validación.", servlet(request));
        pd.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(pd);
    }

    private ResponseEntity<ProblemDetail> respuesta(HttpStatus status, String codigo, String titulo, String detalle,
                                                    HttpServletRequest req) {
        return ResponseEntity.status(status).body(problema(status, codigo, titulo, detalle, req));
    }

    private ProblemDetail problema(HttpStatus status, String codigo, String titulo, String detalle,
                                   @Nullable HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setType(URI.create(TIPO_BASE + codigo.toLowerCase().replace('_', '-')));
        pd.setTitle(titulo);
        if (req != null) {
            pd.setInstance(URI.create(req.getRequestURI()));
        }
        pd.setProperty("codigo", codigo);
        pd.setProperty("correlationId", correlacion(req));
        return pd;
    }

    private static String mensaje(FieldError err) {
        return err.getDefaultMessage() != null ? err.getDefaultMessage() : "Valor inválido.";
    }

    @Nullable
    private static HttpServletRequest servlet(WebRequest request) {
        return request instanceof ServletWebRequest swr ? swr.getRequest() : null;
    }

    private static String correlacion(@Nullable HttpServletRequest req) {
        Object valor = req != null ? req.getAttribute(ConfiguracionArquitectura.ATRIBUTO_CORRELACION) : null;
        return valor != null ? valor.toString() : "-";
    }
}
