package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones", indexes = {
        @Index(name = "ix_notificacion_proveido", columnList = "numero_proveido")
})
public class NotificacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String idExpediente;
    private String origen;
    private String destino;
    private String codigoDestino;

    @Column(name = "numero_proveido", length = 20)
    private String numeroProveido;

    @Enumerated(EnumType.STRING)
    private Prioridad prioridad;

    private int plazoDias;
    private LocalDate fechaVencimiento;
    @Column(length = 600)
    private String mensaje;
    private LocalDateTime fechaEmision;
    private boolean leido;
    private String estadoEntrega;
    private int intentos;

    public Long getId() { return id; }
    public String getIdExpediente() { return idExpediente; }
    public void setIdExpediente(String idExpediente) { this.idExpediente = idExpediente; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }
    public String getCodigoDestino() { return codigoDestino; }
    public void setCodigoDestino(String codigoDestino) { this.codigoDestino = codigoDestino; }
    public String getNumeroProveido() { return numeroProveido; }
    public void setNumeroProveido(String numeroProveido) { this.numeroProveido = numeroProveido; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public int getPlazoDias() { return plazoDias; }
    public void setPlazoDias(int plazoDias) { this.plazoDias = plazoDias; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDateTime fechaEmision) { this.fechaEmision = fechaEmision; }
    public boolean isLeido() { return leido; }
    public void setLeido(boolean leido) { this.leido = leido; }
    public String getEstadoEntrega() { return estadoEntrega; }
    public void setEstadoEntrega(String estadoEntrega) { this.estadoEntrega = estadoEntrega; }
    public int getIntentos() { return intentos; }
    public void setIntentos(int intentos) { this.intentos = intentos; }
}
