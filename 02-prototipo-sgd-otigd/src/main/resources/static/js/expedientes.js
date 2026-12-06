/**
 * Expedientes en dos pantallas separadas:
 *   #/bandeja            la bandeja: búsqueda, filtros y lista paginada.
 *   #/expedientes/{id}   la ficha del expediente: ciclo de vida, datos, hoja de ruta, proveídos y
 *                        adjuntos. Desde la ficha se abre la derivación (CU03).
 *
 * La bandeja acepta filtros en la dirección (#/bandeja?estado=EN_TRAMITE&q=...), así los accesos
 * del inicio y del buscador global llegan a la lista ya filtrada.
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import {
  el, icono, vaciar, aviso, esqueleto, cargando, estadoVacio, pestanas, avatar, escalonar,
  formatoFecha, formatoFechaHora, plural, encabezadoPagina
} from './ui.js';
import {
  insigniaEstado, insigniaPlazo, textoPrioridad, responsableVisible, textoVencimiento, textoDias,
  NOMBRE_ESTADO, NOMBRE_PRIORIDAD, NOMBRE_PLAZO, textoLegible, cargarCatalogo, plazoRelativo
} from './etiquetas.js';
import { abrirDerivacion, hojaProveido } from './derivacion.js';

const TAMANO_PAGINA = 10;
const ESPERA_BUSQUEDA_MS = 300;
const FILTROS_VACIOS = { q: '', estado: '', prioridad: '', vencimiento: '' };

// Nombres de clase completos (Tailwind conserva solo las clases escritas literalmente).
const CLASE_FILA = {
  MUY_URGENTE: 'fila-expediente prio-muy-urgente',
  URGENTE: 'fila-expediente prio-urgente',
  NORMAL: 'fila-expediente'
};

const bandeja = {
  filtros: { ...FILTROS_VACIOS },
  pagina: 0,
  nodos: null,
  ctrl: null,
  temporizador: null
};

const ficha = {
  id: null,
  detalle: null,
  nodo: null,
  ctrl: null,
  pestana: 'ruta'
};

/** Filtros de la dirección: solo se aceptan claves conocidas. */
function filtrosDeConsulta(consulta) {
  if (!consulta || [...consulta.keys()].length === 0) return null;
  const filtros = { ...FILTROS_VACIOS };
  for (const clave of Object.keys(FILTROS_VACIOS)) {
    const valor = consulta.get(clave);
    if (valor) filtros[clave] = valor.slice(0, 100);
  }
  return filtros;
}

/* ============================================================== bandeja */

export const vistaBandeja = {
  async montar(contenedor, { consulta }) {
    const desdeDireccion = filtrosDeConsulta(consulta);
    if (desdeDireccion) {
      bandeja.filtros = desdeDireccion;
      bandeja.pagina = 0;
    }
    bandeja.nodos = construirBandeja(contenedor);
    document.title = 'Bandeja · Trámite Documentario OTIGD';
    await cargarLista();
  },

  async actualizar(_contenedor, { consulta }) {
    const desdeDireccion = filtrosDeConsulta(consulta);
    if (desdeDireccion) {
      bandeja.filtros = desdeDireccion;
      bandeja.pagina = 0;
      if (bandeja.nodos) bandeja.nodos.buscar.value = bandeja.filtros.q;
      sincronizarFiltros();
    }
    await cargarLista();
  },

  desmontar() {
    bandeja.ctrl?.abort();
    clearTimeout(bandeja.temporizador);
    bandeja.nodos = null;
  }
};

function construirBandeja(contenedor) {
  const buscar = el('input', {
    clase: 'campo',
    attrs: {
      id: 'filtro-q', type: 'search', maxlength: '100', autocomplete: 'off',
      placeholder: 'Número o palabra del asunto', 'aria-describedby': 'filtro-q-ayuda'
    }
  });
  buscar.value = bandeja.filtros.q;

  const selectEstado = selectFiltro('filtro-estado', 'Estado', 'estado', NOMBRE_ESTADO);
  const selectPrioridad = selectFiltro('filtro-prioridad', 'Prioridad', 'prioridad', NOMBRE_PRIORIDAD);
  const selectPlazo = selectFiltro('filtro-vencimiento', 'Plazo', 'vencimiento', NOMBRE_PLAZO);

  const limpiar = el('button', {
    clase: 'btn btn-fantasma btn-sm', attrs: { type: 'button' },
    on: { click: () => limpiarFiltros() }
  }, icono('cerrar', 'h-3.5 w-3.5'), 'Limpiar filtros');

  const resumen = el('p', { clase: 'bandeja-resumen', attrs: { 'aria-live': 'polite', id: 'bandeja-resumen' } });
  const lista = el('ul', { clase: 'bandeja-filas', attrs: { 'aria-labelledby': 'titulo-bandeja', id: 'lista-expedientes' } });
  const paginacion = el('nav', { clase: 'bandeja-pie', attrs: { 'aria-label': 'Paginación de la bandeja' } });

  const form = el('form', {
    clase: 'bandeja-filtros',
    attrs: { role: 'search', 'aria-label': 'Buscar y filtrar expedientes' },
    on: { submit: (ev) => { ev.preventDefault(); aplicarBusqueda(buscar.value); } }
  },
    el('div', { clase: 'bandeja-buscar' },
      el('label', { clase: 'etiqueta', texto: 'Buscar', attrs: { for: 'filtro-q' } }),
      el('div', { clase: 'campo-icono busqueda' },
        icono('buscar', 'h-5 w-5'),
        buscar,
        el('kbd', { clase: 'tecla max-md:hidden', texto: '/', attrs: { 'aria-hidden': 'true' } })),
      el('p', { clase: 'sr-only', texto: 'La búsqueda se aplica mientras escribe. Atajo: tecla barra.', attrs: { id: 'filtro-q-ayuda' } })),
    selectEstado, selectPrioridad, selectPlazo
  );

  buscar.addEventListener('input', () => {
    clearTimeout(bandeja.temporizador);
    bandeja.temporizador = setTimeout(() => aplicarBusqueda(buscar.value), ESPERA_BUSQUEDA_MS);
  });
  lista.addEventListener('keydown', navegarConFlechas);

  const botonActualizar = el('button', {
    clase: 'btn btn-secundario', attrs: { type: 'button' },
    on: { click: () => cargarLista() }
  }, icono('recargar', 'h-4 w-4'), 'Actualizar');

  const cabecera = encabezadoPagina({
    titulo: 'Bandeja de expedientes',
    id: 'titulo-bandeja',
    descripcion: 'Busque, filtre y abra los expedientes de tecnología que llegan a la OTIGD.',
    acciones: [botonActualizar]
  });

  const columnas = el('div', { clase: 'bandeja-columnas', attrs: { 'aria-hidden': 'true' } },
    el('span', { texto: 'Expediente' }), el('span', { texto: 'Asunto' }), el('span', { texto: 'Prioridad' }),
    el('span', { texto: 'Plazo' }), el('span', { texto: 'Estado' }));

  const panel = el('section', { clase: 'tarjeta bandeja-panel', attrs: { 'aria-labelledby': 'titulo-bandeja' } },
    form,
    el('div', { clase: 'bandeja-barra' }, resumen, limpiar),
    columnas,
    lista,
    paginacion);

  contenedor.append(el('div', { clase: 'pagina pagina-bandeja' }, cabecera, panel));

  return {
    lista, resumen, paginacion, limpiar, buscar,
    selects: { estado: selectEstado.querySelector('select'), prioridad: selectPrioridad.querySelector('select'), vencimiento: selectPlazo.querySelector('select') }
  };
}

function selectFiltro(id, etiqueta, clave, opciones) {
  const select = el('select', {
    clase: 'campo',
    attrs: { id },
    on: {
      change: (ev) => {
        bandeja.filtros[clave] = ev.target.value;
        bandeja.pagina = 0;
        sincronizarFiltros();
        cargarLista();
      }
    }
  }, el('option', { texto: 'Todos', attrs: { value: '' } }),
  ...Object.entries(opciones).map(([valor, texto]) => el('option', { texto, attrs: { value: valor } })));
  select.value = bandeja.filtros[clave];
  select.classList.toggle('filtro-activo', Boolean(select.value));
  return el('div', {},
    el('label', { clase: 'etiqueta', texto: etiqueta, attrs: { for: id } }),
    select);
}

function sincronizarFiltros() {
  const n = bandeja.nodos;
  if (!n) return;
  Object.entries(n.selects).forEach(([clave, select]) => {
    select.value = bandeja.filtros[clave];
    select.classList.toggle('filtro-activo', Boolean(bandeja.filtros[clave]));
  });
}

function aplicarBusqueda(texto) {
  clearTimeout(bandeja.temporizador);
  const q = texto.trim();
  if (q === bandeja.filtros.q) return;
  bandeja.filtros.q = q;
  bandeja.pagina = 0;
  cargarLista();
}

function limpiarFiltros() {
  bandeja.filtros = { ...FILTROS_VACIOS };
  bandeja.pagina = 0;
  const n = bandeja.nodos;
  if (n) {
    n.buscar.value = '';
    sincronizarFiltros();
    n.buscar.focus();
  }
  // La dirección deja de llevar filtros: al volver a la bandeja no se reaplican.
  if (location.hash.includes('?')) history.replaceState(null, '', '#/bandeja');
  cargarLista();
}

const hayFiltros = () => Object.values(bandeja.filtros).some((v) => v);

async function cargarLista({ silencioso = false } = {}) {
  const n = bandeja.nodos;
  if (!n) return;
  bandeja.ctrl?.abort();
  const ctrl = new AbortController();
  bandeja.ctrl = ctrl;
  n.limpiar.hidden = !hayFiltros();

  if (!silencioso) {
    vaciar(n.lista).append(el('li', {}, cargando('Cargando expedientes…',
      ...Array.from({ length: 5 }, () => el('div', { clase: 'flex items-center gap-6 px-6 py-5' },
        esqueleto('h-9 w-9 rounded-full'), esqueleto('h-4 w-32'), esqueleto('h-4 flex-1'), esqueleto('h-6 w-24 rounded-full'))))));
    n.resumen.textContent = '';
    vaciar(n.paginacion);
  }

  try {
    const { datos } = await api.expedientes(
      { ...bandeja.filtros, page: bandeja.pagina, size: TAMANO_PAGINA },
      { senal: ctrl.signal }
    );
    if (ctrl.signal.aborted || !bandeja.nodos) return;
    pintarLista(datos, { animar: !silencioso });
  } catch (error) {
    if (ctrl.signal.aborted || error.name === 'AbortError' || !bandeja.nodos) return;
    if (error instanceof ErrorApi && error.estado === 401) return;
    vaciar(n.lista).append(el('li', { clase: 'p-5' },
      aviso('error', 'No se pudo cargar la bandeja', mensajeDeError(error),
        el('button', {
          clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' },
          on: { click: () => cargarLista() }
        }))));
  }
}

function pintarLista(pagina, { animar = true } = {}) {
  const n = bandeja.nodos;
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
  n.resumen.textContent = hayFiltros() ? plural(total, 'resultado') : plural(total, 'expediente');
  pintarPaginacion(desde, hasta, total);
}

/** Fila de la bandeja: un enlace a la ficha del expediente. */
export function filaExpediente(e) {
  const plazo = plazoRelativo(e.fechaVencimiento, e.indicadorVencimiento);
  return el('li', {},
    el('a', {
      clase: CLASE_FILA[e.prioridad] || CLASE_FILA.NORMAL,
      attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` },
      dataset: { id: e.id }
    },
      el('span', { clase: 'fila-icono', attrs: { 'aria-hidden': 'true' } }, icono('documento', 'h-[18px] w-[18px]')),
      el('span', { clase: 'fila-id' },
        el('span', { clase: 'codigo fila-codigo', texto: e.id }),
        el('span', { clase: 'fila-tipo' }, icono('etiqueta', 'h-3.5 w-3.5'), e.tipo)),
      el('span', { clase: 'fila-asunto', texto: e.asunto }),
      el('span', { clase: 'fila-prioridad' }, el('span', { clase: 'sr-only', texto: 'Prioridad: ' }), textoPrioridad(e.prioridad)),
      el('span', { clase: 'fila-plazo' },
        plazo
          ? el('span', { clase: plazo.clase, attrs: { title: `Vence el ${formatoFecha(e.fechaVencimiento)}` } },
              icono(plazo.icono, 'h-3.5 w-3.5'), plazo.texto)
          : el('span', { clase: 'text-tinta-3', texto: 'Sin plazo' })),
      el('span', { clase: 'fila-estado' }, insigniaEstado(e.estadoCodigo, e.estado)),
      icono('chevron-der', 'fila-flecha h-4 w-4')
    ));
}

function pintarPaginacion(desde, hasta, total) {
  const n = bandeja.nodos;
  const ultima = Math.max(0, Math.ceil(total / TAMANO_PAGINA) - 1);
  const ir = (p) => { bandeja.pagina = p; cargarLista(); };
  const anterior = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: bandeja.pagina === 0 },
    on: { click: () => ir(bandeja.pagina - 1) }
  }, icono('chevron-izq', 'h-4 w-4'), 'Anterior');
  const siguiente = el('button', {
    clase: 'btn btn-secundario btn-sm', attrs: { type: 'button', disabled: bandeja.pagina >= ultima },
    on: { click: () => ir(bandeja.pagina + 1) }
  }, 'Siguiente', icono('chevron-der', 'h-4 w-4'));
  vaciar(n.paginacion).append(
    el('p', { clase: 'text-sm text-tinta-2', texto: `${desde}–${hasta} de ${total}` }),
    el('div', { clase: 'flex gap-2' }, anterior, siguiente)
  );
}

/** Flechas arriba/abajo, Inicio y Fin recorren las filas de la bandeja. */
function navegarConFlechas(ev) {
  if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(ev.key)) return;
  const filas = [...bandeja.nodos.lista.querySelectorAll('a.fila-expediente')];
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

/* =================================================== ficha del expediente */

export const vistaExpediente = {
  async montar(contenedor, { parametros }) {
    ficha.nodo = el('div', { clase: 'pagina pagina-expediente' });
    contenedor.append(ficha.nodo);
    ficha.id = parametros[0];
    ficha.detalle = null;
    document.title = `${ficha.id} · Trámite Documentario OTIGD`;
    await cargarDetalle(ficha.id);
  },

  async actualizar(_contenedor, { parametros }) {
    if (parametros[0] === ficha.id) return;
    ficha.id = parametros[0];
    document.title = `${ficha.id} · Trámite Documentario OTIGD`;
    await cargarDetalle(ficha.id, { enfocar: true });
  },

  desmontar() {
    ficha.ctrl?.abort();
    ficha.nodo = null;
  }
};

function enlaceVolver() {
  return el('a', { clase: 'enlace-volver', attrs: { href: '#/bandeja' } },
    icono('chevron-izq', 'h-4 w-4'), 'Volver a la bandeja');
}

async function cargarDetalle(id, { silencioso = false, enfocar = false } = {}) {
  if (!ficha.nodo) return null;
  ficha.ctrl?.abort();
  const ctrl = new AbortController();
  ficha.ctrl = ctrl;

  if (!silencioso) {
    vaciar(ficha.nodo).append(enlaceVolver(), el('div', { clase: 'tarjeta p-8' },
      cargando('Cargando expediente…',
        esqueleto('h-6 w-44'), esqueleto('mt-5 h-8 w-11/12'), esqueleto('mt-2 h-8 w-2/3'),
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
    if (ctrl.signal.aborted || ficha.id !== id || !ficha.nodo) return null;
    ficha.detalle = datos;
    pintarDetalle(datos, { animar: !silencioso });
    if (enfocar) ficha.nodo.querySelector('h1')?.focus();
    return datos;
  } catch (error) {
    if (ctrl.signal.aborted || error.name === 'AbortError' || !ficha.nodo) return null;
    if (error instanceof ErrorApi && error.estado === 401) return null;
    const noExiste = error instanceof ErrorApi && error.estado === 404;
    vaciar(ficha.nodo).append(enlaceVolver(), el('h1', { clase: 'sr-only', texto: `Expediente ${id}` }), el('div', { clase: 'tarjeta' },
      noExiste
        ? estadoVacio({
            icono: 'documento',
            titulo: `No se encontró el expediente ${id}`,
            mensaje: 'Verifique el número o vuelva a la bandeja.',
            accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
          })
        : el('div', { clase: 'p-5' }, aviso('error', 'No se pudo cargar el expediente', mensajeDeError(error),
            el('button', {
              clase: 'btn btn-secundario btn-sm mt-3', texto: 'Reintentar', attrs: { type: 'button' },
              on: { click: () => cargarDetalle(id) }
            })))));
    return null;
  }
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
        abrirDerivacion(ficha.detalle, {
          recargar: () => cargarDetalle(d.id, { silencioso: true }),
          alEmitir: () => { cargarDetalle(d.id, { silencioso: true }); }
        });
      }
    }
  }, icono('enviar', 'h-4 w-4'), 'Derivar expediente');

  const acciones = el('div', { clase: 'detalle-acciones' },
    botonDerivar,
    d.derivable
      ? el('p', { texto: 'Emite un proveído con prioridad y plazo, y notifica al destinatario.' })
      : el('p', { clase: 'flex items-start gap-1.5', attrs: { id: motivoId } },
          icono('candado', 'mt-px h-4 w-4 shrink-0'), d.motivoNoDerivable || 'Este expediente no se puede derivar.')
  );

  const cabecera = el('header', { clase: 'tarjeta detalle-cabecera' },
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
    el('div', { clase: 'detalle-pie' }, cicloDeVida(d.estadoCodigo), acciones)
  );

  const responsable = responsableVisible(d.responsableActual);
  const sinResponsable = !d.responsableActual || /sin asignar/i.test(d.responsableActual);
  const datos = el('section', { clase: 'tarjeta detalle-resumen', attrs: { 'aria-labelledby': 'titulo-datos' } },
    el('h2', { clase: 'tarjeta-titulo', texto: 'Datos del expediente', attrs: { id: 'titulo-datos' } }),
    el('dl', { clase: 'detalle-datos' },
      dato('edificio', 'Unidad solicitante', d.unidadSolicitante),
      dato(null, 'Responsable actual', responsable, sinResponsable ? null : avatar(responsable, 'sm')),
      dato('reloj', 'Plazo vigente', textoVencimiento(d.fechaVencimiento, d.indicadorVencimiento)),
      dato('etiqueta', 'Tipo de solicitud', d.tipo),
      dato('calendario', 'Plazo base del tipo', textoDias(d.tipoPlazoBaseDias)),
      dato('documento', 'Proveídos emitidos', plural(d.derivaciones.length, 'proveído'))
    ),
    el('div', { clase: 'detalle-avisos space-y-3 empty:hidden' },
      d.motivoObservacion ? aviso('aviso', 'Expediente observado', d.motivoObservacion) : null,
      d.resultadoAtencion ? aviso('exito', 'Resultado de la atención', d.resultadoAtencion) : null
    ));

  const tabs = pestanas('detalle', [
    { id: 'ruta', titulo: 'Hoja de ruta', cuenta: d.actuaciones.length, contenido: () => hojaDeRuta(d.actuaciones) },
    { id: 'proveidos', titulo: 'Proveídos', cuenta: d.derivaciones.length, contenido: () => listaProveidos(d.derivaciones) },
    { id: 'adjuntos', titulo: 'Adjuntos', cuenta: d.adjuntos.length, contenido: () => listaAdjuntos(d.adjuntos) }
  ], ficha.pestana || 'ruta', (id) => { ficha.pestana = id; });

  const articulo = el('article', { clase: 'detalle', attrs: { 'aria-labelledby': 'titulo-expediente' } },
    cabecera,
    el('div', { clase: 'detalle-cuerpo' },
      datos,
      el('section', { clase: 'tarjeta detalle-panel', attrs: { 'aria-label': 'Trazabilidad del expediente' } }, tabs)));
  if (animar) articulo.classList.add('vista-entrando');
  vaciar(ficha.nodo).append(enlaceVolver(), articulo);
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
            ultimo ? el('span', { clase: 'hito-ultimo-marca', texto: 'Último movimiento' }) : null),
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
  return el('ul', { clase: 'space-y-3 p-5 sm:p-7' }, ...adjuntos.map((a, i) => escalonar(el('li', { clase: 'adjunto' },
    el('span', { clase: 'adjunto-tipo', texto: (a.nombreArchivo.split('.').pop() || 'DOC').slice(0, 4).toUpperCase() }),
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
