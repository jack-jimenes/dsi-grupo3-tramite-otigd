package pe.gob.jnj.otigd.sgd.presentacion;

import java.time.LocalDate;

public record DerivacionResponseDTO(
        String identificadorExpediente,
        String estadoActual,
        String numeroProveido,
        String responsableActual,
        String prioridad,
        int plazoAsignadoDias,
        LocalDate fechaVencimiento,
        String estrategiaAplicada,
        String mensaje
) {
}
