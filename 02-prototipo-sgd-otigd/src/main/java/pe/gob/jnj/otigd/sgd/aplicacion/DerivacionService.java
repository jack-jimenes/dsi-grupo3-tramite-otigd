package pe.gob.jnj.otigd.sgd.aplicacion;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import pe.gob.jnj.otigd.sgd.dominio.eventos.EventoExpedienteDerivado;
import pe.gob.jnj.otigd.sgd.dominio.eventos.ISujetoDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DatosProveido;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IBitacora;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.reglas.IReglaDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Servicio de aplicación para el caso de uso crítico CU03: Derivar expediente.
 * Coordina autorización (AuthService), reglas (Strategy), transiciones (State), persistencia y eventos (Observer).
 *
 * La autorización ocurre fuera de la transacción; numeración, control de versión y persistencia van dentro;
 * los observadores se notifican después del commit para no retener la conexión de la transacción (defecto 3).
 */
@Service
public class DerivacionService {

    private static final System.Logger LOG = System.getLogger(DerivacionService.class.getName());
    private static final int MAX_DETALLE = 500;

    private final IExpedienteRepository repositorio;
    private final AuthService authService;
    private final SelectorEstrategiaDerivacion selectorEstrategia;
    private final ISujetoDerivacion publicadorEventos;
    private final Clock clock;
    private final TransactionOperations transaccion;
    private final IBitacora bitacora;

    public DerivacionService(
            IExpedienteRepository repositorio,
            AuthService authService,
            SelectorEstrategiaDerivacion selectorEstrategia,
            ISujetoDerivacion publicadorEventos,
            Clock clock,
            TransactionOperations transaccion,
            IBitacora bitacora) {
        this.repositorio = repositorio;
        this.authService = authService;
        this.selectorEstrategia = selectorEstrategia;
        this.publicadorEventos = publicadorEventos;
        this.clock = clock;
        this.transaccion = transaccion;
        this.bitacora = bitacora;
    }

    public ResultadoDerivacion derivarExpediente(
            String idExpediente,
            SolicitudDerivacionCommand comando,
            Usuario actor,
            String direccionRed) {

        long inicio = System.nanoTime();
        authService.autorizar(actor, "DERIVAR", idExpediente, direccionRed);

        ResultadoTransaccion confirmado;
        try {
            confirmado = transaccion.execute(estado -> derivarEnTransaccion(idExpediente, comando, actor));
        } catch (RuntimeException ex) {
            auditarSinPropagar(actor, direccionRed, "DERIVACION_FALLIDA", idExpediente,
                    "Derivación no realizada: " + motivo(ex));
            throw ex;
        }

        EventoExpedienteDerivado evento = new EventoExpedienteDerivado(
                confirmado.expediente(),
                confirmado.derivacion(),
                actor,
                direccionRed,
                LocalDateTime.now(clock)
        );
        publicadorEventos.notificarObservadores(evento);
        evento.getObservadoresFallidos().forEach((observador, error) ->
                auditarSinPropagar(actor, direccionRed, "OBSERVADOR_FALLIDO", idExpediente,
                        "Proveído " + confirmado.derivacion().getNumeroProveido() + ": " + observador + " falló (" + error + ")"));

        return new ResultadoDerivacion(
                confirmado.expediente(),
                confirmado.derivacion(),
                confirmado.estrategiaAplicada(),
                confirmado.estadoAnterior(),
                evento.getObservadoresEjecutados(),
                List.copyOf(evento.getObservadoresFallidos().keySet()),
                Duration.ofNanos(System.nanoTime() - inicio).toMillis()
        );
    }

    /**
     * La bitácora es un efecto secundario: si no está disponible, no debe ocultar el resultado ni la excepción original.
     */
    private void auditarSinPropagar(Usuario actor, String direccionRed, String accion, String idExpediente, String detalle) {
        try {
            bitacora.registrar(new RegistroAuditoria(null, actor.getUsername(), LocalDateTime.now(clock), direccionRed,
                    accion, idExpediente != null ? idExpediente : "-", recortar(detalle)));
        } catch (RuntimeException ignorada) {
            LOG.log(System.Logger.Level.WARNING, "No se pudo registrar " + accion + " en la bitácora", ignorada);
        }
    }

    private static String motivo(RuntimeException ex) {
        return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
    }

    private static String recortar(String texto) {
        return texto.length() <= MAX_DETALLE ? texto : texto.substring(0, MAX_DETALLE - 1) + "…";
    }

    private ResultadoTransaccion derivarEnTransaccion(String idExpediente, SolicitudDerivacionCommand comando, Usuario actor) {
        Expediente expediente = repositorio.buscarPorId(idExpediente)
                .orElseThrow(() -> new ExpedienteNoEncontradoException("No existe el expediente con identificador: " + idExpediente));
        String estadoAnterior = expediente.getNombreEstado();

        if (comando != null && comando.versionEsperada() != null
                && !Objects.equals(comando.versionEsperada(), expediente.getVersion())) {
            throw new ExpedienteModificadoException();
        }

        DatosProveido proveido = construirProveido(comando);

        IReglaDerivacion estrategia = selectorEstrategia.seleccionar(expediente, proveido);
        estrategia.validar(expediente, proveido);

        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate hoy = ahora.toLocalDate();
        LocalDate fechaVencimiento = estrategia.calcularFechaVencimiento(hoy, proveido.getPlazoDias());
        Plazo plazoCalculado = new Plazo(fechaVencimiento, estrategia.calcularPlazoMaximoDias(expediente, proveido));

        String numeroProveido = repositorio.siguienteNumeroProveido(hoy.getYear());
        Derivacion derivacion = expediente.derivar(proveido, plazoCalculado, actor, numeroProveido, ahora);

        Expediente guardado = repositorio.guardar(expediente);
        return new ResultadoTransaccion(guardado, derivacion, estrategia.getNombreEstrategia(), estadoAnterior);
    }

    private record ResultadoTransaccion(Expediente expediente, Derivacion derivacion, String estrategiaAplicada,
                                        String estadoAnterior) {
    }

    private DatosProveido construirProveido(SolicitudDerivacionCommand comando) {
        if (comando == null) {
            throw new ReglaDerivacionException("La solicitud de derivación no puede estar vacía.");
        }
        Usuario destinoUsuario = null;
        Equipo destinoEquipo = null;

        if ("EQUIPO".equalsIgnoreCase(comando.tipoDestino())) {
            if (comando.codigoDestino() == null || comando.codigoDestino().isBlank()) {
                throw new ReglaDerivacionException("Debe seleccionar el equipo destinatario.");
            }
            destinoEquipo = repositorio.buscarEquipoPorCodigo(comando.codigoDestino())
                    .orElseThrow(() -> new ReglaDerivacionException("Equipo destinatario no encontrado: " + comando.codigoDestino()));
        } else {
            if (comando.codigoDestino() == null || comando.codigoDestino().isBlank()) {
                throw new ReglaDerivacionException("Debe seleccionar el usuario destinatario.");
            }
            destinoUsuario = repositorio.buscarUsuarioPorUsername(comando.codigoDestino())
                    .orElseThrow(() -> new ReglaDerivacionException("Usuario destinatario no encontrado: " + comando.codigoDestino()));
        }

        if (comando.prioridad() == null) {
            throw new ReglaDerivacionException("Debe seleccionar una prioridad válida.");
        }

        return new DatosProveido(
                destinoUsuario,
                destinoEquipo,
                comando.tramite(),
                comando.prioridad(),
                comando.indicaciones(),
                comando.plazoDias(),
                comando.conformidadSimulada()
        );
    }

    /**
     * @param versionEsperada versión del expediente que el cliente leyó (cabecera If-Match); null = sin verificación explícita.
     */
    public record SolicitudDerivacionCommand(
            String tipoDestino,
            String codigoDestino,
            String tramite,
            Prioridad prioridad,
            String indicaciones,
            int plazoDias,
            boolean conformidadSimulada,
            Long versionEsperada
    ) {
        public SolicitudDerivacionCommand(String tipoDestino, String codigoDestino, String tramite, Prioridad prioridad,
                                          String indicaciones, int plazoDias, boolean conformidadSimulada) {
            this(tipoDestino, codigoDestino, tramite, prioridad, indicaciones, plazoDias, conformidadSimulada, null);
        }
    }

    /**
     * Resultado de CU03 con los datos de trazabilidad de la operación (patrones aplicados y tiempo medido).
     */
    public record ResultadoDerivacion(
            Expediente expediente,
            Derivacion derivacion,
            String estrategiaAplicada,
            String estadoAnterior,
            List<String> observadoresEjecutados,
            List<String> observadoresFallidos,
            long duracionMs
    ) {
    }
}
