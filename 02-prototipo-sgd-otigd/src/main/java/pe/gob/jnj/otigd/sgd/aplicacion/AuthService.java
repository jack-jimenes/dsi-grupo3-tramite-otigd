package pe.gob.jnj.otigd.sgd.aplicacion;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio de aplicación para CU11 Autenticar usuario: credenciales BCrypt, bloqueo temporal por intentos
 * fallidos y control de sesión por inactividad (RNF01).
 */
@Service
public class AuthService {

    /** Hash BCrypt de una clave aleatoria: iguala el tiempo de respuesta cuando el usuario no existe. */
    private static final String HASH_SENUELO = "$2a$10$EJVZACuIgFiTHNNuZVw/keKHO0yRQUMESs//3wPUvt0oW9z0LQI8e";
    private static final int MAX_LARGO_USUARIO_AUDITADO = 64;

    private final IExpedienteRepository repositorio;
    private final IBitacora bitacora;
    private final Clock clock;
    private final PasswordEncoder passwordEncoder;
    private final int minutosInactividad;
    private final int maxIntentosFallidos;
    private final int minutosBloqueo;
    private final Map<String, SesionActiva> sesiones = new ConcurrentHashMap<>();
    private final Map<String, ControlIntentos> intentos = new ConcurrentHashMap<>();

    @Autowired
    public AuthService(
            IExpedienteRepository repositorio,
            IBitacora bitacora,
            Clock clock,
            PasswordEncoder passwordEncoder,
            @Value("${sgd.sesion.minutos-inactividad:15}") int minutosInactividad,
            @Value("${sgd.auth.max-intentos-fallidos:5}") int maxIntentosFallidos,
            @Value("${sgd.auth.minutos-bloqueo:10}") int minutosBloqueo) {
        this.repositorio = repositorio;
        this.bitacora = bitacora;
        this.clock = clock;
        this.passwordEncoder = passwordEncoder;
        this.minutosInactividad = minutosInactividad;
        this.maxIntentosFallidos = maxIntentosFallidos;
        this.minutosBloqueo = minutosBloqueo;
    }

    public SesionActiva autenticar(String username, String clave, String direccionRed) {
        String usuarioAuditado = normalizarParaAuditoria(username);
        LocalDateTime ahora = LocalDateTime.now(clock);

        ControlIntentos control = intentos.get(usuarioAuditado);
        if (control != null && control.estaBloqueado(ahora)) {
            long segundos = control.segundosRestantes(ahora);
            bitacora.registrar(new RegistroAuditoria(null, usuarioAuditado, ahora, direccionRed,
                    "LOGIN_BLOQUEADO", "-", "Intento de acceso durante bloqueo temporal (" + segundos + " s restantes)"));
            throw new UsuarioBloqueadoException(segundos);
        }

        Optional<Usuario> usuario = username == null ? Optional.empty() : repositorio.buscarUsuarioPorUsername(username);
        String hash = usuario.flatMap(u -> repositorio.obtenerHashClave(u.getUsername())).orElse(HASH_SENUELO);
        boolean claveValida = clave != null && passwordEncoder.matches(clave, hash) && usuario.isPresent();

        if (!claveValida) {
            registrarIntentoFallido(usuarioAuditado, ahora, direccionRed);
            throw new SesionInvalidaException("Usuario o clave incorrectos.");
        }

        intentos.remove(usuarioAuditado);
        Usuario u = usuario.get();
        String token = UUID.randomUUID().toString();
        SesionActiva sesion = new SesionActiva(token, u, ahora, ahora);
        sesiones.put(token, sesion);

        bitacora.registrar(new RegistroAuditoria(
                null, u.getUsername(), ahora, direccionRed,
                "LOGIN_EXITOSO", "-", "Inicio de sesión con rol " + u.getRol().name()
        ));
        return sesion;
    }

    private void registrarIntentoFallido(String usuarioAuditado, LocalDateTime ahora, String direccionRed) {
        ControlIntentos control = intentos.compute(usuarioAuditado, (k, previo) ->
                previo == null || previo.bloqueoExpirado(ahora) ? new ControlIntentos(1, null) : previo.sumarFallo());
        bitacora.registrar(new RegistroAuditoria(null, usuarioAuditado, ahora, direccionRed,
                "LOGIN_FALLIDO", "-", "Credenciales incorrectas (intento " + control.fallos + " de " + maxIntentosFallidos + ")"));
        if (control.fallos >= maxIntentosFallidos) {
            LocalDateTime hasta = ahora.plusMinutes(minutosBloqueo);
            intentos.put(usuarioAuditado, new ControlIntentos(control.fallos, hasta));
            bitacora.registrar(new RegistroAuditoria(null, usuarioAuditado, ahora, direccionRed,
                    "USUARIO_BLOQUEADO", "-", "Bloqueo temporal de " + minutosBloqueo + " min tras "
                    + control.fallos + " intentos fallidos"));
        }
    }

    public Usuario validarSesion(String token, String direccionRed) {
        return validarSesionActiva(token, direccionRed).usuario;
    }

    public SesionActiva validarSesionActiva(String token, String direccionRed) {
        if (token == null || token.isBlank()) {
            throw new SesionInvalidaException("Debe iniciar sesión para operar en el sistema.");
        }
        SesionActiva sesion = sesiones.get(token);
        if (sesion == null) {
            throw new SesionInvalidaException("Sesión no encontrada o cerrada.");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (estaVencida(sesion, ahora)) {
            cerrarSesion(token, sesion.usuario.getUsername(), direccionRed,
                    "Sesión cerrada por inactividad >= " + minutosInactividad + " min (RNF01)");
            throw new SesionInvalidaException("Su sesión expiró por inactividad (" + minutosInactividad + " minutos).");
        }
        sesion.ultimaActividad = ahora;
        return sesion;
    }

    public long segundosRestantes(SesionActiva sesion) {
        LocalDateTime vence = sesion.ultimaActividad.plusMinutes(minutosInactividad);
        return Math.max(0, Duration.between(LocalDateTime.now(clock), vence).toSeconds());
    }

    private boolean estaVencida(SesionActiva sesion, LocalDateTime ahora) {
        return Duration.between(sesion.ultimaActividad, ahora).toMinutes() >= minutosInactividad;
    }

    public void autorizar(Usuario actor, String accion, String idExpediente, String direccionRed) {
        if (actor == null || !actor.tienePermiso(accion)) {
            throw denegar(actor, accion, idExpediente, direccionRed,
                    "El rol " + (actor != null ? actor.getRol().name() : "N/A") + " no tiene permiso para ejecutar " + accion + ".");
        }
    }

    /**
     * Registra en la bitácora un intento no autorizado (RNF02) y devuelve la excepción 403 para lanzarla.
     * Se usa también para reglas de propiedad (por ejemplo, una notificación de otro destinatario).
     */
    public AccesoDenegadoException denegar(Usuario actor, String accion, String recurso, String direccionRed, String mensaje) {
        String usuario = actor != null ? actor.getUsername() : "anonimo";
        bitacora.registrar(new RegistroAuditoria(
                null, usuario, LocalDateTime.now(clock), direccionRed,
                "ACCESO_DENEGADO", recurso != null ? recurso : "-",
                "Intento no autorizado para acción " + accion
        ));
        return new AccesoDenegadoException(mensaje);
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

    /**
     * Purga periódica de sesiones vencidas y de bloqueos expirados (evita crecimiento indefinido en memoria).
     */
    @Scheduled(fixedDelayString = "${sgd.sesion.purga-ms:60000}", initialDelayString = "${sgd.sesion.purga-ms:60000}")
    public int purgarSesionesVencidas() {
        LocalDateTime ahora = LocalDateTime.now(clock);
        int purgadas = 0;
        for (Map.Entry<String, SesionActiva> e : sesiones.entrySet()) {
            if (estaVencida(e.getValue(), ahora) && sesiones.remove(e.getKey(), e.getValue())) {
                purgadas++;
                bitacora.registrar(new RegistroAuditoria(null, e.getValue().usuario.getUsername(), ahora, "-",
                        "SESION_CERRADA", "-", "Sesión purgada por inactividad >= " + minutosInactividad + " min (RNF01)"));
            }
        }
        intentos.entrySet().removeIf(e -> e.getValue().bloqueoExpirado(ahora));
        return purgadas;
    }

    public int getMinutosInactividad() {
        return minutosInactividad;
    }

    public int sesionesActivas() {
        return sesiones.size();
    }

    private static String normalizarParaAuditoria(String username) {
        if (username == null || username.isBlank()) {
            return "anonimo";
        }
        String limpio = username.trim();
        return limpio.length() > MAX_LARGO_USUARIO_AUDITADO ? limpio.substring(0, MAX_LARGO_USUARIO_AUDITADO) : limpio;
    }

    private record ControlIntentos(int fallos, LocalDateTime bloqueadoHasta) {
        ControlIntentos sumarFallo() {
            return new ControlIntentos(fallos + 1, bloqueadoHasta);
        }

        boolean estaBloqueado(LocalDateTime ahora) {
            return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
        }

        boolean bloqueoExpirado(LocalDateTime ahora) {
            return bloqueadoHasta != null && !ahora.isBefore(bloqueadoHasta);
        }

        long segundosRestantes(LocalDateTime ahora) {
            return Math.max(1, Duration.between(ahora, bloqueadoHasta).toSeconds());
        }
    }

    public static class SesionActiva {
        private final String token;
        private final Usuario usuario;
        private final LocalDateTime inicio;
        private volatile LocalDateTime ultimaActividad;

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
    }
}
