package pe.gob.jnj.otigd.sgd.dominio.estado;

public final class FabricaEstadoExpediente {
    private FabricaEstadoExpediente() {
    }

    public static IEstadoExpediente desdeCodigo(String codigo) {
        if (codigo == null) {
            throw new IllegalArgumentException("El código de estado no puede ser nulo.");
        }
        return switch (codigo.toUpperCase()) {
            case "REGISTRADO" -> new EstadoRegistrado();
            case "EN_TRAMITE" -> new EstadoEnTramite();
            case "OBSERVADO" -> new EstadoObservado();
            case "RESUELTO" -> new EstadoResuelto();
            default -> throw new IllegalArgumentException("Estado de expediente desconocido: " + codigo);
        };
    }
}
