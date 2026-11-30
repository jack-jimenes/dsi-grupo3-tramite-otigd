package pe.gob.jnj.otigd.sgd;

import java.util.Map;

/**
 * Claves ficticias de los usuarios sembrados (las mismas de la tabla del README). Solo para pruebas.
 */
final class UsuariosDemo {

    private static final Map<String, String> CLAVES = Map.of(
            "mesa.partes", "MesaPartes#2026",
            "jefatura.otigd", "Jefatura#2026",
            "esp.sistemas", "Sistemas#2026",
            "esp.seguridad", "Seguridad#2026",
            "esp.soporte", "Soporte#2026",
            "unidad.solicitante", "Solicitante#2026"
    );

    private UsuariosDemo() {
    }

    static String clave(String username) {
        String clave = CLAVES.get(username);
        if (clave == null) {
            throw new IllegalArgumentException("Usuario demo desconocido: " + username);
        }
        return clave;
    }
}
