package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "actuaciones")
public class ActuacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaHora;
    private String descripcionAccion;
    private String estadoResultante;
    private String usuarioResponsable;

    @ManyToOne
    @JoinColumn(name = "expediente_id")
    private ExpedienteEntity expediente;

    public Long getId() { return id; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
    public String getDescripcionAccion() { return descripcionAccion; }
    public void setDescripcionAccion(String descripcionAccion) { this.descripcionAccion = descripcionAccion; }
    public String getEstadoResultante() { return estadoResultante; }
    public void setEstadoResultante(String estadoResultante) { this.estadoResultante = estadoResultante; }
    public String getUsuarioResponsable() { return usuarioResponsable; }
    public void setUsuarioResponsable(String usuarioResponsable) { this.usuarioResponsable = usuarioResponsable; }
    public ExpedienteEntity getExpediente() { return expediente; }
    public void setExpediente(ExpedienteEntity expediente) { this.expediente = expediente; }
}
