/**
 * Trámites que siguen a la bandeja, cada uno en su propia sección del menú:
 *   #/derivacion   Derivar expediente (CU03): los expedientes que el usuario puede derivar.
 *                  "Derivar" abre el espacio de derivación con el proveído.
 *   #/seguimiento  Seguimiento de plazos: vencidos, que vencen hoy y en plazo, en días hábiles.
 * Ambas pantallas leen GET /api/expedientes; la derivación lee además el detalle del expediente.
 */
import { api, mensajeDeError } from './api.js';
import { el, icono, vaciar, aviso, esqueleto, cargando, estadoVacio, escalonar, formatoFecha, plural, encabezadoPagina } from './ui.js';
import { insigniaEstado, textoPrioridad, plazoRelativo, responsableVisible } from './etiquetas.js';
import { abrirDerivacion } from './derivacion.js';

async function listaCompleta(signal) {
  const { datos } = await api.expedientes({ page: 0, size: 100 }, { senal: signal });
  return datos.contenido || [];
}

function esqueletoTarjetas(n = 3) {
  return cargando('Cargando expedientes…', el('div', { clase: 'tramite-rejilla' },
    ...Array.from({ length: n }, () => el('div', { clase: 'tarjeta p-6' },
      esqueleto('h-5 w-28 rounded-full'), esqueleto('mt-4 h-5 w-40'), esqueleto('mt-3 h-4 w-full'), esqueleto('mt-2 h-4 w-2/3'), esqueleto('mt-6 h-10 w-32')))));
}

/* ============================================================ derivación */

const derivar = { ctrl: null, nodo: null };

export const vistaDerivacion = {
  async montar(contenedor, { signal }) {
    document.title = 'Derivar expediente · Trámite Documentario OTIGD';
    derivar.nodo = el('div', { clase: 'pagina pagina-derivacion' },
      encabezadoPagina({
        titulo: 'Derivar expediente',
        id: 'titulo-derivacion',
        descripcion: 'Elija un expediente registrado o en trámite para emitir su proveído con prioridad, plazo y destinatario.'
      }),
      el('div', { attrs: { id: 'derivacion-lista' } }, esqueletoTarjetas()));
    contenedor.append(derivar.nodo);
    await cargarDerivables(signal);
  },
  desmontar() {
    derivar.nodo = null;
  }
};

async function cargarDerivables(signal) {
  const destino = derivar.nodo?.querySelector('#derivacion-lista');
  if (!destino) return;
  let expedientes;
  try {
    expedientes = await listaCompleta(signal);
  } catch (error) {
    if (signal?.aborted || error.name === 'AbortError' || error.estado === 401) return;
    vaciar(destino).append(aviso('error', 'No se pudo cargar la lista', mensajeDeError(error)));
    return;
  }
  if (!derivar.nodo) return;
  const derivables = expedientes.filter((e) => e.derivable);
  if (derivables.length === 0) {
    // Si ningún expediente abierto es derivable por el rol, se explica el motivo que da el servidor.
    const motivo = expedientes.find((e) => e.motivoNoDerivable && /rol|permiso/i.test(e.motivoNoDerivable))?.motivoNoDerivable;
    vaciar(destino).append(el('div', { clase: 'tarjeta' }, estadoVacio({
      icono: motivo ? 'candado' : 'enviar',
      titulo: motivo ? 'Su rol no deriva expedientes' : 'No hay expedientes por derivar',
      mensaje: motivo || 'Los expedientes observados o resueltos no se derivan. Cuando llegue uno nuevo aparecerá aquí.',
      accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
    })));
    return;
  }
  // Primero los registrados (aún sin derivar), luego los que ya están en trámite.
  derivables.sort((a, b) => (a.estadoCodigo === 'REGISTRADO' ? 0 : 1) - (b.estadoCodigo === 'REGISTRADO' ? 0 : 1) || a.id.localeCompare(b.id));
  vaciar(destino).append(
    el('p', { clase: 'tramite-resumen', attrs: { 'aria-live': 'polite' } }, plural(derivables.length, 'expediente'), ' se pueden derivar'),
    el('ul', { clase: 'tramite-rejilla', attrs: { 'aria-labelledby': 'titulo-derivacion' } },
      ...derivables.map((e, i) => escalonar(el('li', { clase: 'tarjeta tramite' },
        el('div', { clase: 'tramite-cabeza' },
          el('a', { clase: 'codigo tramite-id', texto: e.id, attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` } }),
          insigniaEstado(e.estadoCodigo, e.estado)),
        el('p', { clase: 'tramite-asunto', texto: e.asunto }),
        el('dl', { clase: 'tramite-datos' },
          el('div', {}, el('dt', { texto: 'Tipo' }), el('dd', { texto: e.tipo })),
          el('div', {}, el('dt', { texto: 'Prioridad' }), el('dd', {}, textoPrioridad(e.prioridad))),
          el('div', {}, el('dt', { texto: 'Responsable' }), el('dd', { texto: responsableVisible(e.responsableActual) }))),
        el('button', {
          clase: 'btn btn-primario tramite-accion',
          attrs: { type: 'button', 'aria-label': `Derivar ${e.id}` },
          on: { click: (ev) => derivarExpediente(e.id, ev.currentTarget) }
        }, icono('enviar', 'h-4 w-4'), 'Derivar')), i))));
}

async function derivarExpediente(id, boton) {
  boton.disabled = true;
  try {
    const { datos } = await api.expediente(id);
    abrirDerivacion(datos, {
      recargar: () => api.expediente(id).then((r) => r.datos),
      alEmitir: () => cargarDerivables()
    });
  } catch (error) {
    if (error.estado !== 401) boton.replaceWith(aviso('error', 'No se pudo abrir el expediente', mensajeDeError(error)));
  } finally {
    boton.disabled = false;
  }
}

/* =========================================================== seguimiento */

const GRUPOS = [
  { clave: 'VENCIDO', titulo: 'Vencidos', descripcion: 'Superaron el plazo asignado.', tono: 'seguimiento-vencido', icono: 'alerta' },
  { clave: 'VENCE_HOY', titulo: 'Vencen hoy', descripcion: 'Deben atenderse antes del cierre del día.', tono: 'seguimiento-hoy', icono: 'reloj' },
  { clave: 'EN_PLAZO', titulo: 'En plazo', descripcion: 'Dentro del plazo en días hábiles.', tono: 'seguimiento-en', icono: 'calendario' }
];

export const vistaSeguimiento = {
  async montar(contenedor, { signal }) {
    document.title = 'Seguimiento de plazos · Trámite Documentario OTIGD';
    const cuerpo = el('div', {}, cargando('Cargando plazos…', el('div', { clase: 'seguimiento-rejilla' },
      ...GRUPOS.map(() => el('div', { clase: 'tarjeta p-6' }, esqueleto('h-5 w-32'), esqueleto('mt-5 h-16 w-full'), esqueleto('mt-3 h-16 w-full'))))));
    contenedor.append(el('div', { clase: 'pagina pagina-seguimiento' },
      encabezadoPagina({
        titulo: 'Seguimiento de plazos',
        id: 'titulo-seguimiento',
        descripcion: 'Los plazos se cuentan en días hábiles desde la derivación, sin fines de semana ni feriados.'
      }),
      cuerpo));

    let expedientes;
    try {
      expedientes = await listaCompleta(signal);
    } catch (error) {
      if (signal?.aborted || error.name === 'AbortError' || error.estado === 401) return;
      vaciar(cuerpo).append(aviso('error', 'No se pudo cargar el seguimiento', mensajeDeError(error)));
      return;
    }
    const sinPlazo = expedientes.filter((e) => !GRUPOS.some((g) => g.clave === e.indicadorVencimiento)).length;
    vaciar(cuerpo).append(
      el('div', { clase: 'seguimiento-rejilla' }, ...GRUPOS.map((g, i) => {
        const grupo = expedientes
          .filter((e) => e.indicadorVencimiento === g.clave)
          .sort((a, b) => String(a.fechaVencimiento).localeCompare(String(b.fechaVencimiento)));
        return escalonar(el('section', { clase: `tarjeta seguimiento ${g.tono}`, attrs: { 'aria-labelledby': `seg-${g.clave}` } },
          el('div', { clase: 'seguimiento-cabeza' },
            el('span', { clase: 'seguimiento-icono', attrs: { 'aria-hidden': 'true' } }, icono(g.icono, 'h-5 w-5')),
            el('div', { clase: 'min-w-0 flex-1' },
              el('h2', { clase: 'tarjeta-titulo', texto: g.titulo, attrs: { id: `seg-${g.clave}` } }),
              el('p', { clase: 'text-xs text-tinta-2', texto: g.descripcion })),
            el('strong', { clase: 'seguimiento-cifra', texto: String(grupo.length) })),
          grupo.length === 0
            ? el('p', { clase: 'seguimiento-vacio', texto: 'Ningún expediente.' })
            : el('ul', { clase: 'seguimiento-lista' }, ...grupo.map((e) => {
              const plazo = plazoRelativo(e.fechaVencimiento, e.indicadorVencimiento);
              return el('li', {}, el('a', { clase: 'seguimiento-fila', attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` } },
                el('span', { clase: 'flex items-center justify-between gap-3' },
                  el('span', { clase: 'codigo font-semibold text-tinta', texto: e.id }),
                  el('span', { clase: 'text-xs text-tinta-2', texto: `Vence el ${formatoFecha(e.fechaVencimiento)}` })),
                el('span', { clase: 'seguimiento-asunto', texto: e.asunto }),
                el('span', { clase: 'flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-tinta-2' },
                  plazo ? el('span', { clase: plazo.clase }, icono(plazo.icono, 'h-3.5 w-3.5'), plazo.texto) : null,
                  el('span', {}, 'Prioridad ', textoPrioridad(e.prioridad)),
                  el('span', { texto: responsableVisible(e.responsableActual) }))));
            }))), i);
      })),
      el('p', { clase: 'seguimiento-pie' }, icono('info', 'h-4 w-4'),
        sinPlazo === 0
          ? 'Todos los expedientes abiertos tienen plazo vigente.'
          : `${plural(sinPlazo, 'expediente')} sin plazo vigente (registrados sin derivar, observados o resueltos).`));
  }
};
