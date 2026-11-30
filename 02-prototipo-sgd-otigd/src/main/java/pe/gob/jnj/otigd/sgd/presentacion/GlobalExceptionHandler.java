package pe.gob.jnj.otigd.sgd.presentacion;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.gob.jnj.otigd.sgd.aplicacion.AccesoDenegadoException;
import pe.gob.jnj.otigd.sgd.aplicacion.ExpedienteNoEncontradoException;
import pe.gob.jnj.otigd.sgd.aplicacion.SesionInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.estado.TransicionEstadoInvalidaException;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(SesionInvalidaException.class)
    public ResponseEntity<Map<String, Object>> handleSesion(SesionInvalidaException ex) {
        return build(HttpStatus.UNAUTHORIZED, "SESION_INVALIDA", ex.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, Object>> handleAcceso(AccesoDenegadoException ex) {
        return build(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", ex.getMessage());
    }

    @ExceptionHandler(ExpedienteNoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> handleNoEncontrado(ExpedienteNoEncontradoException ex) {
        return build(HttpStatus.NOT_FOUND, "EXPEDIENTE_NO_ENCONTRADO", ex.getMessage());
    }

    @ExceptionHandler(TransicionEstadoInvalidaException.class)
    public ResponseEntity<Map<String, Object>> handleEstado(TransicionEstadoInvalidaException ex) {
        return build(HttpStatus.CONFLICT, "ESTADO_INVALIDO", ex.getMessage());
    }

    @ExceptionHandler(ReglaDerivacionException.class)
    public ResponseEntity<Map<String, Object>> handleRegla(ReglaDerivacionException ex) {
        return build(HttpStatus.BAD_REQUEST, "REGLA_DERIVACION", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidacion(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .findFirst()
                .orElse("Datos del proveído incompletos o inválidos.");
        return build(HttpStatus.BAD_REQUEST, "VALIDACION_CAMPOS", msg);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleJson(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "FORMATO_INVALIDO", "Formato de solicitud inválido.");
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String codigo, String mensaje) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", LocalDateTime.now(clock).toString(),
                "status", status.value(),
                "codigo", codigo,
                "mensaje", mensaje
        ));
    }
}
