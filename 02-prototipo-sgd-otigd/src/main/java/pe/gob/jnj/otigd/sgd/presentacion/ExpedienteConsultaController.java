package pe.gob.jnj.otigd.sgd.presentacion;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.jnj.otigd.sgd.aplicacion.ConsultaService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Notificacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.RegistroAuditoria;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExpedienteConsultaController {

    private final ConsultaService consultaService;
    private final INotificador notificador;

    public ExpedienteConsultaController(ConsultaService consultaService, INotificador notificador) {
        this.consultaService = consultaService;
        this.notificador = notificador;
    }

    @GetMapping("/expedientes")
    public ResponseEntity<List<Map<String, Object>>> listarExpedientes() {
        List<Map<String, Object>> salida = consultaService.listarExpedientes().stream()
                .map(this::toResumen)
                .toList();
        return ResponseEntity.ok(salida);
    }

    @GetMapping("/expedientes/{id}")
    public ResponseEntity<Map<String, Object>> detalleExpediente(@PathVariable("id") String id) {
        Expediente exp = consultaService.obtenerExpediente(id);
        Map<String, Object> detalle = new LinkedHashMap<>(toResumen(exp));
        detalle.put("asunto", exp.getAsunto());
        detalle.put("unidadSolicitante", exp.getUnidadSolicitante().getNombre() + " (" + exp.getUnidadSolicitante().getSiglas() + ")");
        detalle.put("tipoSolicitud", exp.getTipoSolicitud().getDenominacion());
        detalle.put("tipoCodigo", exp.getTipoSolicitud().getCodigo());
        detalle.put("tipoPlazoBaseDias", exp.getTipoSolicitud().getPlazoBaseDias());
        detalle.put("motivoObservacion", exp.getMotivoObservacion());
        detalle.put("resultadoAtencion", exp.getResultadoAtencion());
        detalle.put("adjuntos", exp.getAdjuntos().stream().map(a -> Map.of(
                "nombreArchivo", a.getNombreArchivo(),
                "tamanoMB", a.getTamanoMB(),
                "codigoIntegridadHash", a.getCodigoIntegridadHash(),
                "integridadVerificada", a.verificarIntegridad()
        )).toList());
        detalle.put("actuaciones", exp.getActuaciones());
        detalle.put("derivaciones", exp.getDerivaciones().stream().map(d -> Map.of(
                "numeroProveido", d.getNumeroProveido(),
                "fechaEmision", d.getFechaEmision().toString(),
                "origen", d.getOrigen(),
                "destino", d.getNombreDestino(),
                "tramite", d.getTramite(),
                "prioridad", d.getPrioridad().name(),
                "plazoAsignadoDias", d.getPlazoAsignadoDias(),
                "fechaVencimiento", d.getFechaVencimiento().toString(),
                "indicaciones", d.getIndicaciones()
        )).toList());
        return ResponseEntity.ok(detalle);
    }

    @GetMapping("/bandeja/{codigoDestino}")
    public ResponseEntity<Map<String, Object>> bandeja(@PathVariable("codigoDestino") String codigoDestino) {
        List<Notificacion> notifs = consultaService.listarBandeja(codigoDestino);
        List<Notificacion> cola = consultaService.listarColaReintentos();
        return ResponseEntity.ok(Map.of(
                "notificaciones", notifs,
                "colaReintentos", cola,
                "simularFallo", notificador.isSimularFallo()
        ));
    }

    @GetMapping("/bitacora")
    public ResponseEntity<List<RegistroAuditoria>> bitacora() {
        return ResponseEntity.ok(consultaService.listarBitacora());
    }

    @GetMapping("/catalogos")
    public ResponseEntity<Map<String, Object>> catalogos() {
        List<Usuario> usuarios = consultaService.listarUsuarios();
        List<Equipo> equipos = consultaService.listarEquipos();
        List<Map<String, Object>> prioridades = Arrays.stream(Prioridad.values())
                .map(p -> Map.<String, Object>of(
                        "codigo", p.name(),
                        "etiqueta", p.getEtiqueta(),
                        "plazoMaximoDias", p.getPlazoMaximoDias()
                ))
                .toList();
        return ResponseEntity.ok(Map.of(
                "usuarios", usuarios,
                "equipos", equipos,
                "prioridades", prioridades
        ));
    }

    @GetMapping("/stubs/plataformas")
    public ResponseEntity<List<Map<String, Object>>> plataformasStub() {
        return ResponseEntity.ok(consultaService.consultarPlataformasStub());
    }

    private Map<String, Object> toResumen(Expediente e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("identificador", e.getIdentificador());
        m.put("asunto", e.getAsunto());
        m.put("fechaRegistro", e.getFechaRegistro().toString());
        m.put("tipoCodigo", e.getTipoSolicitud().getCodigo());
        m.put("tipoSolicitud", e.getTipoSolicitud().getDenominacion());
        m.put("tipoPlazoBaseDias", e.getTipoSolicitud().getPlazoBaseDias());
        m.put("prioridad", e.getPrioridad().name());
        m.put("estadoCodigo", e.getCodigoEstado());
        m.put("estadoNombre", e.getNombreEstado());
        m.put("responsableActual", e.getNombreResponsableActual());
        m.put("responsableUsuario", e.getResponsableActualUsuario() != null ? e.getResponsableActualUsuario().getUsername() : null);
        m.put("responsableEquipo", e.getResponsableActualEquipo() != null ? e.getResponsableActualEquipo().getCodigo() : null);
        m.put("fechaVencimiento", e.getPlazoVigente() != null ? e.getPlazoVigente().getFechaVencimiento().toString() : null);
        return m;
    }
}
