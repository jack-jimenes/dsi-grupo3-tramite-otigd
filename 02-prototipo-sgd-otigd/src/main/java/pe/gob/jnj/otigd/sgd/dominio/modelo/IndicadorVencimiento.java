package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDate;

/**
 * Semáforo de plazo del expediente para la bandeja (RF06). Un expediente resuelto o sin plazo asignado no vence.
 */
public enum IndicadorVencimiento {
    EN_PLAZO,
    VENCE_HOY,
    VENCIDO,
    SIN_PLAZO;

    public static final String ESTADO_RESUELTO = "RESUELTO";

    public static IndicadorVencimiento calcular(LocalDate fechaVencimiento, String codigoEstado, LocalDate hoy) {
        if (fechaVencimiento == null || ESTADO_RESUELTO.equalsIgnoreCase(codigoEstado)) {
            return SIN_PLAZO;
        }
        if (fechaVencimiento.isBefore(hoy)) {
            return VENCIDO;
        }
        return fechaVencimiento.isEqual(hoy) ? VENCE_HOY : EN_PLAZO;
    }
}
