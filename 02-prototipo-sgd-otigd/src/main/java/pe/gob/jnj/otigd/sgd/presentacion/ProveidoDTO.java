package pe.gob.jnj.otigd.sgd.presentacion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;

/**
 * DTO de entrada para CU03 (soporta destino Usuario o Equipo y validación en tiempo real RNF09).
 * Los límites de longitud coinciden con las columnas de la base de datos (B16).
 */
public class ProveidoDTO {

    public enum TipoDestino { USUARIO, EQUIPO }

    @NotNull(message = "El tipo de destino (USUARIO o EQUIPO) es obligatorio.")
    private TipoDestino tipoDestino;

    @NotBlank(message = "El código o usuario destinatario es obligatorio.")
    @Size(max = 64, message = "El destinatario admite hasta 64 caracteres.")
    private String codigoDestino;

    @NotBlank(message = "El trámite del proveído es obligatorio.")
    @Size(max = 150, message = "El trámite admite hasta 150 caracteres.")
    private String tramite;

    @NotNull(message = "La prioridad es obligatoria.")
    private Prioridad prioridad;

    @NotBlank(message = "Las indicaciones son obligatorias.")
    @Size(max = 1000, message = "Las indicaciones admiten hasta 1000 caracteres.")
    private String indicaciones;

    @NotNull(message = "El plazo en días hábiles es obligatorio.")
    @Min(value = 0, message = "El plazo en días hábiles no puede ser negativo.")
    @Max(value = Prioridad.PLAZO_MAXIMO_GLOBAL_DIAS,
            message = "El plazo no puede superar " + Prioridad.PLAZO_MAXIMO_GLOBAL_DIAS + " días hábiles.")
    private Integer plazoDias;

    private boolean conformidadSimulada;

    public TipoDestino getTipoDestino() { return tipoDestino; }
    public void setTipoDestino(TipoDestino tipoDestino) { this.tipoDestino = tipoDestino; }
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
