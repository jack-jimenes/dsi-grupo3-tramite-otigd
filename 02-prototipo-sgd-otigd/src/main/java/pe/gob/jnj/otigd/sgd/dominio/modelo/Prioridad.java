package pe.gob.jnj.otigd.sgd.dominio.modelo;

/**
 * Nivel de urgencia normativa adoptado de la Directiva para la Gestión Documental (Res. 166-2026-DG-JNJ).
 */
public enum Prioridad {
    MUY_URGENTE(0, "Muy urgente (en el día)"),
    URGENTE(1, "Urgente (hasta 1 día hábil)"),
    NORMAL(2, "Normal (hasta 2 días hábiles)");

    /** Mayor plazo admitido por cualquier prioridad; límite de validación del formulario de proveído. */
    public static final int PLAZO_MAXIMO_GLOBAL_DIAS = 2;

    private final int plazoMaximoDias;
    private final String etiqueta;

    Prioridad(int plazoMaximoDias, String etiqueta) {
        this.plazoMaximoDias = plazoMaximoDias;
        this.etiqueta = etiqueta;
    }

    public int getPlazoMaximoDias() {
        return plazoMaximoDias;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
