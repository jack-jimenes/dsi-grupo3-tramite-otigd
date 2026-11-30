package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.stereotype.Repository;
import pe.gob.jnj.otigd.sgd.dominio.estado.FabricaEstadoExpediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Actuacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.TipoSolicitud;
import pe.gob.jnj.otigd.sgd.dominio.modelo.UnidadSolicitante;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.util.List;
import java.util.Optional;

/**
 * Adaptador JPA que implementa el puerto IExpedienteRepository del dominio.
 */
@Repository
public class ExpedienteRepositoryImpl implements IExpedienteRepository {

    private final ExpedienteJpaRepository expedienteJpa;
    private final UsuarioJpaRepository usuarioJpa;
    private final EquipoJpaRepository equipoJpa;

    public ExpedienteRepositoryImpl(
            ExpedienteJpaRepository expedienteJpa,
            UsuarioJpaRepository usuarioJpa,
            EquipoJpaRepository equipoJpa) {
        this.expedienteJpa = expedienteJpa;
        this.usuarioJpa = usuarioJpa;
        this.equipoJpa = equipoJpa;
    }

    @Override
    public Optional<Expediente> buscarPorId(String identificador) {
        return expedienteJpa.findById(identificador).map(this::toDomain);
    }

    @Override
    public Expediente guardar(Expediente expediente) {
        ExpedienteEntity entity = expedienteJpa.findById(expediente.getIdentificador())
                .orElseGet(ExpedienteEntity::new);
        mapToEntity(expediente, entity);
        ExpedienteEntity saved = expedienteJpa.saveAndFlush(entity);
        return toDomain(saved);
    }

    @Override
    public List<Expediente> listarTodos() {
        return expedienteJpa.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Usuario> buscarUsuarioPorUsername(String username) {
        return usuarioJpa.findById(username).map(this::toDomainUsuario);
    }

    @Override
    public Optional<String> obtenerHashClave(String username) {
        return usuarioJpa.findById(username).map(UsuarioEntity::getClaveHash);
    }

    @Override
    public Optional<Equipo> buscarEquipoPorCodigo(String codigo) {
        return equipoJpa.findById(codigo).map(this::toDomainEquipo);
    }

    @Override
    public List<Usuario> listarUsuarios() {
        return usuarioJpa.findAll().stream().map(this::toDomainUsuario).toList();
    }

    @Override
    public List<Equipo> listarEquipos() {
        return equipoJpa.findAll().stream().map(this::toDomainEquipo).toList();
    }

    @Override
    public long contarDerivaciones() {
        return expedienteJpa.contarDerivacionesTotales();
    }

    private Equipo toDomainEquipo(EquipoEntity e) {
        if (e == null) return null;
        return new Equipo(e.getCodigo(), e.getNombreEquipo(), e.getSiglas());
    }

    private Usuario toDomainUsuario(UsuarioEntity u) {
        if (u == null) return null;
        return new Usuario(
                u.getUsername(),
                u.getNombreCompleto(),
                u.getCorreoInstitucional(),
                u.getRol(),
                toDomainEquipo(u.getEquipo())
        );
    }

    private Expediente toDomain(ExpedienteEntity e) {
        Plazo plazo = (e.getFechaVencimiento() != null && e.getDiasMaximosPlazo() != null)
                ? new Plazo(e.getFechaVencimiento(), e.getDiasMaximosPlazo())
                : null;

        List<DocumentoAdjunto> adjuntos = e.getAdjuntos().stream()
                .map(a -> new DocumentoAdjunto(a.getNombreArchivo(), a.getTamanoMB(), a.getCodigoIntegridadHash(), a.getContenidoSimulado()))
                .toList();

        List<Actuacion> actuaciones = e.getActuaciones().stream()
                .map(a -> new Actuacion(a.getFechaHora(), a.getDescripcionAccion(), a.getEstadoResultante(), a.getUsuarioResponsable()))
                .toList();

        List<Derivacion> derivaciones = e.getDerivaciones().stream()
                .map(d -> new Derivacion(
                        d.getNumeroProveido(),
                        d.getFechaEmision(),
                        d.getTramite(),
                        d.getIndicaciones(),
                        d.getPlazoAsignadoDias(),
                        d.getFechaVencimiento(),
                        d.getOrigen(),
                        toDomainUsuario(d.getDestinatarioUsuario()),
                        toDomainEquipo(d.getDestinatarioEquipo()),
                        d.getPrioridad()
                ))
                .toList();

        return new Expediente(
                e.getIdentificador(),
                e.getAsunto(),
                e.getFechaRegistro(),
                new UnidadSolicitante(e.getUnidadNombre(), e.getUnidadSiglas(), e.getUnidadCorreo()),
                new TipoSolicitud(e.getTipoCodigo(), e.getTipoDenominacion(), e.getTipoPlazoBaseDias()),
                e.getPrioridad(),
                FabricaEstadoExpediente.desdeCodigo(e.getEstadoCodigo()),
                toDomainUsuario(e.getResponsableUsuario()),
                toDomainEquipo(e.getResponsableEquipo()),
                plazo,
                e.getMotivoObservacion(),
                e.getResultadoAtencion(),
                adjuntos,
                actuaciones,
                derivaciones
        );
    }

    private void mapToEntity(Expediente exp, ExpedienteEntity entity) {
        entity.setIdentificador(exp.getIdentificador());
        entity.setAsunto(exp.getAsunto());
        entity.setFechaRegistro(exp.getFechaRegistro());
        entity.setUnidadNombre(exp.getUnidadSolicitante().getNombre());
        entity.setUnidadSiglas(exp.getUnidadSolicitante().getSiglas());
        entity.setUnidadCorreo(exp.getUnidadSolicitante().getCorreoContacto());
        entity.setTipoCodigo(exp.getTipoSolicitud().getCodigo());
        entity.setTipoDenominacion(exp.getTipoSolicitud().getDenominacion());
        entity.setTipoPlazoBaseDias(exp.getTipoSolicitud().getPlazoBaseDias());
        entity.setPrioridad(exp.getPrioridad());
        entity.setEstadoCodigo(exp.getCodigoEstado());
        entity.setMotivoObservacion(exp.getMotivoObservacion());
        entity.setResultadoAtencion(exp.getResultadoAtencion());

        if (exp.getPlazoVigente() != null) {
            entity.setFechaVencimiento(exp.getPlazoVigente().getFechaVencimiento());
            entity.setDiasMaximosPlazo(exp.getPlazoVigente().getDiasMaximos());
        }

        entity.setResponsableUsuario(
                exp.getResponsableActualUsuario() != null
                        ? usuarioJpa.findById(exp.getResponsableActualUsuario().getUsername()).orElse(null)
                        : null
        );
        entity.setResponsableEquipo(
                exp.getResponsableActualEquipo() != null
                        ? equipoJpa.findById(exp.getResponsableActualEquipo().getCodigo()).orElse(null)
                        : null
        );

        entity.getAdjuntos().clear();
        for (DocumentoAdjunto adj : exp.getAdjuntos()) {
            DocumentoAdjuntoEntity ae = new DocumentoAdjuntoEntity();
            ae.setNombreArchivo(adj.getNombreArchivo());
            ae.setTamanoMB(adj.getTamanoMB());
            ae.setCodigoIntegridadHash(adj.getCodigoIntegridadHash());
            ae.setContenidoSimulado(adj.getContenidoSimulado());
            ae.setExpediente(entity);
            entity.getAdjuntos().add(ae);
        }

        entity.getActuaciones().clear();
        for (Actuacion act : exp.getActuaciones()) {
            ActuacionEntity ae = new ActuacionEntity();
            ae.setFechaHora(act.getFechaHora());
            ae.setDescripcionAccion(act.getDescripcionAccion());
            ae.setEstadoResultante(act.getEstadoResultante());
            ae.setUsuarioResponsable(act.getUsuarioResponsable());
            ae.setExpediente(entity);
            entity.getActuaciones().add(ae);
        }

        entity.getDerivaciones().clear();
        for (Derivacion der : exp.getDerivaciones()) {
            DerivacionEntity de = new DerivacionEntity();
            de.setNumeroProveido(der.getNumeroProveido());
            de.setFechaEmision(der.getFechaEmision());
            de.setTramite(der.getTramite());
            de.setIndicaciones(der.getIndicaciones());
            de.setPlazoAsignadoDias(der.getPlazoAsignadoDias());
            de.setFechaVencimiento(der.getFechaVencimiento());
            de.setOrigen(der.getOrigen());
            de.setPrioridad(der.getPrioridad());
            de.setDestinatarioUsuario(
                    der.getDestinatarioUsuario() != null
                            ? usuarioJpa.findById(der.getDestinatarioUsuario().getUsername()).orElse(null)
                            : null
            );
            de.setDestinatarioEquipo(
                    der.getDestinatarioEquipo() != null
                            ? equipoJpa.findById(der.getDestinatarioEquipo().getCodigo()).orElse(null)
                            : null
            );
            de.setExpediente(entity);
            entity.getDerivaciones().add(de);
        }
    }
}
