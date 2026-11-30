package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Contador anual de proveídos. Se bloquea con PESSIMISTIC_WRITE dentro de la transacción de derivación (B3).
 */
@Entity
@Table(name = "contador_proveido")
public class ContadorProveidoEntity {
    @Id
    private Integer anio;

    @Column(name = "ultimo_numero", nullable = false)
    private int ultimoNumero;

    protected ContadorProveidoEntity() {
    }

    public int incrementar() {
        return ++ultimoNumero;
    }

    public Integer getAnio() { return anio; }
    public int getUltimoNumero() { return ultimoNumero; }
}
