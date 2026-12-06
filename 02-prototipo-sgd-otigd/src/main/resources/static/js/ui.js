/**
 * Utilidades de interfaz: construcción segura de nodos, iconos, avisos flotantes,
 * diálogos con foco atrapado, esqueletos de carga y formato de fechas (es-PE, America/Lima).
 *
 * Regla del cliente: ningún dato del servidor se inserta como HTML. Todo texto pasa por
 * textContent (función el()), que lo trata como texto literal aunque contenga etiquetas.
 */

const NS_SVG = 'http://www.w3.org/2000/svg';
const ZONA = 'America/Lima';
const LOCALE = 'es-PE';

/* ------------------------------------------------------------------ nodos */

/**
 * Crea un elemento. props: { clase, texto, attrs, on, dataset }.
 * Los hijos pueden ser nodos, textos (se insertan como texto literal) o null/false (se ignoran).
 */
export function el(tag, props = {}, ...hijos) {
  const nodo = document.createElement(tag);
  if (props.clase) nodo.className = props.clase;
  if (props.texto !== undefined && props.texto !== null) nodo.textContent = String(props.texto);
  if (props.attrs) {
    for (const [clave, valor] of Object.entries(props.attrs)) {
      if (valor === false || valor === null || valor === undefined) continue;
      nodo.setAttribute(clave, valor === true ? '' : String(valor));
    }
  }
  if (props.dataset) Object.assign(nodo.dataset, props.dataset);
  if (props.on) {
    for (const [evento, fn] of Object.entries(props.on)) nodo.addEventListener(evento, fn);
  }
  agregar(nodo, hijos);
  return nodo;
}

export function agregar(nodo, hijos) {
  for (const hijo of hijos.flat()) {
    if (hijo === null || hijo === undefined || hijo === false) continue;
    nodo.append(hijo instanceof Node ? hijo : document.createTextNode(String(hijo)));
  }
  return nodo;
}

export function vaciar(nodo) {
  nodo.replaceChildren();
  return nodo;
}

export const $ = (selector, raiz = document) => raiz.querySelector(selector);

/* ----------------------------------------------------------------- iconos */

// Trazos propios sobre una cuadrícula de 24 × 24, dibujados con stroke (sin relleno).
const ICONOS = {
  campana: ['M12 3a6 6 0 0 0-6 6v4l-2 3h16l-2-3V9a6 6 0 0 0-6-6z', 'M10 19a2 2 0 0 0 4 0'],
  reloj: [{ c: [12, 12, 9] }, 'M12 7v5l3 2'],
  salir: ['M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4', 'M9 8l-4 4 4 4', 'M5 12h11'],
  buscar: [{ c: [11, 11, 6.5] }, 'M20 20l-4.2-4.2'],
  cerrar: ['M6 6l12 12', 'M18 6L6 18'],
  check: ['M5 12.5l4.5 4.5L19 7'],
  alerta: ['M12 4l9 16H3z', 'M12 10v4', 'M12 17h.01'],
  info: [{ c: [12, 12, 9] }, 'M12 11v5', 'M12 8h.01'],
  error: [{ c: [12, 12, 9] }, 'M9 9l6 6', 'M15 9l-6 6'],
  registrado: [{ c: [12, 12, 7] }],
  'en-tramite': ['M5 12h13', 'M13 6l6 6-6 6'],
  observado: [{ c: [12, 12, 9] }, 'M12 7.5v5.5', 'M12 16.5h.01'],
  resuelto: [{ c: [12, 12, 9] }, 'M8 12.5l3 3 5-6'],
  calendario: [{ r: [4, 5, 16, 15, 2] }, 'M4 10h16', 'M8 3v4', 'M16 3v4'],
  documento: ['M6 3h8l4 4v14H6z', 'M14 3v4h4', 'M9 12h6', 'M9 16h6'],
  carpeta: ['M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z'],
  clip: ['M20 11l-8.5 8.5a5 5 0 0 1-7-7L13 4a3.5 3.5 0 0 1 5 5l-8.5 8.5a2 2 0 0 1-3-3L14 7'],
  escudo: ['M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z', 'M8.5 12l2.5 2.5 4.5-5'],
  enviar: ['M4 12l16-8-6 16-3-7z', 'M11 13l9-9'],
  recargar: ['M20 12a8 8 0 1 1-2.3-5.7', 'M20 4v5h-5'],
  ojo: ['M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z', { c: [12, 12, 3] }],
  'ojo-tachado': ['M2 12s3.6-7 10-7c2 0 3.7.7 5.1 1.6M22 12s-3.6 7-10 7c-2 0-3.7-.7-5.1-1.6', { c: [12, 12, 3] }, 'M4 4l16 16'],
  'chevron-izq': ['M15 6l-6 6 6 6'],
  'chevron-der': ['M9 6l6 6-6 6'],
  'chevron-abajo': ['M6 9l6 6 6-6'],
  usuario: [{ c: [12, 8, 4] }, 'M4 21a8 8 0 0 1 16 0'],
  equipo: [{ c: [9, 8, 3.5] }, 'M2.5 20a6.5 6.5 0 0 1 13 0', 'M16 4.5a3.5 3.5 0 0 1 0 7', 'M18 14a6.5 6.5 0 0 1 3.5 6'],
  candado: [{ r: [5, 11, 14, 10, 2] }, 'M8 11V8a4 4 0 0 1 8 0v3'],
  filtro: ['M4 5h16l-6 8v6l-4-2v-4z'],
  lista: ['M9 6h11', 'M9 12h11', 'M9 18h11', 'M4.5 6h.01', 'M4.5 12h.01', 'M4.5 18h.01'],
  sin_conexion: ['M2 8.5a15 15 0 0 1 20 0', 'M5.5 12a10 10 0 0 1 13 0', 'M9 15.5a5 5 0 0 1 6 0', 'M12 19h.01', 'M3 3l18 18'],
  ruta: [{ c: [6, 6, 2.5] }, { c: [18, 18, 2.5] }, 'M8.5 6H15a3 3 0 0 1 0 6H9a3 3 0 0 0 0 6h6.5'],
  bandeja: ['M3 13l2.5-7.5A2 2 0 0 1 7.4 4h9.2a2 2 0 0 1 1.9 1.5L21 13', 'M3 13v5a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-5', 'M3 13h5l1.5 2.5h5L16 13h5'],
  bitacora: ['M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z', 'M5 17a3 3 0 0 1 3-3h11', 'M9 8h6'],
  'flecha-der': ['M5 12h14', 'M13 6l6 6-6 6'],
  edificio: ['M4 21V8l8-5 8 5v13', 'M9 21v-6h6v6', 'M3 21h18', 'M9 10h.01', 'M15 10h.01'],
  rayo: ['M13 3L5 13.5h6L10 21l8-10.5h-6z'],
  etiqueta: ['M3 12V4h8l10 10-8 8z', 'M7.5 8h.01'],
  sello: [{ c: [12, 8, 4] }, 'M9 12l-1 5h8l-1-5', 'M5 20h14'],
  inicio: ['M4 11l8-7 8 7', 'M6 9.5V20h12V9.5', 'M10 20v-5h4v5'],
  capas: ['M12 4l9 4.5-9 4.5-9-4.5z', 'M3 13l9 4.5 9-4.5', 'M3 17l9 4.5 9-4.5'],
  estrella: ['M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z'],
  grafico: ['M4 20V10', 'M10 20V4', 'M16 20v-7', 'M21 20H3']
};

/** Devuelve un SVG decorativo (aria-hidden). El significado siempre va en el texto vecino. */
export function icono(nombre, clase = 'h-5 w-5 shrink-0') {
  const svg = document.createElementNS(NS_SVG, 'svg');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('fill', 'none');
  svg.setAttribute('stroke', 'currentColor');
  svg.setAttribute('stroke-width', '1.8');
  svg.setAttribute('stroke-linecap', 'round');
  svg.setAttribute('stroke-linejoin', 'round');
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('focusable', 'false');
  svg.setAttribute('class', clase);
  for (const forma of ICONOS[nombre] || []) {
    let hijo;
    if (typeof forma === 'string') {
      hijo = document.createElementNS(NS_SVG, 'path');
      hijo.setAttribute('d', forma);
    } else if (forma.c) {
      hijo = document.createElementNS(NS_SVG, 'circle');
      const [cx, cy, r] = forma.c;
      hijo.setAttribute('cx', cx);
      hijo.setAttribute('cy', cy);
      hijo.setAttribute('r', r);
    } else if (forma.r) {
      hijo = document.createElementNS(NS_SVG, 'rect');
      const [x, y, w, h, rx] = forma.r;
      hijo.setAttribute('x', x);
      hijo.setAttribute('y', y);
      hijo.setAttribute('width', w);
      hijo.setAttribute('height', h);
      hijo.setAttribute('rx', rx);
    }
    svg.append(hijo);
  }
  return svg;
}

/** Reemplaza los <span data-icono="nombre"> del HTML estático por su SVG. */
export function hidratarIconos(raiz = document) {
  raiz.querySelectorAll('[data-icono]').forEach((marcador) => {
    const svg = icono(marcador.dataset.icono, marcador.getAttribute('class') || 'h-5 w-5 shrink-0');
    marcador.replaceWith(svg);
  });
}

/* --------------------------------------------------------- avatares */

/** "Lucía Mendoza Paredes (Mesa de Partes)" → "LM" */
export function iniciales(nombre) {
  const limpio = String(nombre || '').replace(/\s*\([^)]*\)\s*/g, ' ').trim();
  const partes = limpio.split(/[\s.]+/).filter((p) => /^[A-Za-zÁÉÍÓÚÑáéíóúñ]/.test(p));
  if (partes.length === 0) return '·';
  const primera = partes[0][0];
  const segunda = partes.length > 1 ? partes[1][0] : (partes[0][1] || '');
  return `${primera}${segunda}`.toUpperCase();
}

// Nombres de clase completos y literales (Tailwind solo conserva las clases escritas).
const TONOS_AVATAR = ['avatar-t1', 'avatar-t2', 'avatar-t3', 'avatar-t4', 'avatar-t5', 'avatar-t6'];

/** Avatar decorativo con iniciales; el tono sale del nombre, así cada persona conserva su color. */
export function avatar(nombre, tamano = '') {
  let h = 0;
  for (const c of String(nombre || '')) h = (h * 31 + c.charCodeAt(0)) >>> 0;
  const tono = TONOS_AVATAR[h % TONOS_AVATAR.length];
  const clase = tamano === 'sm' ? `avatar avatar-sm ${tono}` : tamano === 'lg' ? `avatar avatar-lg ${tono}` : `avatar ${tono}`;
  return el('span', { clase, texto: iniciales(nombre), attrs: { 'aria-hidden': 'true' } });
}

/** Índice para escalonar la animación de entrada de una lista (variable CSS --i, vía CSSOM). */
export function escalonar(nodo, indice) {
  nodo.style.setProperty('--i', String(Math.min(indice, 14)));
  return nodo;
}

/** Anima la entrada de una pantalla recién montada (respeta prefers-reduced-motion vía CSS). */
export function animarEntrada(contenedor) {
  contenedor.classList.remove('vista-entrando');
  // Forzar un reflujo reinicia la animación aunque la clase ya estuviera.
  void contenedor.offsetWidth;
  contenedor.classList.add('vista-entrando');
  setTimeout(() => contenedor.classList.remove('vista-entrando'), 600);
}

/**
 * Encabezado editorial de cada pantalla: filete granate, título en serif y bajada.
 * Las acciones (botones, filtros) quedan a la derecha.
 */
export function encabezadoPagina({ titulo, descripcion, id = null, acciones = [] }) {
  return el('header', { clase: 'pagina-cabecera' },
    el('div', { clase: 'min-w-0' },
      el('span', { clase: 'pagina-filete', attrs: { 'aria-hidden': 'true' } }),
      el('h1', { clase: 'titulo-display', texto: titulo, attrs: { id } }),
      descripcion ? el('p', { clase: 'pagina-bajada', texto: descripcion }) : null),
    acciones.length ? el('div', { clase: 'pagina-acciones' }, ...acciones) : null);
}

/* ------------------------------------------------------- fechas y tiempos */

const fmtFecha = new Intl.DateTimeFormat(LOCALE, { day: 'numeric', month: 'short', year: 'numeric', timeZone: ZONA });
const fmtFechaHora = new Intl.DateTimeFormat(LOCALE, {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false, timeZone: ZONA
});
const fmtHora = new Intl.DateTimeFormat(LOCALE, { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: false, timeZone: ZONA });

/**
 * Interpreta las fechas del contrato: "2026-11-30" o "2026-11-30T09:15:00(.ffffff)", en hora de Lima
 * y sin desfase explícito. Perú no aplica horario de verano, así que el desfase es siempre -05:00.
 */
export function aInstante(iso) {
  if (!iso || typeof iso !== 'string') return null;
  if (/^\d{4}-\d{2}-\d{2}$/.test(iso)) return new Date(`${iso}T12:00:00-05:00`);
  const m = iso.match(/^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})(:\d{2})?(\.\d+)?(Z|[+-]\d{2}:\d{2})?$/);
  if (!m) return null;
  const fraccion = m[3] ? m[3].slice(0, 4) : '';
  const fecha = new Date(`${m[1]}${m[2] || ':00'}${fraccion}${m[4] || '-05:00'}`);
  return Number.isNaN(fecha.getTime()) ? null : fecha;
}

export function formatoFecha(iso) {
  const f = aInstante(iso);
  return f ? fmtFecha.format(f) : '—';
}

export function formatoFechaHora(iso) {
  const f = aInstante(iso);
  return f ? fmtFechaHora.format(f) : '—';
}

/** Fecha de hoy en Lima, p. ej. "30 nov. 2026". */
export function formatoFechaActual() {
  return fmtFecha.format(new Date());
}

export function formatoHora(fecha = new Date()) {
  return fmtHora.format(fecha);
}

/** 125 → "2:05" */
export function formatoMinutos(segundos) {
  const s = Math.max(0, Math.round(segundos));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}

export function plural(n, singular, pluralTexto = `${singular}s`) {
  return `${n} ${n === 1 ? singular : pluralTexto}`;
}

/* ---------------------------------------------------------------- avisos */

const ESTILO_TOAST = {
  exito: { icono: 'resuelto', clase: 'toast toast-exito' },
  error: { icono: 'error', clase: 'toast toast-error' },
  aviso: { icono: 'alerta', clase: 'toast toast-aviso' },
  info: { icono: 'info', clase: 'toast toast-info' }
};

/**
 * Muestra un aviso flotante. Devuelve { actualizar(opciones), cerrar() }.
 * Los errores no se cierran solos (WCAG 2.2.1); el resto se cierra a los 8 s salvo que
 * el puntero o el foco estén sobre el aviso. Una línea fina indica el tiempo restante.
 */
export function toast(opciones) {
  const zona = document.getElementById('zona-toasts');
  const nodo = el('div', { clase: 'toast' });
  let temporizador = null;
  let pausado = false;
  let restante = 0;
  let inicio = 0;
  let actual = {};

  const cerrar = () => {
    clearTimeout(temporizador);
    if (!nodo.isConnected || nodo.classList.contains('toast-saliendo')) return;
    nodo.classList.add('toast-saliendo');
    setTimeout(() => nodo.remove(), 200);
  };
  const programar = () => {
    clearTimeout(temporizador);
    if (restante > 0 && !pausado) {
      inicio = Date.now();
      temporizador = setTimeout(cerrar, restante);
    }
  };
  const pintar = (o) => {
    actual = { ...actual, ...o };
    const estilo = ESTILO_TOAST[actual.tipo || 'info'];
    const duracion = actual.duracion ?? (actual.tipo === 'error' ? 0 : 8000);
    restante = duracion;
    nodo.className = estilo.clase;
    nodo.setAttribute('role', actual.tipo === 'error' ? 'alert' : 'status');
    const cuerpo = el('div', { clase: 'min-w-0 flex-1 pt-0.5' },
      actual.titulo ? el('p', { clase: 'font-semibold leading-5 text-tinta', texto: actual.titulo }) : null,
      actual.mensaje ? el('p', { clase: 'mt-0.5 leading-5 text-tinta-2', texto: actual.mensaje }) : null,
      actual.extra || null,
      actual.accion
        ? el('button', {
            clase: 'btn btn-secundario btn-sm mt-3',
            texto: actual.accion.texto,
            attrs: { type: 'button' },
            on: { click: () => { actual.accion.fn(); cerrar(); } }
          })
        : null
    );
    let progreso = null;
    if (duracion > 0) {
      progreso = el('span', { clase: 'toast-progreso', attrs: { 'aria-hidden': 'true' } });
      progreso.style.setProperty('--duracion', `${duracion}ms`);
    }
    nodo.replaceChildren(
      el('span', { clase: 'toast-icono' }, icono(actual.icono || estilo.icono, 'h-4 w-4')),
      cuerpo,
      el('button', {
        clase: 'btn btn-fantasma btn-sm -mr-1.5 -mt-1 h-8 min-h-0 w-8 px-0 text-tinta-2',
        attrs: { type: 'button', 'aria-label': 'Cerrar aviso' },
        on: { click: cerrar }
      }, icono('cerrar', 'h-4 w-4')),
      progreso
    );
    programar();
  };

  const pausar = () => {
    if (pausado) return;
    pausado = true;
    if (restante > 0 && inicio) restante = Math.max(800, restante - (Date.now() - inicio));
    clearTimeout(temporizador);
  };
  const reanudar = () => { pausado = false; programar(); };
  nodo.addEventListener('mouseenter', pausar);
  nodo.addEventListener('mouseleave', reanudar);
  nodo.addEventListener('focusin', pausar);
  nodo.addEventListener('focusout', reanudar);

  pintar(opciones);
  zona.append(nodo);
  return { actualizar: pintar, cerrar, nodo };
}

/** Mensaje solo para lectores de pantalla (región aria-live del documento). */
export function anunciar(texto) {
  const region = document.getElementById('anunciador');
  if (!region) return;
  region.textContent = '';
  // El cambio en dos tiempos garantiza que se anuncie aunque el texto se repita.
  requestAnimationFrame(() => { region.textContent = texto; });
}

/* ------------------------------------------------- banner de conexión */

let reintentoPendiente = null;

/** Banner persistente "No se pudo contactar al servidor" con botón Reintentar. */
export function mostrarBannerRed(reintentar) {
  const banner = document.getElementById('banner-red');
  if (!banner) return;
  reintentoPendiente = reintentar;
  if (!banner.dataset.listo) {
    banner.dataset.listo = 'si';
    banner.querySelector('[data-reintentar]').addEventListener('click', () => {
      ocultarBannerRed();
      if (reintentoPendiente) reintentoPendiente();
    });
  }
  banner.hidden = false;
}

export function ocultarBannerRed() {
  const banner = document.getElementById('banner-red');
  if (banner) banner.hidden = true;
}

/* ------------------------------------------------------------ diálogos */

const SELECTOR_ENFOCABLE = [
  'a[href]', 'button:not([disabled])', 'input:not([disabled])', 'select:not([disabled])',
  'textarea:not([disabled])', 'summary', '[tabindex]:not([tabindex="-1"])'
].join(',');

export function enfocables(contenedor) {
  return [...contenedor.querySelectorAll(SELECTOR_ENFOCABLE)]
    .filter((e) => !e.closest('[hidden]') && e.getClientRects().length > 0);
}

/**
 * Abre un <dialog> como modal: el resto de la página queda inerte, Tab y Mayús+Tab circulan
 * dentro del diálogo y, al cerrarlo, el foco vuelve al control que lo abrió.
 * cerrarConFondo: un clic en el velo cierra el diálogo (paneles laterales).
 */
export function abrirDialogo(dialogo, { alCerrar, foco, cerrarConFondo = false } = {}) {
  const previo = document.activeElement;
  // Un modal deja inerte el resto de la página: los avisos flotantes se mueven dentro del
  // diálogo mientras está abierto para que sigan visibles y accesibles.
  const zonaToasts = document.getElementById('zona-toasts');
  const padreToasts = zonaToasts ? zonaToasts.parentElement : null;
  if (zonaToasts) dialogo.append(zonaToasts);
  const atrapar = (ev) => {
    if (ev.key !== 'Tab') return;
    const lista = enfocables(dialogo);
    if (lista.length === 0) return;
    const primero = lista[0];
    const ultimo = lista[lista.length - 1];
    if (ev.shiftKey && document.activeElement === primero) {
      ev.preventDefault();
      ultimo.focus();
    } else if (!ev.shiftKey && document.activeElement === ultimo) {
      ev.preventDefault();
      primero.focus();
    }
  };
  const clicFondo = (ev) => {
    if (ev.target === dialogo) dialogo.close('fondo');
  };
  dialogo.addEventListener('keydown', atrapar);
  if (cerrarConFondo) dialogo.addEventListener('click', clicFondo);
  dialogo.addEventListener('close', () => {
    dialogo.removeEventListener('keydown', atrapar);
    dialogo.removeEventListener('click', clicFondo);
    if (zonaToasts && padreToasts && zonaToasts.parentElement === dialogo) padreToasts.append(zonaToasts);
    if (previo && previo.isConnected && typeof previo.focus === 'function') previo.focus();
    if (alCerrar) alCerrar(dialogo.returnValue);
  }, { once: true });
  if (!dialogo.open) dialogo.showModal();
  const destino = typeof foco === 'function' ? foco() : foco;
  (destino || enfocables(dialogo)[0] || dialogo).focus();
}

/**
 * Diálogo de confirmación. Devuelve una promesa que resuelve true o false.
 */
export function confirmar({ titulo, mensaje, aceptar = 'Aceptar', cancelar = 'Cancelar', peligro = false }) {
  return new Promise((resolver) => {
    const idTitulo = `dlg-t-${Date.now()}`;
    const idMensaje = `${idTitulo}-m`;
    const botonAceptar = el('button', {
      clase: `btn ${peligro ? 'btn-peligro' : 'btn-primario'}`, texto: aceptar, attrs: { type: 'button' }
    });
    const botonCancelar = el('button', { clase: 'btn btn-secundario', texto: cancelar, attrs: { type: 'button' } });
    const dialogo = el('dialog', {
      clase: 'dialogo', attrs: { 'aria-labelledby': idTitulo, 'aria-describedby': idMensaje }
    },
      el('div', { clase: 'p-6' },
        el('h2', { clase: 'text-lg font-semibold', texto: titulo, attrs: { id: idTitulo } }),
        el('p', { clase: 'mt-2 text-sm text-tinta-2', texto: mensaje, attrs: { id: idMensaje } })
      ),
      el('div', { clase: 'flex justify-end gap-2 border-t border-borde px-6 py-4' }, botonCancelar, botonAceptar)
    );
    botonAceptar.addEventListener('click', () => dialogo.close('si'));
    botonCancelar.addEventListener('click', () => dialogo.close('no'));
    document.body.append(dialogo);
    abrirDialogo(dialogo, {
      foco: botonCancelar,
      alCerrar: (valor) => {
        dialogo.remove();
        resolver(valor === 'si');
      }
    });
  });
}

/* ------------------------------------------------------------ pestañas */

/**
 * Pestañas accesibles (patrón tablist de WAI-ARIA): flechas, Inicio y Fin cambian de pestaña;
 * Tab entra al panel. El contenido de cada panel se construye la primera vez que se muestra.
 * definiciones: [{ id, titulo, cuenta?, contenido: () => Node }]
 */
export function pestanas(prefijo, definiciones, inicial, alCambiar = () => {}, etiqueta = 'Secciones del expediente') {
  const barra = el('div', {
    clase: 'flex overflow-x-auto overflow-y-hidden border-b border-borde px-2 sm:px-4',
    attrs: { role: 'tablist', 'aria-label': etiqueta }
  });
  const paneles = el('div');
  const items = definiciones.map((def) => {
    const idTab = `${prefijo}-tab-${def.id}`;
    const idPanel = `${prefijo}-panel-${def.id}`;
    const boton = el('button', {
      clase: 'pestana',
      attrs: { type: 'button', role: 'tab', id: idTab, 'aria-controls': idPanel, 'aria-selected': 'false', tabindex: '-1' }
    }, def.titulo, def.cuenta !== undefined ? el('span', { clase: 'pestana-cuenta', texto: def.cuenta }) : null);
    const panel = el('div', { attrs: { role: 'tabpanel', id: idPanel, 'aria-labelledby': idTab, tabindex: '0', hidden: true } });
    barra.append(boton);
    paneles.append(panel);
    return { def, boton, panel, construido: false };
  });

  const seleccionar = (id, enfocar = false) => {
    items.forEach((item) => {
      const activo = item.def.id === id;
      item.boton.setAttribute('aria-selected', String(activo));
      item.boton.tabIndex = activo ? 0 : -1;
      item.panel.hidden = !activo;
      if (activo && !item.construido) {
        item.panel.append(item.def.contenido());
        item.construido = true;
      }
      if (activo && enfocar) item.boton.focus();
    });
    alCambiar(id);
  };

  items.forEach((item) => item.boton.addEventListener('click', () => seleccionar(item.def.id)));
  barra.addEventListener('keydown', (ev) => {
    const i = items.findIndex((item) => item.boton === document.activeElement);
    if (i < 0) return;
    let destino = null;
    if (ev.key === 'ArrowRight') destino = (i + 1) % items.length;
    else if (ev.key === 'ArrowLeft') destino = (i - 1 + items.length) % items.length;
    else if (ev.key === 'Home') destino = 0;
    else if (ev.key === 'End') destino = items.length - 1;
    if (destino === null) return;
    ev.preventDefault();
    seleccionar(items[destino].def.id, true);
  });

  const existe = items.some((item) => item.def.id === inicial);
  seleccionar(existe ? inicial : items[0].def.id);
  return el('div', {}, barra, paneles);
}

/* ---------------------------------------------------- estados de carga */

export function esqueleto(clase = 'h-4 w-full') {
  return el('div', { clase: `esqueleto ${clase}`, attrs: { 'aria-hidden': 'true' } });
}

/** Bloque de carga accesible: visualmente esqueletos, para lectores "Cargando…". */
export function cargando(etiqueta, ...bloques) {
  return el('div', { attrs: { role: 'status', 'aria-live': 'polite' } },
    el('span', { clase: 'sr-only', texto: etiqueta }),
    ...bloques
  );
}

/** Estado vacío con dirección: qué pasó y qué puede hacer el usuario. */
export function estadoVacio({ icono: nombreIcono = 'documento', titulo, mensaje, accion }) {
  return el('div', { clase: 'vacio flex flex-col items-center px-6 py-14 text-center' },
    el('span', { clase: 'vacio-marca' }, icono(nombreIcono, 'h-6 w-6')),
    el('p', { clase: 'mt-2 text-base font-bold text-tinta', texto: titulo }),
    mensaje ? el('p', { clase: 'mt-1 max-w-sm text-sm text-tinta-2', texto: mensaje }) : null,
    accion
      ? el('button', {
          clase: 'btn btn-secundario mt-4', texto: accion.texto, attrs: { type: 'button' }, on: { click: accion.fn }
        })
      : null
  );
}

/** Aviso en línea (alerta) con icono y texto. tipo: error | aviso | exito | info. */
// Nombres de clase completos y literales: Tailwind solo conserva las clases que encuentra escritas.
const ESTILO_AVISO = {
  error: { clase: 'aviso aviso-error', icono: 'error' },
  aviso: { clase: 'aviso aviso-aviso', icono: 'alerta' },
  exito: { clase: 'aviso aviso-exito', icono: 'resuelto' },
  info: { clase: 'aviso aviso-info', icono: 'info' }
};

export function aviso(tipo, titulo, mensaje, ...extra) {
  const estilo = ESTILO_AVISO[tipo] || ESTILO_AVISO.info;
  return el('div', { clase: estilo.clase, attrs: { role: tipo === 'error' ? 'alert' : 'status' } },
    icono(estilo.icono, 'mt-0.5 h-5 w-5 shrink-0'),
    el('div', { clase: 'min-w-0' },
      titulo ? el('p', { clase: 'font-semibold', texto: titulo }) : null,
      mensaje ? el('p', { clase: titulo ? 'mt-0.5' : '', texto: mensaje }) : null,
      ...extra
    )
  );
}
