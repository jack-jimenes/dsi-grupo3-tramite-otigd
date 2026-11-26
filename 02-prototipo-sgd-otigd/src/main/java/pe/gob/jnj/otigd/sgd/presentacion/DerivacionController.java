package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.jnj.otigd.sgd.aplicacion.AuthService;
import pe.gob.jnj.otigd.sgd.aplicacion.DerivacionService;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;

import java.util.Map;

/**
 * Controlador REST del vertical slice CU03: Derivar expediente.
 */
@RestController
@RequestMapping("/api")
public class DerivacionController {

    private final DerivacionService derivacionService;
    private final AuthService authService;
    private final INotificador notificador;

    public DerivacionController(
            DerivacionService derivacionService,
            AuthService authService,
            INotificador notificador) {
        this.derivacionService = derivacionService;
        this.authService = authService;
        this.notificador = notificador;
    }

    @PostMapping("/expedientes/{id}/derivar")
    public ResponseEntity<DerivacionResponseDTO> derivar(
            @PathVariable("id") String idExpediente,
            @Valid @RequestBody ProveidoDTO dto,
            @RequestHeader(value = "X-Session-Token", required = false) String token,
            HttpServletRequest request) {

        String ip = request.getRemoteAddr();
        Usuario actor = authService.validarSesion(token, ip);

        DerivacionService.SolicitudDerivacionCommand comando = new DerivacionService.SolicitudDerivacionCommand(
                dto.getTipoDestino(),
                dto.getCodigoDestino(),
                dto.getTramite(),
                dto.getPrioridad(),
                dto.getIndicaciones(),
                dto.getPlazoDias(),
                dto.isConformidadSimulada()
        );

        DerivacionService.ResultadoDerivacion resultado = derivacionService.derivarExpediente(
                idExpediente, comando, actor, ip
        );

        return ResponseEntity.ok(new DerivacionResponseDTO(
                resultado.expediente().getIdentificador(),
                resultado.expediente().getNombreEstado(),
                resultado.derivacion().getNumeroProveido(),
                resultado.expediente().getNombreResponsableActual(),
                resultado.derivacion().getPrioridad().name(),
                resultado.derivacion().getPlazoAsignadoDias(),
                resultado.derivacion().getFechaVencimiento(),
                resultado.estrategiaAplicada(),
                "Expediente derivado correctamente mediante " + resultado.estrategiaAplicada() + "."
        ));
    }

    @PostMapping("/notificaciones/simular-fallo")
    public ResponseEntity<Map<String, Object>> configurarFalloNotificador(@RequestParam("activo") boolean activo) {
        notificador.setSimularFallo(activo);
        return ResponseEntity.ok(Map.of(
                "simularFallo", notificador.isSimularFallo(),
                "mensaje", activo
                        ? "Modo de fallo simulado ACTIVADO (demostración flujo excepción 7a)."
                        : "Modo de fallo simulado DESACTIVADO (entrega normal)."
        ));
    }
}
