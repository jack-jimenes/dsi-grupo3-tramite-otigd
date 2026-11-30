package pe.gob.jnj.otigd.sgd.infraestructura.persistencia;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoEnTramite;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoObservado;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoRegistrado;
import pe.gob.jnj.otigd.sgd.dominio.estado.EstadoResuelto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Actuacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Derivacion;
import pe.gob.jnj.otigd.sgd.dominio.modelo.DocumentoAdjunto;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Equipo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Expediente;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Plazo;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Prioridad;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Rol;
import pe.gob.jnj.otigd.sgd.dominio.modelo.TipoSolicitud;
import pe.gob.jnj.otigd.sgd.dominio.modelo.UnidadSolicitante;
import pe.gob.jnj.otigd.sgd.dominio.modelo.Usuario;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IExpedienteRepository;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Carga inicial de datos ficticios del escenario académico OTIGD - JNJ (Ley 29733: sin datos personales reales).
 */
@Component
public class DatosSemillaInicializador implements ApplicationRunner {

    private final EquipoJpaRepository equipoJpa;
    private final UsuarioJpaRepository usuarioJpa;
    private final ExpedienteJpaRepository expedienteJpa;
    private final IExpedienteRepository repositorio;
    private final Clock clock;

    public DatosSemillaInicializador(
            EquipoJpaRepository equipoJpa,
            UsuarioJpaRepository usuarioJpa,
            ExpedienteJpaRepository expedienteJpa,
            IExpedienteRepository repositorio,
            Clock clock) {
        this.equipoJpa = equipoJpa;
        this.usuarioJpa = usuarioJpa;
        this.expedienteJpa = expedienteJpa;
        this.repositorio = repositorio;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (expedienteJpa.count() > 0) {
            return;
        }

        EquipoEntity eqSistemas = equipoJpa.save(new EquipoEntity("SISTEMAS", "Sistemas", "SIS"));
        EquipoEntity eqInfraSeg = equipoJpa.save(new EquipoEntity("INFRA_SEG", "Infraestructura y Seguridad de la Información", "ISI"));
        EquipoEntity eqSoporte = equipoJpa.save(new EquipoEntity("SOPORTE", "Soporte Técnico", "SOP"));

        UsuarioEntity opMesa = usuarioJpa.save(new UsuarioEntity(
                "mesa.partes", "Lucía Mendoza Paredes (Mesa de Partes)",
                "mesa.partes@jnj-simulado.gob.pe", Rol.OPERADOR_MESA_PARTES, null));
        UsuarioEntity jefeOtigd = usuarioJpa.save(new UsuarioEntity(
                "jefatura.otigd", "Carlos Huamán Quispe (Jefe OTIGD)",
                "jefatura.otigd@jnj-simulado.gob.pe", Rol.JEFATURA_OTIGD, null));
        UsuarioEntity espSistemas = usuarioJpa.save(new UsuarioEntity(
                "esp.sistemas", "Valeria Torres Vega (Esp. Sistemas)",
                "vtorres@jnj-simulado.gob.pe", Rol.EQUIPO_OTIGD, eqSistemas));
        UsuarioEntity espSeguridad = usuarioJpa.save(new UsuarioEntity(
                "esp.seguridad", "Diego Salazar Rojas (Esp. Seguridad)",
                "dsalazar@jnj-simulado.gob.pe", Rol.EQUIPO_OTIGD, eqInfraSeg));
        usuarioJpa.save(new UsuarioEntity(
                "esp.soporte", "Marco Ríos Cárdenas (Esp. Soporte)",
                "mrios@jnj-simulado.gob.pe", Rol.EQUIPO_OTIGD, eqSoporte));
        usuarioJpa.save(new UsuarioEntity(
                "unidad.solicitante", "Dirección de Selección y Nombramiento (Solicitante)",
                "dsn.solicitudes@jnj-simulado.gob.pe", Rol.UNIDAD_SOLICITANTE, null));

        LocalDate hoy = LocalDate.now(clock);

        Usuario jefeDom = toUsuario(jefeOtigd);
        Usuario sisDom = toUsuario(espSistemas);
        Usuario segDom = toUsuario(espSeguridad);
        Equipo sisEqDom = toEquipo(eqSistemas);

        Expediente exp1 = new Expediente(
                "EXP-2026-0001",
                "Solicitud de adecuación de módulo de consultas de Mesa de Partes Virtual",
                hoy.minusDays(1),
                new UnidadSolicitante("Área de Atención al Usuario y Trámite Documentario", "AAUTDA", "aautda@jnj-simulado.gob.pe"),
                new TipoSolicitud("CAMBIO_SOFTWARE", "Cambio de Software", 2),
                Prioridad.NORMAL,
                new EstadoRegistrado(),
                null,
                null,
                null,
                null,
                null,
                List.of(adjunto("informe_tecnico_001.pdf", 1.8)),
                List.of(new Actuacion(LocalDateTime.now(clock).minusDays(1), "Expediente registrado y clasificado en Mesa de Partes", "Registrado", opMesa.getNombreCompleto())),
                List.of()
        );

        Expediente exp2 = new Expediente(
                "EXP-2026-0002",
                "Evaluación de ampliación de capacidad de almacenamiento de respaldo nocturno",
                hoy.minusDays(2),
                new UnidadSolicitante("Oficina de Administración y Finanzas", "OAF", "oaf@jnj-simulado.gob.pe"),
                new TipoSolicitud("INFRAESTRUCTURA", "Infraestructura TI", 1),
                Prioridad.URGENTE,
                new EstadoEnTramite(),
                sisDom,
                sisEqDom,
                new Plazo(hoy.plusDays(1), 1),
                null,
                null,
                List.of(adjunto("requerimiento_storage.pdf", 2.4)),
                List.of(
                        new Actuacion(LocalDateTime.now(clock).minusDays(2), "Expediente registrado en Mesa de Partes", "Registrado", opMesa.getNombreCompleto()),
                        new Actuacion(LocalDateTime.now(clock).minusDays(1), "Derivado (PROV-2026-0001) a Valeria Torres Vega", "En trámite", jefeDom.getNombreCompleto())
                ),
                List.of(new Derivacion(
                        "PROV-2026-0001",
                        LocalDateTime.now(clock).minusDays(1),
                        "Evaluación técnica de infraestructura",
                        "Revisar compatibilidad con servidor de respaldos",
                        1,
                        hoy.plusDays(1),
                        jefeDom.getNombreCompleto(),
                        sisDom,
                        null,
                        Prioridad.URGENTE
                ))
        );

        Expediente exp3 = new Expediente(
                "EXP-2026-0003",
                "Revisión urgente de reglas TLS 1.3 y política de control de acceso SGSI",
                hoy,
                new UnidadSolicitante("Comité de Gobierno y Transformación Digital", "CGTD", "cgtd@jnj-simulado.gob.pe"),
                new TipoSolicitud("SEGURIDAD_INFO", "Seguridad de la Información", 1),
                Prioridad.NORMAL,
                new EstadoRegistrado(),
                null,
                null,
                null,
                null,
                null,
                List.of(adjunto("auditoria_sgsi_2026.pdf", 3.1)),
                List.of(new Actuacion(LocalDateTime.now(clock).minusHours(3), "Expediente registrado para evaluación de seguridad (ReglaPorTipo)", "Registrado", opMesa.getNombreCompleto())),
                List.of()
        );

        Expediente exp4 = new Expediente(
                "EXP-2026-0004",
                "Solicitud de habilitación de bandeja sin sustento de memorando autorizante",
                hoy.minusDays(3),
                new UnidadSolicitante("Dirección de Evaluación y Ratificación", "DER", "der@jnj-simulado.gob.pe"),
                new TipoSolicitud("SOPORTE_TECNICO", "Soporte Técnico", 2),
                Prioridad.NORMAL,
                new EstadoObservado(),
                null,
                null,
                null,
                "Falta adjuntar memorando visado por la Dirección General.",
                null,
                List.of(adjunto("solicitud_incompleta.pdf", 0.6)),
                List.of(
                        new Actuacion(LocalDateTime.now(clock).minusDays(3), "Expediente registrado", "Registrado", opMesa.getNombreCompleto()),
                        new Actuacion(LocalDateTime.now(clock).minusDays(2), "Observado: Falta adjuntar memorando visado", "Observado", opMesa.getNombreCompleto())
                ),
                List.of()
        );

        Expediente exp5 = new Expediente(
                "EXP-2026-0005",
                "Actualización de certificados de interoperabilidad en entorno de pruebas",
                hoy.minusDays(5),
                new UnidadSolicitante("Dirección General", "DG", "dg@jnj-simulado.gob.pe"),
                new TipoSolicitud("SEGURIDAD_INFO", "Seguridad de la Información", 1),
                Prioridad.URGENTE,
                new EstadoResuelto(),
                segDom,
                toEquipo(eqInfraSeg),
                new Plazo(hoy.minusDays(4), 1),
                null,
                "Certificados renovados y validados en ambiente de pruebas.",
                List.of(adjunto("acta_conformidad_cert.pdf", 1.1)),
                List.of(
                        new Actuacion(LocalDateTime.now(clock).minusDays(5), "Expediente registrado", "Registrado", opMesa.getNombreCompleto()),
                        new Actuacion(LocalDateTime.now(clock).minusDays(4), "Resuelto: Certificados renovados", "Resuelto", segDom.getNombreCompleto())
                ),
                List.of()
        );

        repositorio.guardar(exp1);
        repositorio.guardar(exp2);
        repositorio.guardar(exp3);
        repositorio.guardar(exp4);
        repositorio.guardar(exp5);
    }

    private static DocumentoAdjunto adjunto(String nombre, double tamanoMB) {
        byte[] contenido = ("Contenido simulado del documento ficticio " + nombre + " (escenario académico OTIGD-JNJ)")
                .getBytes(StandardCharsets.UTF_8);
        return DocumentoAdjunto.desdeContenido(nombre, tamanoMB, contenido);
    }

    private Equipo toEquipo(EquipoEntity e) {
        return e == null ? null : new Equipo(e.getCodigo(), e.getNombreEquipo(), e.getSiglas());
    }

    private Usuario toUsuario(UsuarioEntity u) {
        return u == null ? null : new Usuario(u.getUsername(), u.getNombreCompleto(), u.getCorreoInstitucional(), u.getRol(), toEquipo(u.getEquipo()));
    }
}
