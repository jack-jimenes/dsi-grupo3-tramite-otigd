/**
 * CU04 Notificar al destinatario: campana con el número de avisos sin leer y la vista
 * "Mis notificaciones" del usuario autenticado (incluye las dirigidas a su equipo).
 *
 * La campana se actualiza al navegar y tras cada derivación, no con un sondeo periódico:
 * cada petición renueva la sesión y un sondeo impediría que expire por inactividad.
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import {
  $, el, icono, vaciar, aviso, toast, esqueleto, cargando, estadoVacio, formatoFecha, formatoFechaHora, plural
} from './ui.js';
import { textoPrioridad, textoDias, textoLegible, cargarCatalogo } from './etiquetas.js';

const estado = {
  filtro: 'NO_LEIDAS',
  nodos: null,
  ctrl: null
};

/* =============================================================== campana */

export async function actualizarCampana() {
  const contador = $('#campana-contador');
  const enlace = $('#btn-campana');
  if (!contador || $('#app').hidden) return;
  try {
    const { datos } = await api.misNotificaciones(true);
    pintarCampana(datos.length);
  } catch (error) {
    // La campana es secundaria: si falla, se deja como estaba y el banner de red informa.
    if (!(error instanceof ErrorApi)) return;
  }

  function pintarCampana(n) {
    contador.hidden = n === 0;
    contador.textContent = n > 99 ? '99+' : String(n);
    enlace.setAttribute('aria-label', n === 0 ? 'Mis notificaciones, ninguna sin leer' : `Mis notificaciones, ${plural(n, 'sin leer', 'sin leer')}`);
  }
}

export function limpiarCampana() {
  const contador = $('#campana-contador');
  if (contador) contador.hidden = true;
}

/* ================================================================= vista */

export const vistaNotificaciones = {
  grupo: 'notificaciones',

  async montar(contenedor) {
    document.title = 'Mis notificaciones · Trámite Documentario OTIGD';
    const lista = el('div', { attrs: { id: 'lista-notificaciones' } });
    const resumen = el('p', { clase: 'text-sm text-tinta-2', attrs: { 'aria-live': 'polite' } });
    const filtros = el('div', { clase: 'flex gap-2', attrs: { role: 'group', 'aria-label': 'Mostrar' } },
      botonFiltro('NO_LEIDAS', 'Sin leer'),
      botonFiltro('TODAS', 'Todas'));

    contenedor.append(
      el('div', { clase: 'mx-auto max-w-3xl' },
        el('div', { clase: 'mb-4 flex flex-wrap items-end justify-between gap-3' },
          el('div', {},
            el('h1', { clase: 'text-2xl font-semibold', texto: 'Mis notificaciones' }),
            el('p', { clase: 'mt-1 text-sm text-tinta-2', texto: 'Avisos de derivación dirigidos a usted o a su equipo.' })),
          filtros),
        el('div', { clase: 'mb-3' }, resumen),
        lista));
    estado.nodos = { lista, resumen, filtros };
    await cargar();
  },

  desmontar() {
    estado.ctrl?.abort();
    estado.nodos = null;
  }
};

function botonFiltro(valor, texto) {
  return el('button', {
    clase: 'btn btn-secundario btn-sm filtro-chip',
    texto,
    attrs: { type: 'button', 'aria-pressed': String(estado.filtro === valor) },
    dataset: { filtro: valor },
    on: {
      click: () => {
        estado.filtro = valor;
        estado.nodos.filtros.querySelectorAll('[data-filtro]').forEach((b) => {
          b.setAttribute('aria-pressed', String(b.dataset.filtro === valor));
        });
        cargar();
      }
    }
  });
}

async function cargar() {
  const n = estado.nodos;
  if (!n) return;
  estado.ctrl?.abort();
  const ctrl = new AbortController();
  estado.ctrl = ctrl;
  vaciar(n.lista).append(cargando('Cargando notificaciones…',
    ...Array.from({ length: 3 }, () => el('div', { clase: 'tarjeta mb-3 space-y-2 p-5' },
      esqueleto('h-4 w-40'), esqueleto('h-4 w-full'), esqueleto('h-3 w-1/2')))));

  try {
    const [{ datos }] = await Promise.all([
      api.misNotificaciones(estado.filtro === 'NO_LEIDAS'),
      cargarCatalogo().catch(() => null)
    ]);
    if (ctrl.signal.aborted || !estado.nodos) return;
    pintar(datos);
  } catch (error) {
    if (!estado.nodos || (error instanceof ErrorApi && error.estado === 401)) return;
    vaciar(n.lista).append(aviso('error', 'No se pudieron cargar las notificaciones', mensajeDeError(error),
      el('button', { clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' }, on: { click: cargar } })));
  }
}

function pintar(notificaciones) {
  const n = estado.nodos;
  vaciar(n.lista);
  const sinLeer = notificaciones.filter((x) => !x.leido).length;
  n.resumen.textContent = estado.filtro === 'NO_LEIDAS'
    ? (sinLeer ? plural(sinLeer, 'notificación sin leer', 'notificaciones sin leer') : '')
    : `${plural(notificaciones.length, 'notificación', 'notificaciones')} · ${sinLeer} sin leer`;

  if (notificaciones.length === 0) {
    n.lista.append(el('div', { clase: 'tarjeta' }, estado.filtro === 'NO_LEIDAS'
      ? estadoVacio({
          icono: 'campana',
          titulo: 'No tiene notificaciones sin leer',
          mensaje: 'Cuando le deriven un expediente a usted o a su equipo, el aviso aparecerá aquí.',
          accion: { texto: 'Ver todas', fn: () => estado.nodos.filtros.querySelector('[data-filtro="TODAS"]').click() }
        })
      : estadoVacio({
          icono: 'campana',
          titulo: 'Aún no recibió notificaciones',
          mensaje: 'Los avisos de derivación dirigidos a usted o a su equipo aparecerán aquí.'
        })));
    return;
  }

  n.lista.append(el('ul', { clase: 'space-y-3' }, ...notificaciones.map(tarjeta)));
}

function tarjeta(x) {
  const marcar = x.leido ? null : el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button' }
  }, icono('check', 'h-4 w-4'), 'Marcar como leída');
  const item = el('li', { clase: x.leido ? 'tarjeta notificacion' : 'tarjeta notificacion notificacion-nueva' },
    el('div', { clase: 'flex flex-wrap items-start justify-between gap-x-4 gap-y-2 p-5' },
      el('div', { clase: 'min-w-0 flex-1' },
        el('p', { clase: 'flex flex-wrap items-center gap-2 text-xs text-tinta-2' },
          x.leido ? null : el('span', { clase: 'insignia insignia-info' }, icono('campana', 'h-3.5 w-3.5'), 'Nueva'),
          el('time', { texto: formatoFechaHora(x.fechaEmision), attrs: { datetime: x.fechaEmision } }),
          el('span', { attrs: { 'aria-hidden': 'true' }, texto: '·' }),
          el('span', { texto: `De ${x.origen}` })),
        el('p', { clase: 'mt-2 text-sm text-tinta' },
          el('a', { clase: 'enlace codigo', texto: x.idExpediente, attrs: { href: `#/expedientes/${encodeURIComponent(x.idExpediente)}` } }),
          ' — ', textoLegible(x.mensaje)),
        el('dl', { clase: 'mt-3 flex flex-wrap gap-x-5 gap-y-1 text-xs text-tinta-2' },
          parDato('Para', x.destino),
          parDato('Prioridad', textoPrioridad(x.prioridad)),
          parDato('Plazo', `${textoDias(x.plazoDias)} · vence ${formatoFecha(x.fechaVencimiento)}`),
          x.estadoEntrega === 'FALLIDA_EN_COLA' ? parDato('Entrega', 'En cola de reintento') : null)),
      marcar));

  if (marcar) {
    marcar.addEventListener('click', async () => {
      marcar.disabled = true;
      try {
        await api.marcarLeida(x.id);
        x.leido = true;
        if (estado.filtro === 'NO_LEIDAS') {
          item.remove();
          const quedan = estado.nodos.lista.querySelectorAll('li').length;
          if (quedan === 0) pintar([]);
          else estado.nodos.resumen.textContent = plural(quedan, 'notificación sin leer', 'notificaciones sin leer');
        } else {
          item.replaceWith(tarjeta(x));
        }
        toast({ tipo: 'exito', titulo: 'Notificación marcada como leída', duracion: 3000 });
        actualizarCampana();
      } catch (error) {
        marcar.disabled = false;
        if (error instanceof ErrorApi && error.estado === 401) return;
        toast({ tipo: 'error', titulo: 'No se pudo marcar como leída', mensaje: mensajeDeError(error) });
      }
    });
  }
  return item;
}

function parDato(etiqueta, valor) {
  return el('div', { clase: 'flex gap-1' },
    el('dt', { clase: 'font-semibold', texto: `${etiqueta}:` }),
    el('dd', {}, valor));
}
