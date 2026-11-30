package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

/**
 * CU11 Autenticar usuario: inicio, consulta y cierre de sesión (API v2).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        AuthService.SesionActiva sesion = authService.autenticar(req.username(), req.clave(), request.getRemoteAddr());
        Usuario u = sesion.getUsuario();
        return ResponseEntity.ok(new LoginResponse(
                sesion.getToken(),
                u.getUsername(),
                u.getNombreCompleto(),
                u.getRol().name(),
                authService.getMinutosInactividad() * 60L
        ));
    }

    @GetMapping("/session")
    public ResponseEntity<SesionResponse> session(
            @RequestAttribute(InterceptorSesion.ATRIBUTO_SESION) AuthService.SesionActiva sesion) {
        Usuario u = sesion.getUsuario();
        return ResponseEntity.ok(new SesionResponse(
                u.getUsername(),
                u.getNombreCompleto(),
                u.getRol().name(),
                authService.segundosRestantes(sesion)
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestAttribute(InterceptorSesion.ATRIBUTO_SESION) AuthService.SesionActiva sesion,
            HttpServletRequest request) {
        authService.cerrarSesion(sesion.getToken(), sesion.getUsuario().getUsername(), request.getRemoteAddr(),
                "Cierre manual de sesión");
        return ResponseEntity.noContent().build();
    }

    public record LoginRequest(
            @NotBlank(message = "El usuario es obligatorio.") @Size(max = 64, message = "El usuario admite hasta 64 caracteres.") String username,
            @NotBlank(message = "La clave es obligatoria.") @Size(max = 72, message = "La clave admite hasta 72 caracteres.") String clave) {
    }

    public record LoginResponse(String token, String username, String nombreCompleto, String rol, long expiraEnSegundos) {
    }

    public record SesionResponse(String username, String nombreCompleto, String rol, long segundosRestantes) {
    }
}
