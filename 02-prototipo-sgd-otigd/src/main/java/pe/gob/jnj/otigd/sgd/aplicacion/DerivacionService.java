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
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;
import pe.gob.jnj.otigd.sgd.dominio.reglas.IReglaDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaDerivacionException;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    private final IExpedienteRepository repositorio;
    private final AuthService authService;
    private final SelectorEstrategiaDerivacion selectorEstrategia;
    private final ISujetoDerivacion publicadorEventos;
    private final Clock clock;
    private final TransactionOperations transaccion;

    public DerivacionService(
            IExpedienteRepository repositorio,
            AuthService authService,
            SelectorEstrategiaDerivacion selectorEstrategia,
            ISujetoDerivacion publicadorEventos,
            Clock clock,
            TransactionOperations transaccion) {
        this.repositorio = repositorio;
        this.authService = authService;
        this.selectorEstrategia = selectorEstrategia;
        this.publicadorEventos = publicadorEventos;
        this.clock = clock;
        this.transaccion = transaccion;
    }

    public ResultadoDerivacion derivarExpediente(
            String idExpediente,
            SolicitudDerivacionCommand comando,
            Usuario actor,
            String direccionRed) {

        authService.autorizar(actor, "DERIVAR", idExpediente, direccionRed);

        ResultadoDerivacion resultado = transaccion.execute(estado -> derivarEnTransaccion(idExpediente, comando, actor));

        publicadorEventos.notificarObservadores(new EventoExpedienteDerivado(
                resultado.expediente(),
                resultado.derivacion(),
                actor,
                direccionRed,
                LocalDateTime.now(clock)
        ));
        return resultado;
    }

    private ResultadoDerivacion derivarEnTransaccion(String idExpediente, SolicitudDerivacionCommand comando, Usuario actor) {
        Expediente expediente = repositorio.buscarPorId(idExpediente)
                .orElseThrow(() -> new ExpedienteNoEncontradoException("No existe el expediente con identificador: " + idExpediente));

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
        return new ResultadoDerivacion(guardado, derivacion, estrategia.getNombreEstrategia());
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

    public record ResultadoDerivacion(
            Expediente expediente,
            Derivacion derivacion,
            String estrategiaAplicada
    ) {
    }
}
