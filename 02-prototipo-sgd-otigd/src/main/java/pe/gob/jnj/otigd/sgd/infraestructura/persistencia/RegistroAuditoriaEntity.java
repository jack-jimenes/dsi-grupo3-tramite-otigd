package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "bitacora_auditoria")
public class RegistroAuditoriaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String usuario;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false, updatable = false)
    private String direccionRed;

    @Column(nullable = false, updatable = false)
    private String accion;

    @Column(nullable = false, updatable = false)
    private String idExpediente;

    @Column(nullable = false, updatable = false, length = 500)
    private String detalle;

    public RegistroAuditoriaEntity() {}

    public RegistroAuditoriaEntity(String usuario, LocalDateTime fechaHora, String direccionRed, String accion, String idExpediente, String detalle) {
        this.usuario = usuario;
        this.fechaHora = fechaHora;
        this.direccionRed = direccionRed;
        this.accion = accion;
        this.idExpediente = idExpediente;
        this.detalle = detalle;
    }

    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getDireccionRed() { return direccionRed; }
    public String getAccion() { return accion; }
    public String getIdExpediente() { return idExpediente; }
    public String getDetalle() { return detalle; }
}
