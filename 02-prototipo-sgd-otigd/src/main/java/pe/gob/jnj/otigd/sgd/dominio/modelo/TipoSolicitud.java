package pe.gob.jnj.otigd.sgd.dominio.modelo;

public class TipoSolicitud {
    private final String codigo;
    private final String denominacion;
    private final int plazoBaseDias;

    public TipoSolicitud(String codigo, String denominacion, int plazoBaseDias) {
        this.codigo = codigo;
        this.denominacion = denominacion;
        this.plazoBaseDias = plazoBaseDias;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDenominacion() {
        return denominacion;
    }

    public int getPlazoBaseDias() {
        return plazoBaseDias;
    }
}
