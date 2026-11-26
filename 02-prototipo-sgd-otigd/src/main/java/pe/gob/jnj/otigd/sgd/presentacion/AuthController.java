package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest req, HttpServletRequest request) {
        AuthService.SesionActiva sesion = authService.autenticar(req.username(), req.clave(), request.getRemoteAddr());
        Usuario u = sesion.getUsuario();
        return ResponseEntity.ok(Map.of(
                "token", sesion.getToken(),
                "username", u.getUsername(),
                "nombreCompleto", u.getNombreCompleto(),
                "rol", u.getRol().name(),
                "puedeDerivar", u.getRol().puedeDerivar(),
                "minutosInactividad", authService.getMinutosInactividad()
        ));
    }

    @GetMapping("/session")
    public ResponseEntity<Map<String, Object>> session(
            @RequestHeader(value = "X-Session-Token", required = false) String token,
            HttpServletRequest request) {
        Usuario u = authService.validarSesion(token, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of(
                "username", u.getUsername(),
                "nombreCompleto", u.getNombreCompleto(),
                "rol", u.getRol().name(),
                "puedeDerivar", u.getRol().puedeDerivar(),
                "minutosInactividad", authService.getMinutosInactividad()
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = "X-Session-Token", required = false) String token,
            HttpServletRequest request) {
        if (token != null && !token.isBlank()) {
            try {
                Usuario u = authService.validarSesion(token, request.getRemoteAddr());
                authService.cerrarSesion(token, u.getUsername(), request.getRemoteAddr(), "Cierre manual de sesión");
            } catch (RuntimeException ignored) {
            }
        }
        return ResponseEntity.ok(Map.of("mensaje", "Sesión finalizada."));
    }

    public record LoginRequest(String username, String clave) {}
}
