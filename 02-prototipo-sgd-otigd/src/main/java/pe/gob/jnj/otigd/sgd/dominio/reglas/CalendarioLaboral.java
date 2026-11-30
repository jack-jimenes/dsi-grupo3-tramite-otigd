package pe.gob.jnj.otigd.sgd.dominio.reglas;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/**
 * Calendario de días hábiles para el cómputo de plazos (Directiva de Gestión Documental, RF06):
 * excluye sábados, domingos y los feriados nacionales configurados.
 */
public final class CalendarioLaboral {

    private static final CalendarioLaboral SIN_FERIADOS = new CalendarioLaboral(Set.of());

    private final Set<LocalDate> feriados;

    public CalendarioLaboral(Collection<LocalDate> feriados) {
        this.feriados = Set.copyOf(feriados);
    }

    /**
     * Calendario que solo descuenta fines de semana (comportamiento por defecto de las estrategias).
     */
    public static CalendarioLaboral sinFeriados() {
        return SIN_FERIADOS;
    }

    public boolean esDiaHabil(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY && !feriados.contains(fecha);
    }

    /**
     * Suma días hábiles a una fecha base. Con 0 días el plazo vence la misma fecha base ("en el día").
     */
    public LocalDate sumarDiasHabiles(LocalDate fechaBase, int diasHabiles) {
        LocalDate fecha = fechaBase;
        int restantes = Math.max(0, diasHabiles);
        while (restantes > 0) {
            fecha = fecha.plusDays(1);
            if (esDiaHabil(fecha)) {
                restantes--;
            }
        }
        return fecha;
    }

    public Set<LocalDate> getFeriados() {
        return new TreeSet<>(feriados);
    }
}
