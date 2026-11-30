package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.IndicadorVencimiento;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

import java.time.LocalDate;

/**
 * Proyección de lectura para la lista de expedientes (B9): solo columnas escalares, sin cargar el agregado completo.
 */
public record ResumenExpediente(
        String identificador,
        Long version,
        String asunto,
        String tipoCodigo,
        String tipoDenominacion,
        String estadoCodigo,
        Prioridad prioridad,
        String responsableActual,
        LocalDate fechaVencimiento,
        IndicadorVencimiento indicadorVencimiento
) {
}
