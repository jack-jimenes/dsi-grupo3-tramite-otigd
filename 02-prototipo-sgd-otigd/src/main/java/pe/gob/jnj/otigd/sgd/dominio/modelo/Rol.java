package pe.gob.jnj.otigd.sgd.dominio.modelo;

/**
 * Roles autorizados dentro del escenario académico OTIGD - JNJ (RNF01).
 */
public enum Rol {
    OPERADOR_MESA_PARTES(true),
    JEFATURA_OTIGD(true),
    EQUIPO_OTIGD(true),
    UNIDAD_SOLICITANTE(false);

    private final boolean habilitadoDerivar;

    Rol(boolean habilitadoDerivar) {
        this.habilitadoDerivar = habilitadoDerivar;
    }

    public boolean puedeDerivar() {
        return habilitadoDerivar;
    }
}
