package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "expedientes")
public class ExpedienteEntity {
    @Id
    private String identificador;

    @Version
    private Long version;
    private String asunto;
    private LocalDate fechaRegistro;

    private String unidadNombre;
    private String unidadSiglas;
    private String unidadCorreo;

    private String tipoCodigo;
    private String tipoDenominacion;
    private int tipoPlazoBaseDias;

    @Enumerated(EnumType.STRING)
    private Prioridad prioridad;

    private String estadoCodigo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "responsable_usuario")
    private UsuarioEntity responsableUsuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "responsable_equipo")
    private EquipoEntity responsableEquipo;

    private LocalDate fechaVencimiento;
    private Integer diasMaximosPlazo;
    private String motivoObservacion;
    private String resultadoAtencion;

    @OneToMany(mappedBy = "expediente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DocumentoAdjuntoEntity> adjuntos = new ArrayList<>();

    @OneToMany(mappedBy = "expediente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<ActuacionEntity> actuaciones = new ArrayList<>();

    @OneToMany(mappedBy = "expediente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<DerivacionEntity> derivaciones = new ArrayList<>();

    public Long getVersion() { return version; }
    public String getIdentificador() { return identificador; }
    public void setIdentificador(String identificador) { this.identificador = identificador; }
    public String getAsunto() { return asunto; }
    public void setAsunto(String asunto) { this.asunto = asunto; }
    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDate fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public String getUnidadNombre() { return unidadNombre; }
    public void setUnidadNombre(String unidadNombre) { this.unidadNombre = unidadNombre; }
    public String getUnidadSiglas() { return unidadSiglas; }
    public void setUnidadSiglas(String unidadSiglas) { this.unidadSiglas = unidadSiglas; }
    public String getUnidadCorreo() { return unidadCorreo; }
    public void setUnidadCorreo(String unidadCorreo) { this.unidadCorreo = unidadCorreo; }
    public String getTipoCodigo() { return tipoCodigo; }
    public void setTipoCodigo(String tipoCodigo) { this.tipoCodigo = tipoCodigo; }
    public String getTipoDenominacion() { return tipoDenominacion; }
    public void setTipoDenominacion(String tipoDenominacion) { this.tipoDenominacion = tipoDenominacion; }
    public int getTipoPlazoBaseDias() { return tipoPlazoBaseDias; }
    public void setTipoPlazoBaseDias(int tipoPlazoBaseDias) { this.tipoPlazoBaseDias = tipoPlazoBaseDias; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public String getEstadoCodigo() { return estadoCodigo; }
    public void setEstadoCodigo(String estadoCodigo) { this.estadoCodigo = estadoCodigo; }
    public UsuarioEntity getResponsableUsuario() { return responsableUsuario; }
    public void setResponsableUsuario(UsuarioEntity responsableUsuario) { this.responsableUsuario = responsableUsuario; }
    public EquipoEntity getResponsableEquipo() { return responsableEquipo; }
    public void setResponsableEquipo(EquipoEntity responsableEquipo) { this.responsableEquipo = responsableEquipo; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public Integer getDiasMaximosPlazo() { return diasMaximosPlazo; }
    public void setDiasMaximosPlazo(Integer diasMaximosPlazo) { this.diasMaximosPlazo = diasMaximosPlazo; }
    public String getMotivoObservacion() { return motivoObservacion; }
    public void setMotivoObservacion(String motivoObservacion) { this.motivoObservacion = motivoObservacion; }
    public String getResultadoAtencion() { return resultadoAtencion; }
    public void setResultadoAtencion(String resultadoAtencion) { this.resultadoAtencion = resultadoAtencion; }
    public List<DocumentoAdjuntoEntity> getAdjuntos() { return adjuntos; }
    public List<ActuacionEntity> getActuaciones() { return actuaciones; }
    public List<DerivacionEntity> getDerivaciones() { return derivaciones; }
}
