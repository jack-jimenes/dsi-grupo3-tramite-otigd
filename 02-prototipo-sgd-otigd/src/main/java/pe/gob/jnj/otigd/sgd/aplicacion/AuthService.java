package pe.gob.jnj.otigd.sgd.aplicacion;

import org.springframework.stereotype.Service;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio de aplicación para CU11 Autenticar usuario y control de sesión por inactividad (15 min, RNF01).
 */
@Service
public class AuthService {

    private static final String CLAVE_ACADEMICA_DEMO = "otigd2026";
    private final int minutosInactividad = 15;
    private final IExpedienteRepository repositorio;
    private final IBitacora bitacora;
    private final Clock clock;
    private final Map<String, SesionActiva> sesiones = new ConcurrentHashMap<>();

    public AuthService(IExpedienteRepository repositorio, IBitacora bitacora, Clock clock) {
        this.repositorio = repositorio;
        this.bitacora = bitacora;
        this.clock = clock;
    }

    public SesionActiva autenticar(String username, String clave, String direccionRed) {
        Usuario usuario = repositorio.buscarUsuarioPorUsername(username)
                .orElseThrow(() -> new SesionInvalidaException("Usuario no registrado: " + username));

        if (!CLAVE_ACADEMICA_DEMO.equals(clave)) {
            bitacora.registrar(new RegistroAuditoria(
                    null, username, LocalDateTime.now(clock), direccionRed,
                    "LOGIN_FALLIDO", "-", "Credenciales incorrectas"
            ));
            throw new SesionInvalidaException("Credenciales inválidas para el usuario " + username);
        }

        String token = UUID.randomUUID().toString();
        LocalDateTime ahora = LocalDateTime.now(clock);
        SesionActiva sesion = new SesionActiva(token, usuario, ahora, ahora);
        sesiones.put(token, sesion);

        bitacora.registrar(new RegistroAuditoria(
                null, usuario.getUsername(), ahora, direccionRed,
                "LOGIN_EXITOSO", "-", "Inicio de sesión con rol " + usuario.getRol().name()
        ));
        return sesion;
    }

    public Usuario validarSesion(String token, String direccionRed) {
        if (token == null || token.isBlank()) {
            throw new SesionInvalidaException("Debe iniciar sesión para operar en el sistema.");
        }
        SesionActiva sesion = sesiones.get(token);
        if (sesion == null) {
            throw new SesionInvalidaException("Sesión no encontrada o cerrada.");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        long inactivoMinutos = Duration.between(sesion.ultimaActividad, ahora).toMinutes();
        if (inactivoMinutos >= minutosInactividad) {
            cerrarSesion(token, sesion.usuario.getUsername(), direccionRed, "Sesión cerrada por inactividad >= 15 min (RNF01)");
            throw new SesionInvalidaException("Su sesión expiró por inactividad (15 minutos).");
        }
        sesion.ultimaActividad = ahora;
        return sesion.usuario;
    }

    public void autorizar(Usuario actor, String accion, String idExpediente, String direccionRed) {
        if (actor == null || !actor.tienePermiso(accion)) {
            String usuario = actor != null ? actor.getUsername() : "anonimo";
            bitacora.registrar(new RegistroAuditoria(
                    null, usuario, LocalDateTime.now(clock), direccionRed,
                    "ACCESO_DENEGADO", idExpediente != null ? idExpediente : "-",
                    "Intento no autorizado para acción " + accion
            ));
            throw new AccesoDenegadoException("El rol " + (actor != null ? actor.getRol().name() : "N/A")
                    + " no tiene permiso para ejecutar " + accion + ".");
        }
    }

    public void cerrarSesion(String token, String username, String direccionRed, String motivo) {
        if (token != null) {
            sesiones.remove(token);
        }
        bitacora.registrar(new RegistroAuditoria(
                null, username, LocalDateTime.now(clock), direccionRed,
                "SESION_CERRADA", "-", motivo
        ));
    }

    public int getMinutosInactividad() {
        return minutosInactividad;
    }

    public static class SesionActiva {
        private final String token;
        private final Usuario usuario;
        private final LocalDateTime inicio;
        private LocalDateTime ultimaActividad;

        public SesionActiva(String token, Usuario usuario, LocalDateTime inicio, LocalDateTime ultimaActividad) {
            this.token = token;
            this.usuario = usuario;
            this.inicio = inicio;
            this.ultimaActividad = ultimaActividad;
        }

        public String getToken() { return token; }
        public Usuario getUsuario() { return usuario; }
        public LocalDateTime getInicio() { return inicio; }
        public LocalDateTime getUltimaActividad() { return ultimaActividad; }

        public void setUltimaActividadParaPrueba(LocalDateTime ultimaActividad) {
            this.ultimaActividad = ultimaActividad;
        }
    }
}
