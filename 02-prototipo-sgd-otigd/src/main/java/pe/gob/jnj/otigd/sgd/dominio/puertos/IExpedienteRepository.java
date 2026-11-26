package pe.gob.jnj.otigd.sgd.dominio.puertos;

import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;

import java.util.List;
import java.util.Optional;

public interface IExpedienteRepository {
    Optional<Expediente> buscarPorId(String identificador);

    Expediente guardar(Expediente expediente);

    List<Expediente> listarTodos();

    Optional<Usuario> buscarUsuarioPorUsername(String username);

    Optional<Equipo> buscarEquipoPorCodigo(String codigo);

    List<Usuario> listarUsuarios();

    List<Equipo> listarEquipos();

    long contarDerivaciones();
}
