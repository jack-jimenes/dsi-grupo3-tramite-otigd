package pe.gob.jnj.otigd.sgd.dominio.modelo;

public class UnidadSolicitante {
    private final String nombre;
    private final String siglas;
    private final String correoContacto;

    public UnidadSolicitante(String nombre, String siglas, String correoContacto) {
        this.nombre = nombre;
        this.siglas = siglas;
        this.correoContacto = correoContacto;
    }

    public String getNombre() {
        return nombre;
    }

    public String getSiglas() {
        return siglas;
    }

    public String getCorreoContacto() {
        return correoContacto;
    }
}
