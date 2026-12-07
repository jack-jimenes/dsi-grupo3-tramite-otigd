/**
 * Inicio (#/inicio): panorama de la bandeja después de iniciar sesión.
 *
 * Todo lo que se muestra sale del servidor: la lista de expedientes (GET /api/expedientes) y su
 * detalle (fecha de registro y actuaciones, GET /api/expedientes/{id}). Nada se inventa:
 *   - los indicadores cuentan expedientes por estado y su porcentaje sobre el total;
 *   - el expediente destacado es el más apremiante (plazo, prioridad, vencimiento);
 *   - la evolución cuenta, día a día, los expedientes abiertos (registrados y aún no resueltos);
 *   - los plazos de atención usan el indicador de vencimiento que calcula el servidor.
 * Los gráficos son SVG construidos con el DOM (sin bibliotecas ni HTML en línea).
 */
import { api, mensajeDeError } from './api.js';
import { el, icono, vaciar, aviso, esqueleto, escalonar, formatoFecha, aInstante, plural } from './ui.js';
import { insigniaEstado, textoPrioridad, plazoRelativo, cargarCatalogo, etiquetaPrioridad } from './etiquetas.js';

const NS = 'http://www.w3.org/2000/svg';
const MAX_DETALLES = 40;
const reducido = () => matchMedia('(prefers-reduced-motion: reduce)').matches;

const INDICADORES = [
  { clave: 'total', etiqueta: 'En bandeja', icono: 'bandeja', destino: '#/bandeja', nota: 'expedientes registrados' },
  { clave: 'EN_TRAMITE', etiqueta: 'En trámite', icono: 'en-tramite', destino: '#/bandeja?estado=EN_TRAMITE', nota: 'del total en bandeja' },
  { clave: 'REGISTRADO', etiqueta: 'Por derivar', icono: 'reloj', destino: '#/bandeja?estado=REGISTRADO', nota: 'del total en bandeja' },
  { clave: 'OBSERVADO', etiqueta: 'Observados', icono: 'ojo', destino: '#/bandeja?estado=OBSERVADO', nota: 'del total en bandeja' }
];

const ESTADOS_GRAFICO = [
  { clave: 'EN_TRAMITE', etiqueta: 'En trámite', tono: 'tono-granate' },
  { clave: 'REGISTRADO', etiqueta: 'Por derivar', tono: 'tono-rosa' },
  { clave: 'OBSERVADO', etiqueta: 'Observados', tono: 'tono-champan' },
  { clave: 'RESUELTO', etiqueta: 'Resueltos', tono: 'tono-gris' }
];

const PLAZOS = [
  { clave: 'EN_PLAZO', etiqueta: 'En plazo', tono: 'tono-rosa' },
  { clave: 'VENCE_HOY', etiqueta: 'Vence hoy', tono: 'tono-champan' },
  { clave: 'VENCIDO', etiqueta: 'Vencidos', tono: 'tono-granate' }
];

const RANGOS = [7, 14, 30];

const estado = { ctrl: null, rango: 14, serie: null, nodos: null };

export const vistaInicio = {
  async montar(contenedor, { signal }) {
    document.title = 'Inicio · Trámite Documentario OTIGD';
    estado.ctrl?.abort();
    estado.ctrl = new AbortController();
    const nodos = construir(contenedor);
    estado.nodos = nodos;
    await cargar(nodos, signal || estado.ctrl.signal);
  },
  desmontar() {
    estado.ctrl?.abort();
    estado.nodos = null;
  }
};

/* ============================================================ estructura */

function construir(contenedor) {
  const cabecera = el('header', { clase: 'inicio-hero' },
    el('span', { clase: 'pagina-filete', attrs: { 'aria-hidden': 'true' } }),
    el('h1', { clase: 'titulo-display inicio-titulo', attrs: { id: 'titulo-inicio' } }, 'Gestión de expedientes ', el('br'), 'de la OTIGD'),
    el('p', { clase: 'pagina-bajada', texto: 'Tramita, da seguimiento y gestiona los expedientes de la Oficina de Tecnologías de la Información y Gobierno Digital.' }));

  const indicadores = INDICADORES.map((ind, i) => {
    const valor = el('span', { clase: 'indicador-valor', texto: '—' });
    const pastilla = el('span', { clase: 'indicador-pastilla', attrs: { hidden: true } });
    const nota = el('span', { clase: 'indicador-nota', texto: ind.nota });
    const enlace = escalonar(el('a', {
      clase: 'indicador',
      attrs: { href: ind.destino, 'aria-label': `${ind.etiqueta}: cargando` }
    },
      el('span', { clase: 'indicador-icono', attrs: { 'aria-hidden': 'true' } }, icono(ind.icono, 'h-6 w-6')),
      el('span', { clase: 'indicador-cuerpo' },
        el('span', { clase: 'indicador-etiqueta', texto: ind.etiqueta }),
        valor),
      el('span', { clase: 'indicador-extra' }, pastilla, nota)), i);
    return { ind, enlace, valor, pastilla, nota };
  });

  const colIzq = el('div', { clase: 'inicio-columna' });
  const colCentro = el('div', { clase: 'inicio-columna' });
  const colDer = el('div', { clase: 'inicio-columna' });

  const bloques = {
    bandeja: tarjeta('Bandeja de expedientes', 'tarjeta-bandeja', enlaceTarjeta('Ver bandeja', '#/bandeja')),
    recientes: tarjeta('Expedientes recientes', 'tarjeta-recientes', enlaceTarjeta('Ver todos', '#/bandeja', 'enlace-tarjeta-suave')),
    destacado: el('section', { clase: 'destacado', attrs: { 'aria-labelledby': 'destacado-titulo' } }),
    evolucion: tarjeta('Evolución de la bandeja', 'tarjeta-evolucion', selectorRango()),
    estados: tarjeta('Estado de expedientes', 'tarjeta-estados'),
    plazos: tarjeta('Plazos de atención', 'tarjeta-plazos', el('span', {
      clase: 'tarjeta-info', attrs: {
        tabindex: '0', role: 'img',
        'aria-label': 'Porcentaje de expedientes con plazo vigente que están dentro del plazo, según el indicador de vencimiento que calcula el servidor en días hábiles.',
        title: 'Porcentaje de expedientes con plazo vigente que están dentro del plazo (días hábiles).'
      }
    }, icono('info', 'h-[18px] w-[18px]')))
  };
  colIzq.append(bloques.bandeja.raiz, bloques.recientes.raiz);
  colCentro.append(bloques.destacado, bloques.evolucion.raiz);
  colDer.append(bloques.estados.raiz, bloques.plazos.raiz);

  // Esqueletos mientras llegan los datos
  bloques.bandeja.cuerpo.append(esqueleto('h-5 w-48'), esqueleto('mt-5 h-4 w-full'), esqueleto('mt-4 h-4 w-full'), esqueleto('mt-4 h-4 w-full'));
  bloques.recientes.cuerpo.append(...Array.from({ length: 4 }, () => esqueleto('mt-4 h-9 w-full')));
  bloques.destacado.append(el('div', { clase: 'destacado-cuerpo' }, esqueleto('h-4 w-40 opacity-40'), esqueleto('mt-5 h-9 w-56 opacity-40'), esqueleto('mt-4 h-4 w-72 opacity-40')));
  bloques.evolucion.cuerpo.append(esqueleto('h-[180px] w-full'));
  bloques.estados.cuerpo.append(esqueleto('mx-auto h-36 w-36 rounded-full'));
  bloques.plazos.cuerpo.append(esqueleto('h-28 w-full'));

  const pagina = el('div', { clase: 'pagina pagina-inicio' },
    cabecera,
    el('div', { clase: 'indicadores', attrs: { role: 'group', 'aria-label': 'Resumen de la bandeja' } }, ...indicadores.map((x) => x.enlace)),
    el('div', { clase: 'inicio-rejilla' }, colIzq, colCentro, colDer));
  contenedor.append(pagina);
  return { indicadores, bloques };
}

function tarjeta(titulo, clase, accion = null) {
  const id = `${clase}-titulo`;
  const cuerpo = el('div', { clase: 'tarjeta-cuerpo' });
  const raiz = el('section', { clase: `tarjeta ${clase}`, attrs: { 'aria-labelledby': id } },
    el('div', { clase: 'tarjeta-cabeza' },
      el('h2', { clase: 'tarjeta-titulo', texto: titulo, attrs: { id } }),
      accion),
    cuerpo);
  return { raiz, cuerpo };
}

function enlaceTarjeta(texto, destino, clase = 'enlace-tarjeta') {
  return el('a', { clase, attrs: { href: destino } }, texto, icono('flecha-der', 'h-3.5 w-3.5'));
}

function selectorRango() {
  const select = el('select', {
    clase: 'campo campo-compacto',
    attrs: { id: 'evolucion-rango', 'aria-label': 'Período de la evolución' },
    on: {
      change: (ev) => {
        estado.rango = Number(ev.target.value);
        if (estado.serie && estado.nodos) pintarEvolucion(estado.nodos.bloques.evolucion.cuerpo, estado.serie);
      }
    }
  }, ...RANGOS.map((d) => el('option', { texto: `Últimos ${d} días`, attrs: { value: String(d) } })));
  select.value = String(estado.rango);
  return select;
}

/* ================================================================= datos */

async function cargar(nodos, signal) {
  let lista;
  try {
    const { datos } = await api.expedientes({ page: 0, size: 100 }, { senal: signal });
    lista = datos;
  } catch (error) {
    if (signal.aborted || error.name === 'AbortError') return;
    if (error.estado === 401) return;
    const destino = nodos.bloques.bandeja.raiz.closest('.pagina');
    destino?.querySelector('.inicio-rejilla')?.replaceWith(aviso('error', 'No se pudo cargar el resumen', mensajeDeError(error)));
    return;
  }
  if (!estado.nodos) return;

  const expedientes = lista.contenido || [];
  const total = Number(lista.total) || 0;
  const conteos = await contar(expedientes, total, signal);
  if (!estado.nodos || signal.aborted) return;

  pintarIndicadores(nodos, conteos);
  pintarBandeja(nodos.bloques.bandeja.cuerpo, conteos);
  pintarEstados(nodos.bloques.estados.cuerpo, conteos);
  pintarDestacado(nodos.bloques.destacado, expedientes);
  cargarCatalogo().catch(() => null).then((catalogo) => {
    if (estado.nodos) pintarPlazos(nodos.bloques.plazos.cuerpo, conteos, expedientes, catalogo);
  });

  // Detalle de cada expediente: fechas de registro y actuaciones (recientes y evolución).
  const detalles = (await Promise.all(expedientes.slice(0, MAX_DETALLES).map((e) =>
    api.expediente(e.id, { senal: signal }).then((r) => r.datos).catch(() => null)))).filter(Boolean);
  if (!estado.nodos || signal.aborted) return;
  pintarRecientes(nodos.bloques.recientes.cuerpo, detalles);
  estado.serie = detalles;
  pintarEvolucion(nodos.bloques.evolucion.cuerpo, detalles);
}

/** Conteos por estado y por plazo. Si la lista vino completa se cuentan aquí; si no, se pregunta al servidor. */
async function contar(expedientes, total, signal) {
  const c = { total, REGISTRADO: 0, EN_TRAMITE: 0, OBSERVADO: 0, RESUELTO: 0, EN_PLAZO: 0, VENCE_HOY: 0, VENCIDO: 0 };
  if (expedientes.length >= total) {
    for (const e of expedientes) {
      if (e.estadoCodigo in c) c[e.estadoCodigo] += 1;
      if (e.indicadorVencimiento in c) c[e.indicadorVencimiento] += 1;
    }
    return c;
  }
  const consultas = [
    ...['REGISTRADO', 'EN_TRAMITE', 'OBSERVADO', 'RESUELTO'].map((v) => ({ clave: v, filtro: { estado: v } })),
    ...['EN_PLAZO', 'VENCE_HOY', 'VENCIDO'].map((v) => ({ clave: v, filtro: { vencimiento: v } }))
  ];
  await Promise.all(consultas.map(async ({ clave, filtro }) => {
    try {
      const { datos } = await api.expedientes({ ...filtro, page: 0, size: 1 }, { senal: signal });
      c[clave] = Number(datos.total) || 0;
    } catch { /* se queda en 0 */ }
  }));
  return c;
}

const porcentaje = (parte, todo) => (todo > 0 ? Math.round((parte / todo) * 100) : 0);

/* =========================================================== indicadores */

function pintarIndicadores(nodos, c) {
  const conPlazo = c.EN_PLAZO + c.VENCE_HOY + c.VENCIDO;
  nodos.indicadores.forEach(({ ind, enlace, valor, pastilla, nota }) => {
    const n = c[ind.clave] || 0;
    contarHasta(valor, n);
    if (ind.clave === 'total') {
      pastilla.textContent = `${conPlazo} con plazo`;
      nota.textContent = 'plazo vigente en días hábiles';
      enlace.setAttribute('aria-label', `En bandeja: ${n} expedientes, ${conPlazo} con plazo vigente. Ver la bandeja.`);
    } else {
      const pct = porcentaje(n, c.total);
      pastilla.textContent = `${pct} %`;
      enlace.setAttribute('aria-label', `${ind.etiqueta}: ${n}, ${pct} % del total. Ver en la bandeja.`);
    }
    pastilla.hidden = false;
  });
}

/** Anima la cifra hasta su valor (sin animación con movimiento reducido). */
function contarHasta(nodo, objetivo) {
  if (reducido()) {
    nodo.textContent = String(objetivo);
    return;
  }
  const t0 = performance.now();
  const duracion = 700;
  const paso = (t) => {
    const p = Math.min(1, (t - t0) / duracion);
    nodo.textContent = String(Math.round(objetivo * (1 - (1 - p) ** 3)));
    if (p < 1) requestAnimationFrame(paso);
  };
  requestAnimationFrame(paso);
}

/* ================================================================ bandeja */

function pintarBandeja(cuerpo, c) {
  const filas = PLAZOS.map((p) => el('li', {},
    el('a', { clase: 'resumen-fila', attrs: { href: `#/bandeja?vencimiento=${p.clave}` } },
      el('span', { clase: `muestra ${p.tono}`, attrs: { 'aria-hidden': 'true' } }),
      el('span', { clase: 'flex-1', texto: p.etiqueta }),
      el('strong', { clase: 'cifra', texto: String(c[p.clave]) }))));
  vaciar(cuerpo).append(
    el('p', { clase: 'resumen-total' }, icono('bandeja', 'h-[18px] w-[18px]'), el('strong', { texto: String(c.total) }), ` ${c.total === 1 ? 'expediente' : 'expedientes'} en total`),
    el('ul', { clase: 'resumen-filas' }, ...filas));
}

/* ============================================================== recientes */

function ultimaFecha(d) {
  const fechas = (d.actuaciones || []).map((a) => a.fechaHora).filter(Boolean).sort();
  return fechas[fechas.length - 1] || d.fechaRegistro || '';
}

function pintarRecientes(cuerpo, detalles) {
  const recientes = [...detalles].sort((a, b) => ultimaFecha(b).localeCompare(ultimaFecha(a))).slice(0, 4);
  if (recientes.length === 0) {
    vaciar(cuerpo).append(el('p', { clase: 'text-sm text-tinta-2', texto: 'Aún no hay expedientes en la bandeja.' }));
    return;
  }
  vaciar(cuerpo).append(el('ul', { clase: 'recientes' }, ...recientes.map((d, i) => escalonar(el('li', {},
    el('a', { clase: 'reciente', attrs: { href: `#/expedientes/${encodeURIComponent(d.id)}` } },
      el('span', { clase: 'reciente-icono', attrs: { 'aria-hidden': 'true' } }, icono('documento', 'h-[18px] w-[18px]')),
      el('span', { clase: 'min-w-0 flex-1' },
        el('span', { clase: 'reciente-id', texto: d.id }),
        el('span', { clase: 'reciente-asunto', texto: d.asunto })),
      insigniaEstado(d.estadoCodigo, d.estado))), i))));
}

/* ============================================================= destacado */

const RANGO_PLAZO = { VENCIDO: 0, VENCE_HOY: 1, EN_PLAZO: 2, SIN_PLAZO: 3 };
const RANGO_PRIORIDAD = { MUY_URGENTE: 0, URGENTE: 1, NORMAL: 2 };

/** El expediente abierto que más apremia: plazo, prioridad y fecha de vencimiento. */
function masApremiante(expedientes) {
  const abiertos = expedientes.filter((e) => e.estadoCodigo !== 'RESUELTO');
  return abiertos.sort((a, b) =>
    (RANGO_PLAZO[a.indicadorVencimiento] ?? 3) - (RANGO_PLAZO[b.indicadorVencimiento] ?? 3)
    || (RANGO_PRIORIDAD[a.prioridad] ?? 2) - (RANGO_PRIORIDAD[b.prioridad] ?? 2)
    || String(a.fechaVencimiento || '9999').localeCompare(String(b.fechaVencimiento || '9999'))
    || a.id.localeCompare(b.id))[0] || null;
}

function pintarDestacado(nodo, expedientes) {
  const e = masApremiante(expedientes);
  const titulo = el('p', { clase: 'destacado-etiqueta', attrs: { id: 'destacado-titulo' } },
    el('span', { clase: 'destacado-estrella', attrs: { 'aria-hidden': 'true' } }, icono('estrella', 'h-4 w-4')), 'Expediente destacado');
  if (!e) {
    vaciar(nodo).append(el('div', { clase: 'destacado-cuerpo' }, titulo,
      el('p', { clase: 'destacado-asunto', texto: 'No hay expedientes abiertos. Todo está resuelto.' })));
    return;
  }
  const plazo = plazoRelativo(e.fechaVencimiento, e.indicadorVencimiento);
  vaciar(nodo).append(el('div', { clase: 'destacado-cuerpo' },
    titulo,
    el('p', { clase: 'destacado-id', texto: e.id }),
    el('p', { clase: 'destacado-asunto', texto: e.asunto }),
    el('p', { clase: 'destacado-meta' },
      el('span', {}, icono('etiqueta', 'h-4 w-4'), e.tipo),
      el('span', { clase: 'destacado-sep', attrs: { 'aria-hidden': 'true' } }),
      el('span', {}, el('span', { clase: 'sr-only', texto: 'Prioridad ' }), textoPrioridad(e.prioridad))),
    el('p', { clase: 'destacado-plazo' }, icono('calendario', 'h-4 w-4'),
      plazo ? plazo.texto : 'Sin plazo vigente'),
    el('a', { clase: 'btn btn-claro', attrs: { href: `#/expedientes/${encodeURIComponent(e.id)}` } },
      'Ver expediente', icono('flecha-der', 'h-4 w-4'))));
}

/* ======================================================= estados (dona) */

function svg(tag, attrs = {}, ...hijos) {
  const n = document.createElementNS(NS, tag);
  for (const [k, v] of Object.entries(attrs)) if (v !== null && v !== undefined) n.setAttribute(k, String(v));
  hijos.forEach((h) => h && n.append(h));
  return n;
}

function pintarEstados(cuerpo, c) {
  const datos = ESTADOS_GRAFICO.map((x) => ({ ...x, valor: c[x.clave] || 0 }));
  const total = datos.reduce((s, x) => s + x.valor, 0);
  const R = 52;
  const anillo = svg('svg', { viewBox: '0 0 140 140', class: 'dona', 'aria-hidden': 'true', focusable: 'false' },
    svg('circle', { cx: 70, cy: 70, r: R, class: 'dona-pista', pathLength: 100 }));
  let inicio = 0;
  const hueco = total > 1 ? 1.2 : 0;
  datos.filter((x) => x.valor > 0).forEach((x, i) => {
    const largo = (x.valor / total) * 100;
    anillo.append(svg('circle', {
      cx: 70, cy: 70, r: R, pathLength: 100,
      class: `dona-tramo ${x.tono}`,
      'stroke-dasharray': `${Math.max(0.01, largo - hueco)} ${100 - Math.max(0.01, largo - hueco)}`,
      'stroke-dashoffset': String(-inicio),
      style: null
    }));
    anillo.lastChild.style.setProperty('--i', String(i));
    inicio += largo;
  });
  const leyenda = el('ul', { clase: 'leyenda' }, ...datos.map((x) => el('li', {},
    el('span', { clase: `muestra muestra-redonda ${x.tono}`, attrs: { 'aria-hidden': 'true' } }),
    el('span', { clase: 'flex-1', texto: x.etiqueta }),
    el('strong', { clase: 'cifra', texto: String(x.valor) }),
    el('span', { clase: 'leyenda-pct', texto: `(${porcentaje(x.valor, total)} %)` }))));
  vaciar(cuerpo).append(el('div', { clase: 'estados' },
    el('figure', { clase: 'dona-figura', attrs: { 'aria-label': `Distribución de ${plural(total, 'expediente')} por estado` } },
      anillo,
      el('figcaption', { clase: 'dona-centro' }, el('strong', { texto: String(total) }), el('span', { texto: 'Total' }))),
    leyenda));
}

/* ======================================================== plazos (medidor) */

function pintarPlazos(cuerpo, c, expedientes, catalogo) {
  const conPlazo = c.EN_PLAZO + c.VENCE_HOY + c.VENCIDO;
  const pct = porcentaje(c.EN_PLAZO, conPlazo);
  // Semicírculo de radio 70: el arco de avance se dibuja con stroke-dasharray sobre pathLength 100.
  const arco = 'M 20 90 A 70 70 0 0 1 160 90';
  const medidor = svg('svg', { viewBox: '0 0 180 100', class: 'medidor', 'aria-hidden': 'true', focusable: 'false' },
    svg('path', { d: arco, class: 'medidor-pista', pathLength: 100 }),
    conPlazo > 0 ? svg('path', { d: arco, class: 'medidor-avance', pathLength: 100, 'stroke-dasharray': `${pct} 100` }) : null);

  const proximo = expedientes
    .filter((e) => e.fechaVencimiento && e.indicadorVencimiento !== 'SIN_PLAZO' && e.indicadorVencimiento !== 'VENCIDO')
    .sort((a, b) => a.fechaVencimiento.localeCompare(b.fechaVencimiento))[0];
  const normal = catalogo?.prioridades?.find((p) => p.codigo === 'NORMAL');

  vaciar(cuerpo).append(el('div', { clase: 'plazos' },
    el('figure', { clase: 'medidor-figura', attrs: { 'aria-label': conPlazo > 0 ? `${pct} % de los expedientes con plazo están en plazo` : 'No hay expedientes con plazo vigente' } },
      medidor,
      el('figcaption', { clase: 'medidor-centro' },
        el('strong', { texto: conPlazo > 0 ? `${pct}%` : '—' }),
        el('span', { texto: conPlazo > 0 ? 'En plazo' : 'Sin plazos' }))),
    el('dl', { clase: 'plazos-datos' },
      el('div', {},
        el('dt', { texto: 'Próximo vencimiento' }),
        el('dd', {}, icono('reloj', 'h-5 w-5'),
          el('span', { texto: proximo ? formatoFecha(proximo.fechaVencimiento) : 'Ninguno' })),
        proximo ? el('dd', { clase: 'plazos-nota codigo', texto: proximo.id }) : null),
      el('div', {},
        el('dt', { texto: normal ? `Plazo máximo, prioridad ${etiquetaPrioridad('NORMAL', { corta: true }).toLowerCase()}` : 'Plazo máximo' }),
        el('dd', {}, icono('calendario', 'h-5 w-5'),
          el('span', { texto: normal ? `${normal.plazoMaximoDias} días hábiles` : '—' }))))));
}

/* ======================================================= evolución (línea) */

const fmtDia = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short', timeZone: 'America/Lima' });
const diaLima = (fecha) => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Lima' }).format(fecha);

/** Expedientes abiertos al cierre de cada día: registrados hasta ese día y no resueltos antes. */
function serieAbiertos(detalles, dias) {
  const hoy = new Date();
  const puntos = [];
  for (let i = dias - 1; i >= 0; i -= 1) {
    const fecha = new Date(hoy.getTime() - i * 86400000);
    const dia = diaLima(fecha);
    let abiertos = 0;
    for (const d of detalles) {
      const registro = d.fechaRegistro ? String(d.fechaRegistro).slice(0, 10) : null;
      if (!registro || registro > dia) continue;
      const resuelto = (d.actuaciones || [])
        .filter((a) => /resuelto/i.test(a.estadoResultante || ''))
        .map((a) => diaLima(aInstante(a.fechaHora) || new Date(0))).sort()[0];
      if (resuelto && resuelto <= dia) continue;
      abiertos += 1;
    }
    puntos.push({ fecha, dia, valor: abiertos });
  }
  return puntos;
}

/** Curva suave (Catmull-Rom a Bézier) que no se sale del rango vertical. */
function curva(p) {
  if (p.length < 2) return '';
  let d = `M ${p[0].x} ${p[0].y}`;
  for (let i = 0; i < p.length - 1; i += 1) {
    const p0 = p[i - 1] || p[i];
    const p1 = p[i];
    const p2 = p[i + 1];
    const p3 = p[i + 2] || p2;
    const t = 0.18;
    const c1y = Math.min(Math.max(p1.y + (p2.y - p0.y) * t, Math.min(p1.y, p2.y)), Math.max(p1.y, p2.y));
    const c2y = Math.min(Math.max(p2.y - (p3.y - p1.y) * t, Math.min(p1.y, p2.y)), Math.max(p1.y, p2.y));
    d += ` C ${(p1.x + (p2.x - p0.x) * t).toFixed(1)} ${c1y.toFixed(1)} ${(p2.x - (p3.x - p1.x) * t).toFixed(1)} ${c2y.toFixed(1)} ${p2.x} ${p2.y}`;
  }
  return d;
}

function pintarEvolucion(cuerpo, detalles) {
  const puntos = serieAbiertos(detalles, estado.rango);
  const W = 420;
  const H = 168;
  const izq = 26;
  const der = 12;
  const arriba = 14;
  const abajo = 24;
  const maximoDato = Math.max(...puntos.map((p) => p.valor), 0);
  const paso = maximoDato <= 4 ? 1 : maximoDato <= 8 ? 2 : Math.ceil(maximoDato / 4);
  // Holgura sobre el máximo, para que la curva y su globo no toquen el borde superior.
  const tope = Math.max(paso * 4, Math.ceil((maximoDato * 1.4) / paso) * paso);
  const x = (i) => izq + (i * (W - izq - der)) / (puntos.length - 1);
  const y = (v) => arriba + (H - arriba - abajo) * (1 - v / tope);
  const coords = puntos.map((p, i) => ({ x: Number(x(i).toFixed(1)), y: Number(y(p.valor).toFixed(1)) }));

  const lineas = svg('g', { class: 'grafico-rejilla' });
  for (let v = 0; v <= tope; v += paso) {
    lineas.append(svg('line', { x1: izq, x2: W - der, y1: y(v), y2: y(v) }));
    lineas.append(svg('text', { x: izq - 8, y: y(v) + 4, 'text-anchor': 'end' }, document.createTextNode(String(v))));
  }
  const etiquetas = svg('g', { class: 'grafico-ejes' });
  const cada = Math.max(1, Math.round((puntos.length - 1) / 6));
  puntos.forEach((p, i) => {
    if (i % cada !== 0 && i !== puntos.length - 1) return;
    if (i !== puntos.length - 1 && puntos.length - 1 - i < cada * 0.6) return;
    etiquetas.append(svg('text', { x: x(i), y: H - 4, 'text-anchor': 'middle' }, document.createTextNode(fmtDia.format(p.fecha))));
  });

  const linea = curva(coords);
  const area = `${linea} L ${coords[coords.length - 1].x} ${y(0)} L ${coords[0].x} ${y(0)} Z`;
  const ultimo = coords[coords.length - 1];
  const marca = svg('g', { class: 'grafico-marca' },
    svg('line', { x1: ultimo.x, x2: ultimo.x, y1: ultimo.y, y2: y(0), class: 'grafico-guia' }),
    svg('circle', { cx: ultimo.x, cy: ultimo.y, r: 5 }));
  const grafico = svg('svg', { viewBox: `0 0 ${W} ${H}`, class: 'grafico-linea', 'aria-hidden': 'true', focusable: 'false' },
    svg('defs', {}, svg('linearGradient', { id: 'relleno-evolucion', x1: 0, x2: 0, y1: 0, y2: 1 },
      svg('stop', { offset: '0%', class: 'grafico-relleno-1' }),
      svg('stop', { offset: '100%', class: 'grafico-relleno-2' }))),
    lineas, etiquetas,
    svg('path', { d: area, class: 'grafico-area', fill: 'url(#relleno-evolucion)' }),
    svg('path', { d: linea, class: 'grafico-trazo', pathLength: 1 }),
    marca);

  const primero = puntos[0];
  const final = puntos[puntos.length - 1];
  const diferencia = final.valor - primero.valor;
  const globo = el('div', { clase: 'grafico-globo', attrs: { 'aria-hidden': 'true' } },
    el('strong', { texto: plural(final.valor, 'expediente') }),
    el('span', { texto: `${diferencia >= 0 ? '+' : '−'}${Math.abs(diferencia)} desde el ${fmtDia.format(primero.fecha)}` }));
  const marco = el('div', { clase: 'grafico-marco' }, grafico, globo);
  ubicarGlobo(globo, ultimo, W, H);

  // Al pasar el puntero, el globo y la marca siguen al día más cercano.
  marco.addEventListener('pointermove', (ev) => {
    const caja = grafico.getBoundingClientRect();
    const px = ((ev.clientX - caja.left) / caja.width) * W;
    const i = Math.max(0, Math.min(puntos.length - 1, Math.round(((px - izq) / (W - izq - der)) * (puntos.length - 1))));
    const c = coords[i];
    marca.firstChild.setAttribute('x1', c.x);
    marca.firstChild.setAttribute('x2', c.x);
    marca.firstChild.setAttribute('y1', c.y);
    marca.lastChild.setAttribute('cx', c.x);
    marca.lastChild.setAttribute('cy', c.y);
    globo.firstChild.textContent = plural(puntos[i].valor, 'expediente');
    globo.lastChild.textContent = fmtDia.format(puntos[i].fecha);
    ubicarGlobo(globo, c, W, H);
  });
  marco.addEventListener('pointerleave', () => {
    marca.firstChild.setAttribute('x1', ultimo.x);
    marca.firstChild.setAttribute('x2', ultimo.x);
    marca.firstChild.setAttribute('y1', ultimo.y);
    marca.lastChild.setAttribute('cx', ultimo.x);
    marca.lastChild.setAttribute('cy', ultimo.y);
    globo.firstChild.textContent = plural(final.valor, 'expediente');
    globo.lastChild.textContent = `${diferencia >= 0 ? '+' : '−'}${Math.abs(diferencia)} desde el ${fmtDia.format(primero.fecha)}`;
    ubicarGlobo(globo, ultimo, W, H);
  });

  const resumen = `Expedientes abiertos por día en los últimos ${estado.rango} días: ${primero.valor} el ${fmtDia.format(primero.fecha)} y ${final.valor} hoy.`;
  vaciar(cuerpo).append(el('figure', { clase: 'evolucion', attrs: { 'aria-label': resumen } }, marco,
    el('figcaption', { clase: 'grafico-nota', texto: 'Expedientes abiertos al cierre de cada día (registrados y aún no resueltos).' })));
}

function ubicarGlobo(globo, punto, W, H) {
  globo.style.setProperty('--gx', `${(punto.x / W) * 100}%`);
  globo.style.setProperty('--gy', `${(punto.y / H) * 100}%`);
  globo.classList.toggle('grafico-globo-izq', punto.x / W > 0.6);
  globo.classList.toggle('grafico-globo-abajo', punto.y / H < 0.32);
}
