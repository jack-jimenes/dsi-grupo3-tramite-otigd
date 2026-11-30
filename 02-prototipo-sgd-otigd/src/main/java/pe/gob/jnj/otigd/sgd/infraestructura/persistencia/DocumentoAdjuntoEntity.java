package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "documentos_adjuntos")
public class DocumentoAdjuntoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombreArchivo;
    private double tamanoMB;
    private String codigoIntegridadHash;

    @Column(length = 4096)
    private byte[] contenidoSimulado;

    @ManyToOne
    @JoinColumn(name = "expediente_id")
    private ExpedienteEntity expediente;

    public Long getId() { return id; }
    public String getNombreArchivo() { return nombreArchivo; }
    public void setNombreArchivo(String nombreArchivo) { this.nombreArchivo = nombreArchivo; }
    public double getTamanoMB() { return tamanoMB; }
    public void setTamanoMB(double tamanoMB) { this.tamanoMB = tamanoMB; }
    public String getCodigoIntegridadHash() { return codigoIntegridadHash; }
    public void setCodigoIntegridadHash(String codigoIntegridadHash) { this.codigoIntegridadHash = codigoIntegridadHash; }
    public byte[] getContenidoSimulado() { return contenidoSimulado; }
    public void setContenidoSimulado(byte[] contenidoSimulado) { this.contenidoSimulado = contenidoSimulado; }
    public ExpedienteEntity getExpediente() { return expediente; }
    public void setExpediente(ExpedienteEntity expediente) { this.expediente = expediente; }
}
