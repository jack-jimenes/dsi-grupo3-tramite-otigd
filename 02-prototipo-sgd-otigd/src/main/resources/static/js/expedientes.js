/**
 * Bandeja de expedientes (lista paginada con búsqueda y filtros) y detalle del expediente
 * con pestañas Hoja de ruta, Proveídos y Adjuntos. Desde el detalle se abre la derivación (CU03).
 *
 * En pantallas anchas lista y detalle conviven; en móvil cada uno ocupa la pantalla.
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import {
  el, icono, vaciar, aviso, esqueleto, cargando, estadoVacio, pestanas,
  formatoFecha, formatoFechaHora, plural
} from './ui.js';
import {
  insigniaEstado, insigniaPlazo, textoPrioridad, responsableVisible, textoVencimiento, textoDias,
  NOMBRE_ESTADO, NOMBRE_PRIORIDAD, NOMBRE_PLAZO, textoLegible, cargarCatalogo
} from './etiquetas.js';
import { abrirDerivacion, hojaProveido } from './derivacion.js';

const TAMANO_PAGINA = 10;
const ESPERA_BUSQUEDA_MS = 300;

const estado = {
  filtros: { q: '', estado: '', prioridad: '', vencimiento: '' },
  pagina: 0,
  seleccionado: null,
  detalle: null,
  nodos: null,
  ctrlLista: null,
  ctrlDetalle: null,
  temporizadorBusqueda: null
};

/* ================================================================ vista */

export const vistaExpedientes = {
  grupo: 'expedientes',

  async montar(contenedor, { parametros }) {
    estado.nodos = construirLayout(contenedor);
    estado.seleccionado = null;
    estado.detalle = null;
    const id = parametros[0] || null;
    await Promise.all([cargarLista(), mostrarSeleccion(id, { enfocar: false })]);
  },

  async actualizar(_contenedor, { parametros }) {
    await mostrarSeleccion(parametros[0] || null, { enfocar: true });
  },

  desmontar() {
    estado.ctrlLista?.abort();
    estado.ctrlDetalle?.abort();
    clearTimeout(estado.temporizadorBusqueda);
    estado.nodos = null;
  }
};

/* =============================================================== layout */

function construirLayout(contenedor) {
  const buscar = el('input', {
    clase: 'campo pl-9',
    attrs: {
      id: 'filtro-q', type: 'search', maxlength: '100', autocomplete: 'off',
      placeholder: 'N.° de expediente o asunto', 'aria-describedby': 'filtro-q-ayuda'
    }
  });
  buscar.value = estado.filtros.q;

  const selectEstado = selectFiltro('filtro-estado', 'Estado', 'estado', NOMBRE_ESTADO);
  const selectPrioridad = selectFiltro('filtro-prioridad', 'Prioridad', 'prioridad', NOMBRE_PRIORIDAD);
  const selectPlazo = selectFiltro('filtro-vencimiento', 'Plazo', 'vencimiento', NOMBRE_PLAZO);

  const limpiar = el('button', {
    clase: 'btn btn-fantasma btn-sm', texto: 'Limpiar filtros', attrs: { type: 'button' },
    on: { click: () => limpiarFiltros() }
  });

  const resumen = el('p', { clase: 'text-sm text-tinta-2', attrs: { 'aria-live': 'polite', id: 'bandeja-resumen' } });
  const lista = el('ul', { clase: 'divide-y divide-borde', attrs: { 'aria-labelledby': 'titulo-bandeja', id: 'lista-expedientes' } });
  const paginacion = el('nav', { clase: 'flex items-center justify-between gap-3 border-t border-borde px-4 py-3', attrs: { 'aria-label': 'Paginación de la bandeja' } });

  const form = el('form', {
    clase: 'space-y-3 border-b border-borde p-4',
    attrs: { role: 'search', 'aria-label': 'Buscar y filtrar expedientes' },
    on: { submit: (ev) => { ev.preventDefault(); aplicarBusqueda(buscar.value); } }
  },
    el('div', {},
      el('label', { clase: 'sr-only', texto: 'Buscar expediente', attrs: { for: 'filtro-q' } }),
      el('div', { clase: 'relative' },
        el('span', { clase: 'pointer-events-none absolute left-3 top-2.5 text-tinta-3' }, icono('buscar', 'h-5 w-5')),
        buscar),
      el('p', { clase: 'sr-only', texto: 'La búsqueda se aplica mientras escribe.', attrs: { id: 'filtro-q-ayuda' } })
    ),
    el('div', { clase: 'grid grid-cols-3 gap-2 sm:gap-3' }, selectEstado, selectPrioridad, selectPlazo),
    el('div', { clase: 'flex items-center justify-between gap-3' }, resumen, limpiar)
  );

  buscar.addEventListener('input', () => {
    clearTimeout(estado.temporizadorBusqueda);
    estado.temporizadorBusqueda = setTimeout(() => aplicarBusqueda(buscar.value), ESPERA_BUSQUEDA_MS);
  });

  lista.addEventListener('keydown', navegarConFlechas);

  const botonActualizar = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button' },
    on: { click: () => { cargarLista(); if (estado.seleccionado) cargarDetalle(estado.seleccionado, { silencioso: true }); } }
  }, icono('recargar', 'h-4 w-4'), 'Actualizar');
  const encabezadoLista = el('div', { clase: 'mb-4 flex flex-wrap items-end justify-between gap-3' },
      el('div', {},
        el('h1', { clase: 'text-2xl font-semibold', texto: 'Bandeja de expedientes', attrs: { id: 'titulo-bandeja' } }),
        el('p', { clase: 'mt-1 text-sm text-tinta-2', texto: 'Expedientes de tecnología registrados en la OTIGD.' })
      ),
      botonActualizar
  );
  const tarjetaLista = el('div', { clase: 'tarjeta overflow-hidden' }, form, lista, paginacion);
  const panelLista = el('section', { clase: 'min-w-0', attrs: { 'aria-labelledby': 'titulo-bandeja' } },
    encabezadoLista, tarjetaLista);

  const panelDetalle = el('section', { clase: 'min-w-0', attrs: { 'aria-label': 'Detalle del expediente', id: 'panel-detalle' } });

  const raiz = el('div', { clase: 'lg:grid lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:items-start lg:gap-6' },
    panelLista, panelDetalle);
  contenedor.append(raiz);

  return {
    raiz, panelLista, encabezadoLista, tarjetaLista, botonActualizar, panelDetalle, lista, resumen, paginacion, limpiar, buscar,
    selects: { estado: selectEstado.querySelector('select'), prioridad: selectPrioridad.querySelector('select'), vencimiento: selectPlazo.querySelector('select') }
  };
}

function selectFiltro(id, etiqueta, clave, opciones) {
  const select = el('select', {
    clase: 'campo',
    attrs: { id },
    on: {
      change: (ev) => {
        estado.filtros[clave] = ev.target.value;
        estado.pagina = 0;
        cargarLista();
      }
    }
  }, el('option', { texto: 'Todos', attrs: { value: '' } }),
  ...Object.entries(opciones).map(([valor, texto]) => el('option', { texto, attrs: { value: valor } })));
  select.value = estado.filtros[clave];
  return el('div', {},
    el('label', { clase: 'mb-1 block text-xs font-semibold text-tinta-2', texto: etiqueta, attrs: { for: id } }),
    select);
}

function aplicarBusqueda(texto) {
  clearTimeout(estado.temporizadorBusqueda);
  const q = texto.trim();
  if (q === estado.filtros.q) return;
  estado.filtros.q = q;
  estado.pagina = 0;
  cargarLista();
}

function limpiarFiltros() {
  estado.filtros = { q: '', estado: '', prioridad: '', vencimiento: '' };
  estado.pagina = 0;
  const n = estado.nodos;
  if (n) {
    n.buscar.value = '';
    Object.values(n.selects).forEach((s) => { s.value = ''; });
    n.buscar.focus();
  }
  cargarLista();
}

const hayFiltros = () => Object.values(estado.filtros).some((v) => v);

/* ================================================================ lista */

export async function cargarLista({ silencioso = false } = {}) {
  const n = estado.nodos;
  if (!n) return;
  estado.ctrlLista?.abort();
  const ctrl = new AbortController();
  estado.ctrlLista = ctrl;
  n.limpiar.hidden = !hayFiltros();

  if (!silencioso) {
    vaciar(n.lista).append(el('li', {}, cargando('Cargando expedientes…',
      ...Array.from({ length: 4 }, () => el('div', { clase: 'space-y-2 px-4 py-4' },
        el('div', { clase: 'flex justify-between' }, esqueleto('h-4 w-32'), esqueleto('h-5 w-20')),
        esqueleto('h-4 w-11/12'), esqueleto('h-3 w-1/2'))))));
    n.resumen.textContent = '';
    vaciar(n.paginacion);
  }

  try {
    const { datos } = await api.expedientes(
      { ...estado.filtros, page: estado.pagina, size: TAMANO_PAGINA },
      { senal: ctrl.signal }
    );
    if (ctrl.signal.aborted || !estado.nodos) return;
    pintarLista(datos);
  } catch (error) {
    if (ctrl.signal.aborted || error.name === 'AbortError' || !estado.nodos) return;
    if (error instanceof ErrorApi && error.estado === 401) return;
    vaciar(n.lista).append(el('li', { clase: 'p-4' },
      aviso('error', 'No se pudo cargar la bandeja', mensajeDeError(error),
        el('button', {
          clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' },
          on: { click: () => cargarLista() }
        }))));
  }
}

function pintarLista(pagina) {
  const n = estado.nodos;
  const { contenido = [], total = 0 } = pagina;
  vaciar(n.lista);

  if (contenido.length === 0) {
    n.resumen.textContent = hayFiltros() ? 'Sin resultados' : 'Bandeja vacía';
    n.lista.append(el('li', {}, hayFiltros()
      ? estadoVacio({
          icono: 'filtro',
          titulo: 'Ningún expediente coincide con la búsqueda',
          mensaje: 'Pruebe con otro número o palabra del asunto, o quite algún filtro.',
          accion: { texto: 'Limpiar filtros', fn: limpiarFiltros }
        })
      : estadoVacio({
          icono: 'carpeta',
          titulo: 'No hay expedientes en la bandeja',
          mensaje: 'Cuando Mesa de Partes registre un expediente de tecnología aparecerá aquí.'
        })));
    vaciar(n.paginacion);
    return;
  }

  contenido.forEach((e) => n.lista.append(filaExpediente(e)));
  const desde = pagina.pagina * pagina.tamano + 1;
  const hasta = desde + contenido.length - 1;
  n.resumen.textContent = plural(total, 'expediente');
  pintarPaginacion(desde, hasta, total);
  marcarSeleccion();
}

function filaExpediente(e) {
  const plazo = insigniaPlazo(e.indicadorVencimiento);
  return el('li', {},
    el('a', {
      clase: 'fila-expediente',
      attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` },
      dataset: { id: e.id }
    },
      el('div', { clase: 'flex items-start justify-between gap-3' },
        el('span', { clase: 'codigo text-sm font-semibold text-azul-900', texto: e.id }),
        insigniaEstado(e.estadoCodigo, e.estado)),
      el('p', { clase: 'mt-1 text-sm text-tinta line-clamp-2', texto: e.asunto }),
      el('div', { clase: 'mt-2 flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-tinta-2' },
        el('span', { texto: e.tipo }),
        el('span', {}, 'Prioridad: ', textoPrioridad(e.prioridad)),
        plazo ? el('span', { clase: 'inline-flex items-center gap-1.5' }, plazo,
          el('span', { texto: formatoFecha(e.fechaVencimiento) })) : null
      )
    ));
}

function pintarPaginacion(desde, hasta, total) {
  const n = estado.nodos;
  const ultima = Math.max(0, Math.ceil(total / TAMANO_PAGINA) - 1);
  const ir = (p) => { estado.pagina = p; cargarLista(); };
  const anterior = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: estado.pagina === 0 },
    on: { click: () => ir(estado.pagina - 1) }
  }, icono('chevron-izq', 'h-4 w-4'), 'Anterior');
  const siguiente = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: estado.pagina >= ultima },
    on: { click: () => ir(estado.pagina + 1) }
  }, 'Siguiente', icono('chevron-der', 'h-4 w-4'));
  vaciar(n.paginacion).append(
    el('p', { clase: 'text-xs text-tinta-2', texto: `${desde}–${hasta} de ${total}` }),
    el('div', { clase: 'flex gap-2' }, anterior, siguiente)
  );
}

function marcarSeleccion() {
  const n = estado.nodos;
  if (!n) return;
  n.lista.querySelectorAll('a.fila-expediente').forEach((a) => {
    if (a.dataset.id === estado.seleccionado) a.setAttribute('aria-current', 'true');
    else a.removeAttribute('aria-current');
  });
}

/** Flechas arriba/abajo, Inicio y Fin recorren las filas de la bandeja. */
function navegarConFlechas(ev) {
  if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(ev.key)) return;
  const filas = [...estado.nodos.lista.querySelectorAll('a.fila-expediente')];
  if (filas.length === 0) return;
  const i = filas.indexOf(document.activeElement);
  let destino;
  if (ev.key === 'Home') destino = 0;
  else if (ev.key === 'End') destino = filas.length - 1;
  else if (ev.key === 'ArrowDown') destino = i < 0 ? 0 : Math.min(filas.length - 1, i + 1);
  else destino = i < 0 ? 0 : Math.max(0, i - 1);
  ev.preventDefault();
  filas[destino].focus();
}

/* =============================================================== detalle */

async function mostrarSeleccion(id, { enfocar }) {
  const n = estado.nodos;
  if (!n) return;
  estado.seleccionado = id;
  marcarSeleccion();
  // En móvil se muestra una sola columna: la bandeja o el expediente.
  // El título de la bandeja queda para lectores de pantalla: la página nunca se queda sin h1.
  n.encabezadoLista.classList.toggle('max-lg:sr-only', Boolean(id));
  n.tarjetaLista.classList.toggle('max-lg:hidden', Boolean(id));
  n.botonActualizar.classList.toggle('max-lg:hidden', Boolean(id));
  n.panelDetalle.classList.toggle('max-lg:hidden', !id);
  document.title = id ? `${id} · Trámite Documentario OTIGD` : 'Bandeja · Trámite Documentario OTIGD';

  if (!id) {
    estado.detalle = null;
    vaciar(n.panelDetalle).append(el('div', { clase: 'tarjeta hidden lg:block' },
      estadoVacio({
        icono: 'documento',
        titulo: 'Seleccione un expediente',
        mensaje: 'Verá sus datos, la hoja de ruta, los proveídos emitidos y los adjuntos.'
      })));
    return;
  }
  await cargarDetalle(id, { enfocar });
}

async function cargarDetalle(id, { silencioso = false, enfocar = false } = {}) {
  const n = estado.nodos;
  if (!n) return null;
  estado.ctrlDetalle?.abort();
  const ctrl = new AbortController();
  estado.ctrlDetalle = ctrl;

  if (!silencioso) {
    vaciar(n.panelDetalle).append(enlaceVolver(), el('div', { clase: 'tarjeta p-6' },
      cargando('Cargando expediente…',
        esqueleto('h-3 w-40'), esqueleto('mt-3 h-7 w-11/12'), esqueleto('mt-2 h-7 w-2/3'),
        el('div', { clase: 'mt-6 grid grid-cols-2 gap-4' },
          ...Array.from({ length: 4 }, () => el('div', { clase: 'space-y-2' }, esqueleto('h-3 w-24'), esqueleto('h-4 w-40')))))));
  }

  try {
    // El catálogo aporta las etiquetas de prioridad que se muestran en el historial.
    const [{ datos }] = await Promise.all([
      api.expediente(id, { senal: ctrl.signal }),
      cargarCatalogo().catch(() => null)
    ]);
    if (ctrl.signal.aborted || estado.seleccionado !== id) return null;
    estado.detalle = datos;
    pintarDetalle(datos);
    if (enfocar) n.panelDetalle.querySelector('h2')?.focus();
    return datos;
  } catch (error) {
    if (ctrl.signal.aborted || error.name === 'AbortError') return null;
    if (error instanceof ErrorApi && error.estado === 401) return null;
    const noExiste = error instanceof ErrorApi && error.estado === 404;
    vaciar(n.panelDetalle).append(enlaceVolver(), el('div', { clase: 'tarjeta' },
      noExiste
        ? estadoVacio({
            icono: 'documento',
            titulo: `No se encontró el expediente ${id}`,
            mensaje: 'Verifique el número o vuelva a la bandeja.',
            accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
          })
        : el('div', { clase: 'p-4' }, aviso('error', 'No se pudo cargar el expediente', mensajeDeError(error),
            el('button', {
              clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' },
              on: { click: () => cargarDetalle(id) }
            })))));
    return null;
  }
}

function enlaceVolver() {
  return el('a', { clase: 'enlace mb-3 inline-flex items-center gap-1 no-underline lg:hidden', attrs: { href: '#/bandeja' } },
    icono('chevron-izq', 'h-4 w-4'), 'Bandeja');
}

function pintarDetalle(d) {
  const n = estado.nodos;
  const titulo = el('h2', {
    clase: 'mt-2 font-serif text-2xl font-semibold leading-tight text-tinta outline-none',
    texto: d.asunto, attrs: { tabindex: '-1', id: 'titulo-expediente' }
  });

  const motivoId = 'motivo-no-derivable';
  const botonDerivar = el('button', {
    clase: 'btn btn-primario',
    attrs: {
      type: 'button',
      'aria-disabled': d.derivable ? false : 'true',
      'aria-describedby': d.derivable ? false : motivoId,
      title: d.derivable ? false : d.motivoNoDerivable
    },
    on: {
      click: () => {
        if (!d.derivable) return;
        abrirDerivacion(estado.detalle, {
          recargar: () => {
            cargarLista({ silencioso: true });
            return cargarDetalle(d.id, { silencioso: true });
          },
          alEmitir: () => {
            cargarDetalle(d.id, { silencioso: true });
            cargarLista({ silencioso: true });
          }
        });
      }
    }
  }, icono('enviar', 'h-4 w-4'), 'Derivar');

  const cabecera = el('div', { clase: 'border-b border-borde p-5 sm:p-6' },
    el('p', { clase: 'flex flex-wrap items-center gap-x-2 text-xs font-semibold uppercase tracking-[0.06em] text-tinta-2' },
      el('span', { clase: 'codigo text-sm normal-case tracking-normal text-azul-900', texto: d.id }),
      el('span', { attrs: { 'aria-hidden': 'true' }, texto: '·' }),
      el('span', { texto: d.tipo })),
    titulo,
    el('div', { clase: 'mt-3 flex flex-wrap items-center gap-2' },
      insigniaEstado(d.estadoCodigo, d.estado),
      insigniaPlazo(d.indicadorVencimiento),
      el('span', { clase: 'text-sm text-tinta-2' }, 'Prioridad: ', textoPrioridad(d.prioridad)))
  );

  const datos = el('dl', { clase: 'grid grid-cols-1 gap-x-6 gap-y-4 p-5 sm:grid-cols-2 sm:p-6' },
    dato('Unidad solicitante', d.unidadSolicitante),
    dato('Fecha de registro', formatoFecha(d.fechaRegistro)),
    dato('Responsable actual', responsableVisible(d.responsableActual)),
    dato('Plazo vigente', textoVencimiento(d.fechaVencimiento, d.indicadorVencimiento)),
    dato('Tipo de solicitud', `${d.tipo} · plazo base ${textoDias(d.tipoPlazoBaseDias)}`)
  );

  const avisos = el('div', { clase: 'space-y-3 px-5 empty:hidden sm:px-6' },
    d.motivoObservacion ? aviso('aviso', 'Expediente observado', d.motivoObservacion) : null,
    d.resultadoAtencion ? aviso('exito', 'Resultado de la atención', d.resultadoAtencion) : null
  );

  const acciones = el('div', { clase: 'flex flex-wrap items-center gap-x-4 gap-y-2 border-t border-borde px-5 py-4 sm:px-6' },
    botonDerivar,
    d.derivable
      ? el('p', { clase: 'text-sm text-tinta-2', texto: 'Emite un proveído y notifica al destinatario.' })
      : el('p', { clase: 'flex items-start gap-1.5 text-sm text-tinta-2', attrs: { id: motivoId } },
          icono('candado', 'mt-0.5 h-4 w-4 shrink-0'), d.motivoNoDerivable || 'Este expediente no se puede derivar.')
  );

  const tabs = pestanas('detalle', [
    { id: 'ruta', titulo: 'Hoja de ruta', cuenta: d.actuaciones.length, contenido: () => hojaDeRuta(d.actuaciones) },
    { id: 'proveidos', titulo: 'Proveídos', cuenta: d.derivaciones.length, contenido: () => listaProveidos(d.derivaciones) },
    { id: 'adjuntos', titulo: 'Adjuntos', cuenta: d.adjuntos.length, contenido: () => listaAdjuntos(d.adjuntos) }
  ], estado.pestana || 'ruta', (id) => { estado.pestana = id; });

  vaciar(n.panelDetalle).append(
    enlaceVolver(),
    el('article', { attrs: { 'aria-labelledby': 'titulo-expediente' } },
      el('div', { clase: 'tarjeta' }, cabecera, datos, avisos, el('div', { clase: 'h-5 sm:h-6' }), acciones),
      el('div', { clase: 'tarjeta mt-6' }, tabs))
  );
}

function dato(etiqueta, valor) {
  return el('div', { clase: 'min-w-0' },
    el('dt', { clase: 'text-xs font-semibold text-tinta-2', texto: etiqueta }),
    el('dd', { clase: 'mt-0.5 break-words text-sm text-tinta', texto: valor || '—' }));
}

/* ------------------------------------------------------------- pestañas */

function hojaDeRuta(actuaciones) {
  if (actuaciones.length === 0) {
    return estadoVacio({ icono: 'ruta', titulo: 'Sin movimientos registrados' });
  }
  const ordenadas = [...actuaciones].sort((a, b) => String(a.fechaHora).localeCompare(String(b.fechaHora)));
  return el('ol', { clase: 'linea-tiempo p-5 sm:p-6', attrs: { 'aria-label': 'Movimientos del expediente, del más antiguo al más reciente' } },
    ...ordenadas.map((a, i) => el('li', { clase: i === ordenadas.length - 1 ? 'hito hito-ultimo' : 'hito' },
      el('p', { clase: 'text-xs text-tinta-2' },
        el('time', { texto: formatoFechaHora(a.fechaHora), attrs: { datetime: a.fechaHora } }),
        i === ordenadas.length - 1 ? el('span', { clase: 'ml-2 font-semibold text-azul-700', texto: 'Último movimiento' }) : null),
      el('p', { clase: 'mt-0.5 text-sm font-semibold text-tinta', texto: textoLegible(a.descripcionAccion) }),
      el('p', { clase: 'mt-1 flex flex-wrap items-center gap-2 text-xs text-tinta-2' },
        el('span', { texto: a.usuarioResponsable }),
        el('span', { attrs: { 'aria-hidden': 'true' }, texto: '·' }),
        el('span', { texto: `Estado: ${a.estadoResultante}` }))
    )));
}

function listaProveidos(derivaciones) {
  if (derivaciones.length === 0) {
    return estadoVacio({
      icono: 'documento',
      titulo: 'Aún no se emitieron proveídos',
      mensaje: 'Al derivar el expediente, el proveído queda registrado aquí.'
    });
  }
  const recientes = [...derivaciones].sort((a, b) => String(b.fechaEmision).localeCompare(String(a.fechaEmision)));
  return el('div', { clase: 'space-y-4 p-5 sm:p-6' }, ...recientes.map((d) => hojaProveido({
    numero: d.numeroProveido,
    fecha: d.fechaEmision,
    origen: d.origen,
    destino: d.destino,
    tramite: d.tramite,
    prioridad: d.prioridad,
    plazoDias: d.plazoAsignadoDias,
    vence: d.fechaVencimiento,
    indicaciones: d.indicaciones
  }, { compacto: true })));
}

function listaAdjuntos(adjuntos) {
  if (adjuntos.length === 0) {
    return estadoVacio({ icono: 'clip', titulo: 'El expediente no tiene adjuntos' });
  }
  const mb = new Intl.NumberFormat('es-PE', { minimumFractionDigits: 1, maximumFractionDigits: 1 });
  return el('ul', { clase: 'divide-y divide-borde' }, ...adjuntos.map((a) => el('li', { clase: 'flex items-start gap-3 p-5 sm:px-6' },
    el('span', { clase: 'mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded bg-azul-50 text-azul-700' }, icono('documento', 'h-5 w-5')),
    el('div', { clase: 'min-w-0 flex-1' },
      el('p', { clase: 'break-all text-sm font-semibold text-tinta', texto: a.nombreArchivo }),
      el('p', { clase: 'text-xs text-tinta-2', texto: `${mb.format(a.tamanoMB)} MB` }),
      el('p', { clase: 'mt-1 truncate text-xs text-tinta-2', attrs: { title: a.codigoIntegridadHash } },
        'Huella SHA-256: ', el('span', { clase: 'codigo', texto: a.codigoIntegridadHash }))
    ),
    a.integridadVerificada
      ? el('span', { clase: 'insignia insignia-exito' }, icono('escudo', 'h-3.5 w-3.5'), 'Íntegro')
      : el('span', { clase: 'insignia insignia-error' }, icono('alerta', 'h-3.5 w-3.5'), 'Alterado')
  )));
}

/** Para otros módulos: refresca bandeja y detalle si están en pantalla. */
export function refrescarExpedientes() {
  if (!estado.nodos) return;
  cargarLista({ silencioso: true });
  if (estado.seleccionado) cargarDetalle(estado.seleccionado, { silencioso: true });
}

