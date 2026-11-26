package pe.gob.jnj.otigd.sgd.dominio.modelo;

public class DocumentoAdjunto {
    private final String nombreArchivo;
    private final double tamanoMB;
    private final String codigoIntegridadHash;

    public DocumentoAdjunto(String nombreArchivo, double tamanoMB, String codigoIntegridadHash) {
        this.nombreArchivo = nombreArchivo;
        this.tamanoMB = tamanoMB;
        this.codigoIntegridadHash = codigoIntegridadHash;
    }

    public boolean verificarIntegridad() {
        return codigoIntegridadHash != null && codigoIntegridadHash.length() == 64;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public double getTamanoMB() {
        return tamanoMB;
    }

    public String getCodigoIntegridadHash() {
        return codigoIntegridadHash;
    }
}
