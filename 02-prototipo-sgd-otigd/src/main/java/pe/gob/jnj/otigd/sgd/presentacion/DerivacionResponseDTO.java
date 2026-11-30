package pe.gob.jnj.otigd.sgd.presentacion;

import java.time.LocalDate;
import java.util.List;

/**
 * Respuesta 201 de CU03 (API v2): proveído emitido, estado resultante, estado de la notificación (CU04)
 * y trazabilidad de los patrones aplicados (Strategy, State, Observer) con el tiempo medido.
 */
public record DerivacionResponseDTO(
        String numeroProveido,
        String idExpediente,
        String estadoActual,
        String responsableActual,
        String prioridad,
        int plazoAsignadoDias,
        LocalDate fechaVencimiento,
        NotificacionEstadoDTO notificacion,
        TrazabilidadDTO trazabilidad
) {
    public record NotificacionEstadoDTO(String estadoEntrega, int intentos) {
    }

    public record TrazabilidadDTO(String estrategiaAplicada, String estadoAnterior, String estadoNuevo,
                                  List<String> observadoresEjecutados, List<String> observadoresFallidos,
                                  long duracionMs) {
    }
}
