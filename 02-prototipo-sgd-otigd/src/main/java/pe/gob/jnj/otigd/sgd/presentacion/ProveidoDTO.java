package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

/**
 * DTO de entrada para CU03 (soporta destino Usuario o Equipo y validación en tiempo real RNF09).
 */
public class ProveidoDTO {

    @NotBlank(message = "El tipo de destino (USUARIO o EQUIPO) es obligatorio.")
    private String tipoDestino;

    @NotBlank(message = "El código o usuario destinatario es obligatorio.")
    private String codigoDestino;

    @NotBlank(message = "El trámite del proveído es obligatorio.")
    private String tramite;

    @NotNull(message = "La prioridad es obligatoria.")
    private Prioridad prioridad;

    @NotBlank(message = "Las indicaciones son obligatorias.")
    private String indicaciones;

    @NotNull(message = "El plazo en días hábiles es obligatorio.")
    private Integer plazoDias;

    private boolean conformidadSimulada;

    public String getTipoDestino() { return tipoDestino; }
    public void setTipoDestino(String tipoDestino) { this.tipoDestino = tipoDestino; }
    public String getCodigoDestino() { return codigoDestino; }
    public void setCodigoDestino(String codigoDestino) { this.codigoDestino = codigoDestino; }
    public String getTramite() { return tramite; }
    public void setTramite(String tramite) { this.tramite = tramite; }
    public Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Prioridad prioridad) { this.prioridad = prioridad; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public Integer getPlazoDias() { return plazoDias; }
    public void setPlazoDias(Integer plazoDias) { this.plazoDias = plazoDias; }
    public boolean isConformidadSimulada() { return conformidadSimulada; }
    public void setConformidadSimulada(boolean conformidadSimulada) { this.conformidadSimulada = conformidadSimulada; }
}
