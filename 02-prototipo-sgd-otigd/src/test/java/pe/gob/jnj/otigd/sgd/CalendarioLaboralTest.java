package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pe.gob.jnj.otigd.sgd.dominio.reglas.CalendarioLaboral;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorPrioridad;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorTipo;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Días hábiles con feriados nacionales (B11, RF06): el plazo salta fines de semana y feriados configurados.
 */
@SpringBootTest
class CalendarioLaboralTest {

    @Autowired
    private CalendarioLaboral calendario;

    @Autowired
    private SelectorEstrategiaDerivacion selector;

    @Test
    @DisplayName("CAL01: el calendario de la aplicación carga los 16 feriados de 2026 y los 16 de 2027 del .yml")
    void cargaFeriadosConfigurados() {
        assertThat(calendario.getFeriados()).hasSize(32)
                .contains(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 9), LocalDate.of(2027, 3, 25));
        assertThat(calendario.esDiaHabil(LocalDate.of(2026, 12, 8))).isFalse();
        assertThat(calendario.esDiaHabil(LocalDate.of(2026, 12, 10))).isTrue();
    }

    @Test
    @DisplayName("CAL02: lunes 07/12/2026 + 1 día hábil salta 8 y 9 de diciembre y vence el jueves 10")
    void saltaFeriadosConsecutivos() {
        assertThat(calendario.sumarDiasHabiles(LocalDate.of(2026, 12, 7), 1)).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    @DisplayName("CAL03: miércoles 01/04/2026 + 1 día hábil salta Semana Santa y el fin de semana y vence el lunes 6")
    void saltaSemanaSantaYFinDeSemana() {
        assertThat(calendario.sumarDiasHabiles(LocalDate.of(2026, 4, 1), 1)).isEqualTo(LocalDate.of(2026, 4, 6));
    }

    @Test
    @DisplayName("CAL04: con 0 días el plazo vence en el día, aunque sea feriado; sin feriados solo se saltan fines de semana")
    void ceroDiasYCalendarioSinFeriados() {
        assertThat(calendario.sumarDiasHabiles(LocalDate.of(2026, 12, 8), 0)).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(CalendarioLaboral.sinFeriados().sumarDiasHabiles(LocalDate.of(2026, 12, 7), 1))
                .isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(new CalendarioLaboral(List.of()).getFeriados()).isEmpty();
    }

    @Test
    @DisplayName("CAL05: las dos estrategias del contexto usan el calendario con feriados")
    void estrategiasUsanElCalendario() {
        assertThat(new ReglaPorPrioridad(calendario).calcularFechaVencimiento(LocalDate.of(2026, 7, 27), 1))
                .isEqualTo(LocalDate.of(2026, 7, 30));
        assertThat(new ReglaPorTipo(calendario).getCalendarioLaboral()).isSameAs(calendario);
        assertThat(selector).isNotNull();
        assertThat(new ReglaPorPrioridad().getCalendarioLaboral().getFeriados()).isEmpty();
    }
}
