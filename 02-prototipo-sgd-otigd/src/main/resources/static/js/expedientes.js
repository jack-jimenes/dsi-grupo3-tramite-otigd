/**
 * Bandeja de expedientes (resumen, lista paginada con búsqueda y filtros) y detalle del expediente
 * con su ciclo de vida y las pestañas Hoja de ruta, Proveídos y Adjuntos. Desde el detalle se abre
 * la derivación (CU03).
 *
 * En pantallas anchas lista y detalle conviven; en móvil cada uno ocupa la pantalla.
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import {
  el, icono, vaciar, aviso, esqueleto, cargando, estadoVacio, pestanas, avatar, escalonar,
  formatoFecha, formatoFechaHora, plural
} from './ui.js';
import {
  insigniaEstado, insigniaPlazo, textoPrioridad, responsableVisible, textoVencimiento, textoDias,
  NOMBRE_ESTADO, NOMBRE_PRIORIDAD, NOMBRE_PLAZO, textoLegible, cargarCatalogo, plazoRelativo
} from './etiquetas.js';
import { sesionActual, nombreVisible } from './auth.js';
import { abrirDerivacion, hojaProveido } from './derivacion.js';

const TAMANO_PAGINA = 10;
const ESPERA_BUSQUEDA_MS = 300;
const FILTROS_VACIOS = { q: '', estado: '', prioridad: '', vencimiento: '' };

/** Indicadores del resumen: cada uno es también un filtro rápido de la bandeja. */
const INDICADORES = [
  { clave: 'total', etiqueta: 'En bandeja', filtro: {}, punto: 'indicador-punto indicador-punto-neutro' },
  { clave: 'registrado', etiqueta: 'Por derivar', filtro: { estado: 'REGISTRADO' }, punto: 'indicador-punto indicador-punto-neutro' },
  { clave: 'tramite', etiqueta: 'En trámite', filtro: { estado: 'EN_TRAMITE' }, punto: 'indicador-punto indicador-punto-info' },
  { clave: 'observado', etiqueta: 'Observados', filtro: { estado: 'OBSERVADO' }, punto: 'indicador-punto indicador-punto-aviso' }
];

// Nombres de clase completos (Tailwind conserva solo las clases escritas literalmente).
const CLASE_FILA = {
  MUY_URGENTE: 'fila-expediente prio-muy-urgente',
  URGENTE: 'fila-expediente prio-urgente',
  NORMAL: 'fila-expediente'
};

const estado = {
  filtros: { ...FILTROS_VACIOS },
  pagina: 0,
  seleccionado: null,
  detalle: null,
  nodos: null,
  ctrlLista: null,
  ctrlDetalle: null,
  ctrlIndicadores: null,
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
    cargarIndicadores();
    await Promise.all([cargarLista(), mostrarSeleccion(id, { enfocar: false })]);
  },

  async actualizar(_contenedor, { parametros }) {
    await mostrarSeleccion(parametros[0] || null, { enfocar: true });
  },

  desmontar() {
    estado.ctrlLista?.abort();
    estado.ctrlDetalle?.abort();
    estado.ctrlIndicadores?.abort();
    clearTimeout(estado.temporizadorBusqueda);
    estado.nodos = null;
  }
};

/* =============================================================== layout */

function saludo() {
  const hora = Number(new Intl.DateTimeFormat('es-PE', { hour: 'numeric', hour12: false, timeZone: 'America/Lima' }).format(new Date()));
  const momento = hora < 12 ? 'Buenos días' : hora < 19 ? 'Buenas tardes' : 'Buenas noches';
  const sesion = sesionActual();
  const nombre = sesion ? nombreVisible(sesion.nombreCompleto).split(' ')[0] : '';
  return nombre ? `${momento}, ${nombre}` : momento;
}

function fechaLarga() {
  const texto = new Intl.DateTimeFormat('es-PE', {
    weekday: 'long', day: 'numeric', month: 'long', timeZone: 'America/Lima'
  }).format(new Date());
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}

function construirLayout(contenedor) {
  const buscar = el('input', {
    clase: 'campo',
    attrs: {
      id: 'filtro-q', type: 'search', maxlength: '100', autocomplete: 'off',
      placeholder: 'Buscar por número o asunto', 'aria-describedby': 'filtro-q-ayuda'
    }
  });
  buscar.value = estado.filtros.q;

  const selectEstado = selectFiltro('filtro-estado', 'Estado', 'estado', NOMBRE_ESTADO);
  const selectPrioridad = selectFiltro('filtro-prioridad', 'Prioridad', 'prioridad', NOMBRE_PRIORIDAD);
  const selectPlazo = selectFiltro('filtro-vencimiento', 'Plazo', 'vencimiento', NOMBRE_PLAZO);

  const limpiar = el('button', {
    clase: 'btn btn-fantasma btn-sm -mr-2', attrs: { type: 'button' },
    on: { click: () => limpiarFiltros() }
  }, icono('cerrar', 'h-3.5 w-3.5'), 'Limpiar filtros');

  const resumen = el('p', { clase: 'text-xs font-semibold text-tinta-2', attrs: { 'aria-live': 'polite', id: 'bandeja-resumen' } });
  const lista = el('ul', { clase: 'divide-y divide-borde', attrs: { 'aria-labelledby': 'titulo-bandeja', id: 'lista-expedientes' } });
  const paginacion = el('nav', { clase: 'bandeja-pie flex items-center justify-between gap-3 border-t border-borde px-4 py-3', attrs: { 'aria-label': 'Paginación de la bandeja' } });

  const form = el('form', {
    clase: 'mt-3 space-y-3',
    attrs: { role: 'search', 'aria-label': 'Buscar y filtrar expedientes' },
    on: { submit: (ev) => { ev.preventDefault(); aplicarBusqueda(buscar.value); } }
  },
    el('div', {},
      el('label', { clase: 'sr-only', texto: 'Buscar expediente', attrs: { for: 'filtro-q' } }),
      el('div', { clase: 'campo-icono busqueda' },
        icono('buscar', 'h-5 w-5'),
        buscar,
        el('kbd', { clase: 'tecla max-md:hidden', texto: '/', attrs: { 'aria-hidden': 'true' } })),
      el('p', { clase: 'sr-only', texto: 'La búsqueda se aplica mientras escribe. Atajo: tecla barra.', attrs: { id: 'filtro-q-ayuda' } })
    ),
    el('div', { clase: 'filtros' }, selectEstado, selectPrioridad, selectPlazo),
    el('div', { clase: 'flex min-h-[28px] items-center justify-between gap-3' }, resumen, limpiar)
  );

  buscar.addEventListener('input', () => {
    clearTimeout(estado.temporizadorBusqueda);
    estado.temporizadorBusqueda = setTimeout(() => aplicarBusqueda(buscar.value), ESPERA_BUSQUEDA_MS);
  });

  lista.addEventListener('keydown', navegarConFlechas);

  const botonActualizar = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button' },
    on: {
      click: () => {
        cargarIndicadores();
        cargarLista();
        if (estado.seleccionado) cargarDetalle(estado.seleccionado, { silencioso: true });
      }
    }
  }, icono('recargar', 'h-4 w-4'), 'Actualizar');

  const encabezadoLista = el('div', { clase: 'flex items-center justify-between gap-3' },
    el('h1', { texto: 'Bandeja de expedientes', attrs: { id: 'titulo-bandeja' } }),
    botonActualizar);
  const cabezaLista = el('div', { clase: 'bandeja-lista-cabeza' }, encabezadoLista, form);
  const tarjetaLista = el('div', { clase: 'tarjeta bandeja-lista' }, cabezaLista, lista, paginacion);
  const panelLista = el('section', { clase: 'min-w-0', attrs: { 'aria-labelledby': 'titulo-bandeja' } }, tarjetaLista);

  const panelDetalle = el('section', { clase: 'min-w-0', attrs: { 'aria-label': 'Detalle del expediente', id: 'panel-detalle' } });

  // Encabezado de la pantalla con el resumen de la bandeja
  const botonesIndicador = INDICADORES.map((ind) => {
    const valor = el('span', { clase: 'indicador-valor', texto: '—' });
    const boton = el('button', {
      clase: 'indicador',
      attrs: { type: 'button', 'aria-pressed': 'false', 'aria-label': `${ind.etiqueta}: cargando` },
      on: { click: () => aplicarIndicador(ind) }
    },
      el('span', { clase: 'indicador-etiqueta' }, el('span', { clase: ind.punto, attrs: { 'aria-hidden': 'true' } }), ind.etiqueta),
      valor);
    return { ind, boton, valor };
  });
  const cabecera = el('div', { clase: 'bandeja-cabecera' },
    el('div', {},
      el('p', { clase: 'saludo-fecha', texto: fechaLarga() }),
      el('p', { clase: 'saludo-titulo', texto: saludo() })),
    el('div', { clase: 'indicadores', attrs: { role: 'group', 'aria-label': 'Resumen de la bandeja; cada cifra filtra la lista' } },
      ...botonesIndicador.map((b) => b.boton)));

  const raiz = el('div', { clase: 'bandeja-layout' }, cabecera, panelLista, panelDetalle);
  contenedor.append(raiz);

  return {
    raiz, cabecera, panelLista, encabezadoLista, tarjetaLista, botonActualizar, panelDetalle, lista, resumen, paginacion, limpiar, buscar,
    indicadores: botonesIndicador,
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
        sincronizarFiltros();
        cargarLista();
      }
    }
  }, el('option', { texto: 'Todos', attrs: { value: '' } }),
  ...Object.entries(opciones).map(([valor, texto]) => el('option', { texto, attrs: { value: valor } })));
  select.value = estado.filtros[clave];
  select.classList.toggle('filtro-activo', Boolean(select.value));
  return el('div', {},
    el('label', { clase: 'block', texto: etiqueta, attrs: { for: id } }),
    select);
}

/** Refleja los filtros en los controles: selects marcados e indicador activo. */
function sincronizarFiltros() {
  const n = estado.nodos;
  if (!n) return;
  Object.entries(n.selects).forEach(([clave, select]) => {
    select.value = estado.filtros[clave];
    select.classList.toggle('filtro-activo', Boolean(estado.filtros[clave]));
  });
  n.indicadores.forEach(({ ind, boton }) => boton.setAttribute('aria-pressed', String(indicadorActivo(ind))));
}

function indicadorActivo(ind) {
  const objetivo = { ...FILTROS_VACIOS, ...ind.filtro };
  return Object.keys(FILTROS_VACIOS).every((k) => estado.filtros[k] === objetivo[k]);
}

function aplicarIndicador(ind) {
  // Pulsar el indicador activo (salvo "En bandeja") lo desactiva y vuelve a la bandeja completa.
  const activo = indicadorActivo(ind) && Object.keys(ind.filtro).length > 0;
  estado.filtros = activo ? { ...FILTROS_VACIOS } : { ...FILTROS_VACIOS, ...ind.filtro };
  estado.pagina = 0;
  if (estado.nodos) estado.nodos.buscar.value = '';
  sincronizarFiltros();
  cargarLista();
}

function aplicarBusqueda(texto) {
  clearTimeout(estado.temporizadorBusqueda);
  const q = texto.trim();
  if (q === estado.filtros.q) return;
  estado.filtros.q = q;
  estado.pagina = 0;
  sincronizarFiltros();
  cargarLista();
}

function limpiarFiltros() {
  estado.filtros = { ...FILTROS_VACIOS };
  estado.pagina = 0;
  const n = estado.nodos;
  if (n) {
    n.buscar.value = '';
    sincronizarFiltros();
    n.buscar.focus();
  }
  cargarLista();
}

const hayFiltros = () => Object.values(estado.filtros).some((v) => v);

/* =========================================================== indicadores */

/** Cuenta los expedientes de cada indicador con la misma API de la bandeja (size=1, solo el total). */
async function cargarIndicadores() {
  const n = estado.nodos;
  if (!n) return;
  estado.ctrlIndicadores?.abort();
  const ctrl = new AbortController();
  estado.ctrlIndicadores = ctrl;
  sincronizarFiltros();
  await Promise.all(n.indicadores.map(async ({ ind, boton, valor }) => {
    try {
      const { datos } = await api.expedientes({ ...ind.filtro, page: 0, size: 1 }, { senal: ctrl.signal });
      if (ctrl.signal.aborted || !estado.nodos) return;
      contarHasta(valor, Number(datos.total) || 0);
      boton.setAttribute('aria-label', `${ind.etiqueta}: ${datos.total}`);
    } catch {
      if (!ctrl.signal.aborted) valor.textContent = '—';
    }
  }));
}

/** Anima la cifra desde su valor actual hasta el nuevo (sin animación con movimiento reducido). */
function contarHasta(nodo, objetivo) {
  const inicial = Number(nodo.textContent) || 0;
  if (inicial === objetivo || matchMedia('(prefers-reduced-motion: reduce)').matches) {
    nodo.textContent = String(objetivo);
    return;
  }
  const duracion = 520;
  const t0 = performance.now();
  const paso = (t) => {
    const p = Math.min(1, (t - t0) / duracion);
    const suave = 1 - (1 - p) ** 3;
    nodo.textContent = String(Math.round(inicial + (objetivo - inicial) * suave));
    if (p < 1) requestAnimationFrame(paso);
  };
  requestAnimationFrame(paso);
}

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
      ...Array.from({ length: 4 }, () => el('div', { clase: 'space-y-2.5 px-5 py-4' },
        el('div', { clase: 'flex justify-between' }, esqueleto('h-3.5 w-28'), esqueleto('h-5 w-20 rounded-full')),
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
    pintarLista(datos, { animar: !silencioso });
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

function pintarLista(pagina, { animar = true } = {}) {
  const n = estado.nodos;
  const { contenido = [], total = 0 } = pagina;
  vaciar(n.lista);

  if (contenido.length === 0) {
    n.resumen.textContent = hayFiltros() ? 'Sin resultados' : 'Bandeja vacía';
    n.lista.append(el('li', {}, hayFiltros()
      ? estadoVacio({
          icono: 'filtro',
          titulo: 'Ningún expediente coincide',
          mensaje: 'Pruebe con otro número o palabra del asunto, o quite algún filtro.',
          accion: { texto: 'Limpiar filtros', fn: limpiarFiltros }
        })
      : estadoVacio({
          icono: 'bandeja',
          titulo: 'No hay expedientes en la bandeja',
          mensaje: 'Cuando Mesa de Partes registre un expediente de tecnología aparecerá aquí.'
        })));
    vaciar(n.paginacion);
    return;
  }

  contenido.forEach((e, i) => {
    const fila = filaExpediente(e);
    if (animar) escalonar(fila.firstChild, i);
    else fila.firstChild.style.setProperty('animation', 'none');
    n.lista.append(fila);
  });
  const desde = pagina.pagina * pagina.tamano + 1;
  const hasta = desde + contenido.length - 1;
  n.resumen.textContent = hayFiltros() ? `${plural(total, 'resultado')}` : plural(total, 'expediente');
  pintarPaginacion(desde, hasta, total);
  marcarSeleccion();
}

function filaExpediente(e) {
  const plazo = plazoRelativo(e.fechaVencimiento, e.indicadorVencimiento);
  return el('li', {},
    el('a', {
      clase: CLASE_FILA[e.prioridad] || CLASE_FILA.NORMAL,
      attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` },
      dataset: { id: e.id }
    },
      el('div', { clase: 'flex items-center justify-between gap-3' },
        el('span', { clase: 'codigo fila-codigo', texto: e.id }),
        insigniaEstado(e.estadoCodigo, e.estado)),
      el('p', { clase: 'fila-asunto line-clamp-2', texto: e.asunto }),
      el('div', { clase: 'fila-meta' },
        el('span', {}, icono('etiqueta', 'h-3.5 w-3.5 text-tinta-3'), e.tipo),
        el('span', {}, textoPrioridad(e.prioridad)),
        plazo
          ? el('span', { clase: plazo.clase, attrs: { title: `Vence el ${formatoFecha(e.fechaVencimiento)}` } },
              icono(plazo.icono, 'h-3.5 w-3.5'), plazo.texto)
          : null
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
    el('p', { clase: 'codigo text-xs text-tinta-2', texto: `${desde}–${hasta} de ${total}` }),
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
  n.cabecera.classList.toggle('max-lg:hidden', Boolean(id));
  n.panelLista.classList.toggle('max-lg:hidden', Boolean(id));
  n.tarjetaLista.classList.toggle('max-lg:hidden', Boolean(id));
  n.botonActualizar.classList.toggle('max-lg:hidden', Boolean(id));
  n.panelDetalle.classList.toggle('max-lg:hidden', !id);
  document.title = id ? `${id} · Trámite Documentario OTIGD` : 'Bandeja · Trámite Documentario OTIGD';

  if (!id) {
    estado.detalle = null;
    vaciar(n.panelDetalle).append(el('div', { clase: 'tarjeta hidden h-full lg:flex lg:items-center lg:justify-center' },
      estadoVacio({
        icono: 'documento',
        titulo: 'Seleccione un expediente',
        mensaje: 'Verá su ciclo de vida, la hoja de ruta, los proveídos emitidos y los adjuntos.'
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
    vaciar(n.panelDetalle).append(enlaceVolver(), el('div', { clase: 'tarjeta p-7' },
      cargando('Cargando expediente…',
        esqueleto('h-6 w-44'), esqueleto('mt-5 h-7 w-11/12'), esqueleto('mt-2 h-7 w-2/3'),
        el('div', { clase: 'mt-5 flex gap-2' }, esqueleto('h-6 w-24 rounded-full'), esqueleto('h-6 w-28 rounded-full')),
        el('div', { clase: 'mt-8 grid grid-cols-3 gap-6' },
          ...Array.from({ length: 6 }, () => el('div', { clase: 'space-y-2' }, esqueleto('h-3 w-20'), esqueleto('h-4 w-36')))))));
  }

  try {
    // El catálogo aporta las etiquetas de prioridad que se muestran en el historial.
    const [{ datos }] = await Promise.all([
      api.expediente(id, { senal: ctrl.signal }),
      cargarCatalogo().catch(() => null)
    ]);
    if (ctrl.signal.aborted || estado.seleccionado !== id) return null;
    estado.detalle = datos;
    pintarDetalle(datos, { animar: !silencioso });
    if (enfocar) n.panelDetalle.querySelector('h1, h2')?.focus();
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

/**
 * Ciclo de vida: Registrado → En trámite → Resuelto. Un expediente observado muestra la
 * observación en el segundo paso. Refleja el estado que informa el servidor.
 */
function cicloDeVida(codigo) {
  const indice = { REGISTRADO: 0, EN_TRAMITE: 1, OBSERVADO: 1, RESUELTO: 2 }[codigo] ?? 0;
  const pasos = [
    { nombre: 'Registrado' },
    { nombre: codigo === 'OBSERVADO' ? 'Observado' : 'En trámite' },
    { nombre: 'Resuelto' }
  ];
  const lista = el('ol', { clase: 'ciclo', attrs: { 'aria-label': `Ciclo de vida del expediente: ${NOMBRE_ESTADO[codigo] || codigo}` } });
  pasos.forEach((p, i) => {
    let clase = 'ciclo-paso';
    let marca = String(i + 1);
    if (i < indice || (i === indice && codigo === 'RESUELTO')) {
      clase = i === indice ? 'ciclo-paso ciclo-actual ciclo-resuelto' : 'ciclo-paso ciclo-hecho';
      marca = null;
    } else if (i === indice) {
      clase = codigo === 'OBSERVADO' ? 'ciclo-paso ciclo-actual ciclo-observado' : 'ciclo-paso ciclo-actual';
      marca = '';
    }
    lista.append(el('li', { clase, attrs: { 'aria-current': i === indice ? 'step' : false } },
      el('span', { clase: 'ciclo-marca', attrs: { 'aria-hidden': 'true' } }, marca === null ? icono('check', 'h-3 w-3') : marca),
      el('span', { texto: p.nombre })));
    if (i < pasos.length - 1) {
      lista.append(el('li', { clase: i < indice ? 'ciclo-linea ciclo-linea-hecha' : 'ciclo-linea', attrs: { 'aria-hidden': 'true' } }));
    }
  });
  return lista;
}

function pintarDetalle(d, { animar = true } = {}) {
  const n = estado.nodos;
  const titulo = el('h1', {
    clase: 'detalle-titulo',
    texto: d.asunto, attrs: { tabindex: '-1', id: 'titulo-expediente' }
  });

  const motivoId = 'motivo-no-derivable';
  const botonDerivar = el('button', {
    clase: 'btn btn-primario btn-derivar',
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
            cargarIndicadores();
          }
        });
      }
    }
  }, icono('enviar', 'h-4 w-4'), 'Derivar expediente');

  const acciones = el('div', { clase: 'detalle-acciones' },
    botonDerivar,
    d.derivable
      ? el('p', { clase: 'text-tinta-2', texto: 'Emite un proveído con prioridad y plazo, y notifica al destinatario.' })
      : el('p', { clase: 'flex items-start gap-1.5 text-tinta-2', attrs: { id: motivoId } },
          icono('candado', 'mt-px h-4 w-4 shrink-0'), d.motivoNoDerivable || 'Este expediente no se puede derivar.')
  );

  const cabecera = el('header', { clase: 'detalle-cabecera' },
    el('p', { clase: 'detalle-folio' },
      el('span', { clase: 'folio-codigo codigo' }, icono('documento', 'h-3.5 w-3.5'), d.id),
      el('span', { texto: d.tipo }),
      el('span', { attrs: { 'aria-hidden': 'true' }, texto: '·' }),
      el('span', {}, 'Registrado el ', formatoFecha(d.fechaRegistro))),
    titulo,
    el('div', { clase: 'detalle-estados' },
      insigniaEstado(d.estadoCodigo, d.estado),
      insigniaPlazo(d.indicadorVencimiento),
      el('span', { clase: 'text-sm text-tinta-2' }, 'Prioridad ', textoPrioridad(d.prioridad))),
    cicloDeVida(d.estadoCodigo),
    acciones
  );

  const responsable = responsableVisible(d.responsableActual);
  const sinResponsable = !d.responsableActual || /sin asignar/i.test(d.responsableActual);
  const datos = el('dl', { clase: 'detalle-datos' },
    dato('edificio', 'Unidad solicitante', d.unidadSolicitante),
    dato(null, 'Responsable actual', responsable, sinResponsable ? null : avatar(responsable, 'sm')),
    dato('reloj', 'Plazo vigente', textoVencimiento(d.fechaVencimiento, d.indicadorVencimiento)),
    dato('etiqueta', 'Tipo de solicitud', d.tipo),
    dato('calendario', 'Plazo base del tipo', textoDias(d.tipoPlazoBaseDias)),
    dato('documento', 'Proveídos emitidos', plural(d.derivaciones.length, 'proveído'))
  );

  const avisos = el('div', { clase: 'detalle-avisos space-y-3 empty:hidden' },
    d.motivoObservacion ? aviso('aviso', 'Expediente observado', d.motivoObservacion) : null,
    d.resultadoAtencion ? aviso('exito', 'Resultado de la atención', d.resultadoAtencion) : null
  );

  const tabs = pestanas('detalle', [
    { id: 'ruta', titulo: 'Hoja de ruta', cuenta: d.actuaciones.length, contenido: () => hojaDeRuta(d.actuaciones) },
    { id: 'proveidos', titulo: 'Proveídos', cuenta: d.derivaciones.length, contenido: () => listaProveidos(d.derivaciones) },
    { id: 'adjuntos', titulo: 'Adjuntos', cuenta: d.adjuntos.length, contenido: () => listaAdjuntos(d.adjuntos) }
  ], estado.pestana || 'ruta', (id) => { estado.pestana = id; });

  const articulo = el('article', { clase: 'tarjeta detalle-panel', attrs: { 'aria-labelledby': 'titulo-expediente' } },
    cabecera, datos, avisos, tabs);
  if (animar) articulo.classList.add('vista-entrando');
  vaciar(n.panelDetalle).append(enlaceVolver(), articulo);
}

function dato(nombreIcono, etiqueta, valor, marca = null) {
  return el('div', { clase: 'min-w-0' },
    marca || el('span', { clase: 'dato-icono', attrs: { 'aria-hidden': 'true' } }, icono(nombreIcono || 'usuario', 'h-4 w-4')),
    el('div', { clase: 'min-w-0' },
      el('dt', { texto: etiqueta }),
      el('dd', { clase: 'break-words', texto: valor || '—' })));
}

/* ------------------------------------------------------------- pestañas */

function hojaDeRuta(actuaciones) {
  if (actuaciones.length === 0) {
    return estadoVacio({ icono: 'ruta', titulo: 'Sin movimientos registrados' });
  }
  const ordenadas = [...actuaciones].sort((a, b) => String(a.fechaHora).localeCompare(String(b.fechaHora)));
  return el('ol', { clase: 'linea-tiempo', attrs: { 'aria-label': 'Movimientos del expediente, del más antiguo al más reciente' } },
    ...ordenadas.map((a, i) => {
      const ultimo = i === ordenadas.length - 1;
      return escalonar(el('li', { clase: ultimo ? 'hito hito-ultimo' : 'hito' },
        el('span', { clase: 'hito-folio', attrs: { 'aria-hidden': 'true' }, texto: String(i + 1).padStart(2, '0') }),
        el('div', { clase: 'hito-cuerpo' },
          el('p', { clase: 'flex flex-wrap items-center gap-x-2 text-xs text-tinta-2' },
            el('time', { texto: formatoFechaHora(a.fechaHora), attrs: { datetime: a.fechaHora } }),
            ultimo ? el('span', { clase: 'font-bold text-azul-900', texto: '· Último movimiento' }) : null),
          el('p', { clase: 'mt-1 text-sm font-semibold leading-5 text-tinta', texto: textoLegible(a.descripcionAccion) }),
          el('p', { clase: 'mt-1.5 flex flex-wrap items-center gap-2 text-xs text-tinta-2' },
            avatar(a.usuarioResponsable, 'sm'),
            el('span', { texto: a.usuarioResponsable }),
            el('span', { attrs: { 'aria-hidden': 'true' }, texto: '·' }),
            el('span', { texto: `Estado: ${a.estadoResultante}` })))
      ), i);
    }));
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
  return el('div', { clase: 'space-y-4 p-5 sm:p-7' }, ...recientes.map((d) => hojaProveido({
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
  return el('ul', { clase: 'space-y-3 p-5 sm:p-7' }, ...adjuntos.map((a, i) => escalonar(el('li', { clase: 'tarjeta notificacion flex items-start gap-4 p-4' },
    el('span', { clase: 'flex h-11 w-9 shrink-0 items-end justify-center rounded-sm border border-borde bg-fondo pb-1 text-[9px] font-extrabold tracking-wide text-error' },
      (a.nombreArchivo.split('.').pop() || 'DOC').slice(0, 4).toUpperCase()),
    el('div', { clase: 'min-w-0 flex-1' },
      el('p', { clase: 'break-all text-sm font-semibold text-tinta', texto: a.nombreArchivo }),
      el('p', { clase: 'mt-0.5 text-xs text-tinta-2', texto: `${mb.format(a.tamanoMB)} MB` }),
      el('p', { clase: 'mt-1.5 truncate text-xs text-tinta-2', attrs: { title: a.codigoIntegridadHash } },
        'Huella SHA-256 ', el('span', { clase: 'codigo text-tinta', texto: a.codigoIntegridadHash }))
    ),
    a.integridadVerificada
      ? el('span', { clase: 'insignia insignia-exito' }, icono('escudo', 'h-3.5 w-3.5'), 'Íntegro')
      : el('span', { clase: 'insignia insignia-error' }, icono('alerta', 'h-3.5 w-3.5'), 'Alterado')
  ), i)));
}

/** Para otros módulos: refresca bandeja y detalle si están en pantalla. */
export function refrescarExpedientes() {
  if (!estado.nodos) return;
  cargarIndicadores();
  cargarLista({ silencioso: true });
  if (estado.seleccionado) cargarDetalle(estado.seleccionado, { silencioso: true });
}
