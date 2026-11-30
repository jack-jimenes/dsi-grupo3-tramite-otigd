package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;

/**
 * Exige una sesión válida (cabecera X-Session-Token) en toda la API excepto el login (CU11, RNF01).
 * Deja el usuario autenticado y la sesión como atributos de la petición para los controladores.
 */
@Component
public class InterceptorSesion implements HandlerInterceptor {

    public static final String CABECERA_TOKEN = "X-Session-Token";
    public static final String ATRIBUTO_USUARIO = "sgd.usuarioAutenticado";
    public static final String ATRIBUTO_SESION = "sgd.sesionActiva";

    private final AuthService authService;

    public InterceptorSesion(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        AuthService.SesionActiva sesion = authService.validarSesionActiva(
                request.getHeader(CABECERA_TOKEN), request.getRemoteAddr());
        request.setAttribute(ATRIBUTO_SESION, sesion);
        request.setAttribute(ATRIBUTO_USUARIO, sesion.getUsuario());
        return true;
    }
}
