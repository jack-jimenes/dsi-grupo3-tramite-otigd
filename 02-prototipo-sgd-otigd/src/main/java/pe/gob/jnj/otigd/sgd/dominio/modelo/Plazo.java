package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Plazo {
    private final LocalDate fechaVencimiento;
    private final int diasMaximos;

    public Plazo(LocalDate fechaVencimiento, int diasMaximos) {
        this.fechaVencimiento = fechaVencimiento;
        this.diasMaximos = diasMaximos;
    }

    public long calcularDiasRestantes(LocalDate hoy) {
        return ChronoUnit.DAYS.between(hoy, fechaVencimiento);
    }

    public boolean estaVencido(LocalDate hoy) {
        return calcularDiasRestantes(hoy) < 0;
    }

    public boolean estaProximoAVencer(LocalDate hoy) {
        long restantes = calcularDiasRestantes(hoy);
        return restantes >= 0 && restantes <= 1;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public int getDiasMaximos() {
        return diasMaximos;
    }
}
