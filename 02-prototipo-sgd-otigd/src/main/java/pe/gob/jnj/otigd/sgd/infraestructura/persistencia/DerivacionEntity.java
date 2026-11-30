package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "derivaciones")
public class DerivacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_proveido", nullable = false, unique = true, length = 20)
    private String numeroProveido;
    private LocalDateTime fechaEmision;
    @Column(length = 150)
    private String tramite;
    @Column(length = 1000)
    private String indicaciones;
    private int plazoAsignadoDias;
    private LocalDate fechaVencimiento;
    private String origen;

    @ManyToOne
    @JoinColumn(name = "destinatario_usuario")
    private UsuarioEntity destinatarioUsuario;

    @ManyToOne
    @JoinColumn(name = "destinatario_equipo")
    private EquipoEntity destinatarioEquipo;

    @Enumerated(EnumType.STRING)
    private Prioridad prioridad;

    @ManyToOne
    @JoinColumn(name = "expediente_id")
    private ExpedienteEntity expediente;

    public Long getId() { return id; }
    public String getNumeroProveido() { return numeroProveido; }
    public void setNumeroProveido(String numeroProveido) { this.numeroProveido = numeroProveido; }
    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDateTime fechaEmision) { this.fechaEmision = fechaEmision; }
    public String getTramite() { return tramite; }
    public void setTramite(String tramite) { this.tramite = tramite; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public int getPlazoAsignadoDias() { return plazoAsignadoDias; }
    public void setPlazoAsignadoDias(int plazoAsignadoDias) { this.plazoAsignadoDias = plazoAsignadoDias; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public UsuarioEntity getDestinatarioUsuario() { return destinatarioUsuario; }
    public void setDestinatarioUsuario(UsuarioEntity destinatarioUsuario) { this.destinatarioUsuario = destinatarioUsuario; }
    public EquipoEntity getDestinatarioEquipo() { return destinatarioEquipo; }
    public void setDestinatarioEquipo(EquipoEntity destinatarioEquipo) { this.destinatarioEquipo = destinatarioEquipo; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public ExpedienteEntity getExpediente() { return expediente; }
    public void setExpediente(ExpedienteEntity expediente) { this.expediente = expediente; }
}
