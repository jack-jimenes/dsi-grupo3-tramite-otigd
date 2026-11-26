package pe.gob.jnj.otigd.sgd.dominio.modelo;

public class Usuario {
    private final String username;
    private final String nombreCompleto;
    private final String correoInstitucional;
    private final Rol rol;
    private final Equipo equipo;

    public Usuario(String username, String nombreCompleto, String correoInstitucional, Rol rol, Equipo equipo) {
        this.username = username;
        this.nombreCompleto = nombreCompleto;
        this.correoInstitucional = correoInstitucional;
        this.rol = rol;
        this.equipo = equipo;
    }

    public boolean tienePermiso(String accion) {
        if ("DERIVAR".equalsIgnoreCase(accion)) {
            return rol != null && rol.puedeDerivar();
        }
        return rol != null;
    }

    public String getUsername() {
        return username;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getCorreoInstitucional() {
        return correoInstitucional;
    }

    public Rol getRol() {
        return rol;
    }

    public Equipo getEquipo() {
        return equipo;
    }
}
