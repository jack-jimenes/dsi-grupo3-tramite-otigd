package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;

@Entity
@Table(name = "usuarios")
public class UsuarioEntity {
    @Id
    private String username;
    private String nombreCompleto;
    private String correoInstitucional;

    @Column(name = "clave_hash", length = 60)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    @ManyToOne
    @JoinColumn(name = "equipo_codigo")
    private EquipoEntity equipo;

    public UsuarioEntity() {}

    public UsuarioEntity(String username, String nombreCompleto, String correoInstitucional, Rol rol, EquipoEntity equipo) {
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.correoInstitucional = correoInstitucional;
        this.rol = rol;
        this.equipo = equipo;
    }

    public String getUsername() { return username; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getCorreoInstitucional() { return correoInstitucional; }
    public Rol getRol() { return rol; }
    public EquipoEntity getEquipo() { return equipo; }
    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
}
