package pe.gob.jnj.otigd.sgd.dominio.modelo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Documento adjunto del expediente con verificación de integridad SHA-256 (RNF03).
 * El prototipo no almacena archivos reales: trabaja sobre un contenido simulado de bytes.
 */
public class DocumentoAdjunto {
    private static final Pattern HEX_SHA256 = Pattern.compile("[0-9a-fA-F]{64}");

    private final String nombreArchivo;
    private final double tamanoMB;
    private final String codigoIntegridadHash;
    private final byte[] contenidoSimulado;

    public DocumentoAdjunto(String nombreArchivo, double tamanoMB, String codigoIntegridadHash) {
        this(nombreArchivo, tamanoMB, codigoIntegridadHash, null);
    }

    public DocumentoAdjunto(String nombreArchivo, double tamanoMB, String codigoIntegridadHash, byte[] contenidoSimulado) {
        this.nombreArchivo = nombreArchivo;
        this.tamanoMB = tamanoMB;
        this.codigoIntegridadHash = codigoIntegridadHash;
        this.contenidoSimulado = contenidoSimulado != null ? contenidoSimulado.clone() : null;
    }

    /**
     * Crea el adjunto calculando el hash SHA-256 a partir de su contenido.
     */
    public static DocumentoAdjunto desdeContenido(String nombreArchivo, double tamanoMB, byte[] contenido) {
        return new DocumentoAdjunto(nombreArchivo, tamanoMB, calcularHash(contenido), contenido);
    }

    public static String calcularHash(byte[] contenido) {
        if (contenido == null) {
            throw new IllegalArgumentException("El contenido del adjunto no puede ser nulo.");
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("La JVM no dispone del algoritmo SHA-256.", e);
        }
    }

    public static String calcularHash(String contenido) {
        return calcularHash(contenido.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Recalcula el SHA-256 del contenido y lo compara en tiempo constante con el hash registrado.
     */
    public boolean verificarIntegridad() {
        if (contenidoSimulado == null || codigoIntegridadHash == null
                || !HEX_SHA256.matcher(codigoIntegridadHash).matches()) {
            return false;
        }
        byte[] esperado = HexFormat.of().parseHex(codigoIntegridadHash.toLowerCase());
        byte[] calculado = HexFormat.of().parseHex(calcularHash(contenidoSimulado));
        return MessageDigest.isEqual(esperado, calculado);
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

    public byte[] getContenidoSimulado() {
        return contenidoSimulado != null ? contenidoSimulado.clone() : null;
    }
}
