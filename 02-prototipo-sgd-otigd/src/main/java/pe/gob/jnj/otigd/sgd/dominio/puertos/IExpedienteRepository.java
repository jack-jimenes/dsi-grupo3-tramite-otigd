package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.IndicadorVencimiento;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IExpedienteRepository {
    Optional<Expediente> buscarPorId(String identificador);

    Expediente guardar(Expediente expediente);

    List<Expediente> listarTodos();

    Optional<Usuario> buscarUsuarioPorUsername(String username);

    /**
     * Hash BCrypt de la clave del usuario (CU11). Nunca se expone fuera de la capa de aplicación.
     */
    Optional<String> obtenerHashClave(String username);

    Optional<Equipo> buscarEquipoPorCodigo(String codigo);

    List<Usuario> listarUsuarios();

    List<Equipo> listarEquipos();

    /**
     * Reserva de forma atómica el siguiente número PROV-{anio}-{0000}. Debe invocarse dentro de la
     * transacción de la derivación para que un rollback libere el número.
     */
    String siguienteNumeroProveido(int anio);

    /**
     * Identificador del expediente al que pertenece un proveído.
     */
    Optional<String> buscarIdExpedientePorProveido(String numeroProveido);

    /**
     * Lista paginada de resúmenes con filtros opcionales (null = sin filtro), ordenada por identificador.
     */
    Pagina<ResumenExpediente> buscarResumenes(FiltroResumen filtro, int pagina, int tamano);

    /**
     * Filtros de la bandeja de expedientes. hoy es la fecha de referencia para el indicador de vencimiento.
     */
    record FiltroResumen(String estadoCodigo, Prioridad prioridad, IndicadorVencimiento vencimiento, String texto,
                         LocalDate hoy) {
    }
}
