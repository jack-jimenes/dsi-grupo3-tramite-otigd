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

    /**
     * RBAC del prototipo (RNF01): derivar según rol; bitácora, bandejas ajenas y simulación de fallos solo para Jefatura OTIGD.
     */
    public boolean tienePermiso(String accion) {
        if (rol == null || accion == null) {
            return false;
        }
        return switch (accion.toUpperCase()) {
            case "DERIVAR" -> rol.puedeDerivar();
            case "CONSULTAR_BITACORA", "SIMULAR_FALLO", "VER_BANDEJA_AJENA" -> rol == Rol.JEFATURA_OTIGD;
            default -> true;
        };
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
