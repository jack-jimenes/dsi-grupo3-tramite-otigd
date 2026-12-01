/**
 * Bitácora de auditoría (solo Jefatura OTIGD): paginada y filtrable por acción y usuario.
 * Para otros roles la opción no aparece en el menú y, si se entra por la dirección, se explica
 * el motivo sin consultar al servidor (que igualmente respondería 403).
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import { el, icono, vaciar, aviso, esqueleto, cargando, estadoVacio, formatoFechaHora, avatar, escalonar } from './ui.js';
import { esJefatura } from './auth.js';
import { textoLegible, cargarCatalogo } from './etiquetas.js';

const TAMANO_PAGINA = 20;

// Acciones registradas (docs/API_V2.md, 6.2) con su nombre para el usuario.
const ACCIONES = {
  LOGIN_EXITOSO: { texto: 'Inicio de sesión', clase: 'insignia insignia-neutra' },
  LOGIN_FALLIDO: { texto: 'Acceso fallido', clase: 'insignia insignia-aviso' },
  LOGIN_BLOQUEADO: { texto: 'Acceso con usuario bloqueado', clase: 'insignia insignia-error' },
  USUARIO_BLOQUEADO: { texto: 'Usuario bloqueado', clase: 'insignia insignia-error' },
  SESION_CERRADA: { texto: 'Sesión cerrada', clase: 'insignia insignia-neutra' },
  ACCESO_DENEGADO: { texto: 'Acceso denegado', clase: 'insignia insignia-error' },
  DERIVACION_EXITOSA: { texto: 'Derivación registrada', clase: 'insignia insignia-exito' },
  DERIVACION_FALLIDA: { texto: 'Derivación no completada', clase: 'insignia insignia-error' },
  OBSERVADOR_FALLIDO: { texto: 'Tarea posterior fallida', clase: 'insignia insignia-error' },
  NOTIFICACION_EN_COLA: { texto: 'Notificación en cola', clase: 'insignia insignia-aviso' },
  NOTIFICACION_REENTREGADA: { texto: 'Notificación reentregada', clase: 'insignia insignia-info' },
  NOTIFICACION_DESCARTADA: { texto: 'Notificación descartada', clase: 'insignia insignia-error' }
};

const estado = { filtros: { accion: '', usuario: '' }, pagina: 0, nodos: null, ctrl: null };

export const vistaBitacora = {
  grupo: 'bitacora',

  async montar(contenedor) {
    document.title = 'Bitácora · Trámite Documentario OTIGD';
    if (!esJefatura()) {
      pintarSinPermiso(contenedor);
      return;
    }

    const selectAccion = el('select', {
      clase: 'campo', attrs: { id: 'bit-accion' },
      on: { change: (ev) => { estado.filtros.accion = ev.target.value; estado.pagina = 0; cargar(); } }
    }, el('option', { texto: 'Todas las acciones', attrs: { value: '' } }),
    ...Object.entries(ACCIONES).map(([codigo, a]) => el('option', { texto: a.texto, attrs: { value: codigo } })));
    selectAccion.value = estado.filtros.accion;

    const inputUsuario = el('input', {
      clase: 'campo', attrs: {
        id: 'bit-usuario', type: 'text', maxlength: '64', list: 'bit-usuarios', autocomplete: 'off',
        spellcheck: 'false', placeholder: 'p. ej. mesa.partes', 'aria-describedby': 'bit-usuario-ayuda'
      }
    });
    inputUsuario.value = estado.filtros.usuario;
    const sugerencias = el('datalist', { attrs: { id: 'bit-usuarios' } });
    cargarCatalogo().then((datos) => {
      datos.destinatarios.forEach((d) => sugerencias.append(el('option', { attrs: { value: d.username } })));
    }).catch(() => { /* las sugerencias son opcionales */ });

    const form = el('form', {
      clase: 'grid grid-cols-1 items-end gap-3 border-b border-borde p-4 sm:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto]',
      attrs: { role: 'search', 'aria-label': 'Filtrar la bitácora' },
      on: {
        submit: (ev) => {
          ev.preventDefault();
          estado.filtros.usuario = inputUsuario.value.trim();
          estado.pagina = 0;
          cargar();
        }
      }
    },
      el('div', {}, el('label', { clase: 'mb-1 block text-xs font-semibold text-tinta-2', texto: 'Acción', attrs: { for: 'bit-accion' } }), selectAccion),
      el('div', {},
        el('label', { clase: 'mb-1 block text-xs font-semibold text-tinta-2', texto: 'Usuario', attrs: { for: 'bit-usuario' } }),
        inputUsuario, sugerencias,
        el('p', { clase: 'sr-only', texto: 'Nombre de usuario exacto. Pulse Filtrar para aplicar.', attrs: { id: 'bit-usuario-ayuda' } })),
      el('div', { clase: 'flex gap-2' },
        el('button', { clase: 'btn btn-primario', texto: 'Filtrar', attrs: { type: 'submit' } }),
        el('button', {
          clase: 'btn btn-fantasma', texto: 'Limpiar', attrs: { type: 'button' },
          on: {
            click: () => {
              estado.filtros = { accion: '', usuario: '' };
              estado.pagina = 0;
              selectAccion.value = '';
              inputUsuario.value = '';
              cargar();
            }
          }
        })));

    const cuerpo = el('div');
    const paginacion = el('nav', { clase: 'flex items-center justify-between gap-3 border-t border-borde px-4 py-3', attrs: { 'aria-label': 'Paginación de la bitácora' } });
    const resumen = el('p', { clase: 'codigo text-sm font-semibold text-tinta', attrs: { 'aria-live': 'polite' } });

    contenedor.append(
      el('div', { clase: 'vista-encabezado' },
        el('div', {},
          el('p', { clase: 'saludo-fecha', texto: 'Control y auditoría' }),
          el('h1', { clase: 'mt-1', texto: 'Bitácora de auditoría' }),
          el('p', { clase: 'mt-1.5 max-w-2xl text-sm text-tinta-2', texto: 'Registro inalterable de accesos y operaciones. Solo se agregan entradas; ninguna se edita ni se borra.' })),
        el('div', { clase: 'inline-flex items-center gap-2 rounded-full border border-borde bg-papel px-3 py-1.5 shadow-1' },
          icono('escudo', 'h-4 w-4 text-exito'), resumen)),
      el('div', { clase: 'tarjeta overflow-clip' }, form, cuerpo, paginacion));

    estado.nodos = { cuerpo, paginacion, resumen };
    await cargar();
  },

  desmontar() {
    estado.ctrl?.abort();
    estado.nodos = null;
  }
};

function pintarSinPermiso(contenedor) {
  contenedor.append(
    el('h1', { clase: 'sr-only', texto: 'Bitácora de auditoría' }),
    el('div', { clase: 'tarjeta mx-auto max-w-xl' },
      estadoVacio({
        icono: 'candado',
        titulo: 'La bitácora es solo para Jefatura OTIGD',
        mensaje: 'Registra los accesos y operaciones del sistema; por seguridad, su consulta está restringida. Si necesita revisar un movimiento, solicítelo a Jefatura OTIGD.',
        accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
      })));
}

async function cargar() {
  const n = estado.nodos;
  if (!n) return;
  estado.ctrl?.abort();
  const ctrl = new AbortController();
  estado.ctrl = ctrl;
  vaciar(n.cuerpo).append(cargando('Cargando bitácora…', el('div', { clase: 'space-y-3 p-4' },
    ...Array.from({ length: 6 }, () => el('div', { clase: 'flex gap-4' }, esqueleto('h-4 w-32'), esqueleto('h-4 w-24'), esqueleto('h-4 flex-1'))))));

  try {
    const [{ datos }] = await Promise.all([
      api.bitacora({ ...estado.filtros, page: estado.pagina, size: TAMANO_PAGINA }, { senal: ctrl.signal }),
      cargarCatalogo().catch(() => null)
    ]);
    if (ctrl.signal.aborted || !estado.nodos) return;
    pintar(datos);
  } catch (error) {
    if (ctrl.signal.aborted || error.name === 'AbortError' || !estado.nodos) return;
    if (error instanceof ErrorApi && error.estado === 401) return;
    if (error instanceof ErrorApi && error.estado === 403) {
      const contenedor = n.cuerpo.closest('main');
      vaciar(contenedor);
      pintarSinPermiso(contenedor);
      return;
    }
    vaciar(n.cuerpo).append(el('div', { clase: 'p-4' }, aviso('error', 'No se pudo cargar la bitácora', mensajeDeError(error),
      el('button', { clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' }, on: { click: cargar } }))));
  }
}

function pintar(pagina) {
  const n = estado.nodos;
  const { contenido = [], total = 0 } = pagina;
  n.resumen.textContent = `${total} ${total === 1 ? 'registro' : 'registros'}`;
  vaciar(n.cuerpo);
  vaciar(n.paginacion);

  if (contenido.length === 0) {
    n.cuerpo.append(estadoVacio({
      icono: 'filtro',
      titulo: 'No hay registros con esos filtros',
      mensaje: 'El filtro de usuario busca el nombre exacto (por ejemplo, mesa.partes).'
    }));
    return;
  }

  const filas = contenido.map((r, i) => {
    const a = ACCIONES[r.accion] || { texto: r.accion, clase: 'insignia insignia-neutra' };
    return escalonar(el('tr', {},
      celda('Fecha y hora', el('time', { clase: 'whitespace-nowrap', texto: formatoFechaHora(r.fechaHora), attrs: { datetime: r.fechaHora } })),
      celda('Usuario', el('span', { clase: 'inline-flex items-center gap-2' }, avatar(r.usuario, 'sm'), el('span', { clase: 'codigo whitespace-nowrap font-semibold', texto: r.usuario }))),
      celda('Acción', el('span', { clase: 'flex flex-col items-start gap-1' },
        el('span', { clase: a.clase, texto: a.texto }),
        el('span', { clase: 'codigo text-[11px] text-tinta-2', texto: r.accion }))),
      celda('Expediente', r.idExpediente && r.idExpediente !== '-'
        ? el('a', { clase: 'enlace codigo whitespace-nowrap', texto: r.idExpediente, attrs: { href: `#/expedientes/${encodeURIComponent(r.idExpediente)}` } })
        : el('span', { clase: 'text-tinta-2', texto: '—' })),
      celda('Detalle', el('span', { clase: 'break-words', texto: textoLegible(r.detalle) })),
      celda('Origen', el('span', { clase: 'codigo text-xs text-tinta-2', texto: r.direccionRed }))), i);
  });

  n.cuerpo.append(el('table', { clase: 'tabla-responsiva' },
    el('caption', { clase: 'sr-only', texto: 'Registros de la bitácora, del más reciente al más antiguo' }),
    el('thead', {}, el('tr', {}, ...['Fecha y hora', 'Usuario', 'Acción', 'Expediente', 'Detalle', 'Origen']
      .map((t) => el('th', { texto: t, attrs: { scope: 'col' } })))),
    el('tbody', {}, ...filas)));

  const ultima = Math.max(0, Math.ceil(total / TAMANO_PAGINA) - 1);
  const desde = pagina.pagina * pagina.tamano + 1;
  const ir = (p) => { estado.pagina = p; cargar(); };
  n.paginacion.append(
    el('p', { clase: 'text-xs text-tinta-2', texto: `${desde}–${desde + contenido.length - 1} de ${total}` }),
    el('div', { clase: 'flex gap-2' },
      el('button', {
        clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: estado.pagina === 0 },
        on: { click: () => ir(estado.pagina - 1) }
      }, icono('chevron-izq', 'h-4 w-4'), 'Anterior'),
      el('button', {
        clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: estado.pagina >= ultima },
        on: { click: () => ir(estado.pagina + 1) }
      }, 'Siguiente', icono('chevron-der', 'h-4 w-4'))));
}

function celda(etiqueta, contenido) {
  return el('td', { attrs: { 'data-etiqueta': etiqueta } }, contenido);
}
