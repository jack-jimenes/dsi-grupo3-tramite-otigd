package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "equipos")
public class EquipoEntity {
    @Id
    private String codigo;
    private String nombreEquipo;
    private String siglas;

    public EquipoEntity() {}

    public EquipoEntity(String codigo, String nombreEquipo, String siglas) {
        this.codigo = codigo;
        this.nombreEquipo = nombreEquipo;
        this.siglas = siglas;
    }

    public String getCodigo() { return codigo; }
    public String getNombreEquipo() { return nombreEquipo; }
    public String getSiglas() { return siglas; }
}
