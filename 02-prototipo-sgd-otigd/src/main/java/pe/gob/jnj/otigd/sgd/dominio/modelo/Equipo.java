package pe.gob.jnj.otigd.sgd.dominio.modelo;

public class Equipo {
    private final String codigo;
    private final String nombreEquipo;
    private final String siglas;

    public Equipo(String codigo, String nombreEquipo, String siglas) {
        this.codigo = codigo;
        this.nombreEquipo = nombreEquipo;
        this.siglas = siglas;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombreEquipo() {
        return nombreEquipo;
    }

    public String getSiglas() {
        return siglas;
    }
}
