/**
 * Modo demostración: panel lateral de trazabilidad técnica para la exposición del curso.
 * Es el único lugar de la interfaz donde aparecen patrones de diseño y requisitos no funcionales.
 *
 * Se alimenta del campo "trazabilidad" de la última derivación (evento sgd:derivacion) y del
 * seguimiento de la notificación (evento sgd:notificacion). No es modal: la aplicación sigue
 * utilizable mientras el panel está abierto.
 */
import { api, ErrorApi, mensajeDeError } from './api.js';
import { $, el, icono, vaciar, aviso, esqueleto, toast, formatoFecha } from './ui.js';
import { esJefatura } from './auth.js';
import { responsableVisible, textoDias } from './etiquetas.js';

const CLAVE_MODO = 'sgd-otigd.demo';
const CLAVE_TRAZA = 'sgd-otigd.traza';
const CLAVE_FALLO = 'sgd-otigd.simular-fallo';
const LIMITE_RNF06_MS = 3000;

const REGLAS = {
  ReglaPorPrioridad: 'Plazo máximo según la prioridad: muy urgente en el día, urgente 1 día hábil, normal 2 días hábiles.',
  ReglaPorTipo: 'Seguridad de la Información: plazo base del tipo y destinos restringidos a INFRA_SEG o Jefatura OTIGD.'
};

const NOTIFICACION = {
  EN_PROCESO: { texto: 'En proceso (despacho asíncrono)', clase: 'demo-chip' },
  ENTREGADA: { texto: 'Entregada en la bandeja del destinatario', clase: 'demo-chip demo-chip-ok' },
  FALLIDA_EN_COLA: { texto: 'En cola de reintento (flujo de excepción 7a)', clase: 'demo-chip demo-chip-alerta' },
  SIN_CONFIRMAR: { texto: 'Sin confirmar tras 10 s de seguimiento', clase: 'demo-chip' }
};

const estado = { panel: null, interruptor: null, cuerpo: null, simulacionDisponible: true, plataformas: null };

/* ------------------------------------------------------- almacenamiento */

function leer(clave) {
  try {
    return sessionStorage.getItem(clave);
  } catch {
    return null;
  }
}

function guardar(clave, valor) {
  try {
    if (valor === null) sessionStorage.removeItem(clave);
    else sessionStorage.setItem(clave, valor);
  } catch {
    /* el modo demostración funciona igual sin almacenamiento, solo no se recuerda */
  }
}

function leerTraza() {
  try {
    return JSON.parse(leer(CLAVE_TRAZA) || 'null');
  } catch {
    return null;
  }
}

/* -------------------------------------------------------------- arranque */

/** Monta el interruptor del pie y, si el modo estaba activo, reabre el panel. */
export function iniciarDemo() {
  if (!estado.interruptor) {
    estado.interruptor = el('button', {
      clase: 'interruptor',
      attrs: { type: 'button', role: 'switch', 'aria-checked': 'false', id: 'interruptor-demo' },
      on: { click: () => alternarModo() }
    }, el('span', { clase: 'interruptor-pista', attrs: { 'aria-hidden': 'true' } }, el('span', { clase: 'interruptor-perilla' })),
    'Modo demostración');
    $('#pie-demo').append(estado.interruptor);
  }
  if (leer(CLAVE_MODO) === 'si') abrirPanel();
}

/** Al cerrar sesión: se cierra el panel y se olvida la traza (otro usuario puede ingresar). */
export function detenerDemo() {
  cerrarPanel(false);
  guardar(CLAVE_TRAZA, null);
}

function alternarModo() {
  if (estado.panel) cerrarPanel(true);
  else abrirPanel();
}

/* ----------------------------------------------------------------- panel */

function abrirPanel() {
  guardar(CLAVE_MODO, 'si');
  estado.interruptor?.setAttribute('aria-checked', 'true');
  estado.cuerpo = el('div', { clase: 'flex-1 space-y-6 overflow-y-auto px-5 py-5' });
  const cerrar = el('button', {
    clase: 'btn btn-icono btn-cabecera -mr-2', attrs: { type: 'button', 'aria-label': 'Cerrar modo demostración' },
    on: { click: () => cerrarPanel(true) }
  }, icono('cerrar'));

  estado.panel = el('aside', {
    clase: 'panel-demo sobre-azul',
    attrs: { 'aria-labelledby': 'demo-titulo', id: 'panel-demo' }
  },
    el('div', { clase: 'flex items-start justify-between gap-3 border-b border-white/15 px-5 py-4' },
      el('div', {},
        el('p', { clase: 'text-xs font-semibold uppercase tracking-[0.08em] text-azul-200', texto: 'Modo demostración' }),
        el('h2', { clase: 'mt-0.5 text-lg font-semibold', texto: 'Trazabilidad técnica', attrs: { id: 'demo-titulo' } })),
      cerrar),
    estado.cuerpo);
  $('#app').append(estado.panel);
  $('#app').classList.add('demo-abierto');
  pintar();
}

function cerrarPanel(recordar) {
  if (recordar) guardar(CLAVE_MODO, null);
  estado.interruptor?.setAttribute('aria-checked', 'false');
  estado.panel?.remove();
  estado.panel = null;
  estado.plataformas = null;
  estado.cuerpo = null;
  $('#app')?.classList.remove('demo-abierto');
  if (recordar) estado.interruptor?.focus();
}

function pintar() {
  if (!estado.cuerpo) return;
  vaciar(estado.cuerpo).append(
    el('p', { clase: 'text-sm text-azul-200', texto: 'Vista para la exposición: muestra cómo el diseño (patrones State, Strategy y Observer y los requisitos no funcionales) se ejecuta en cada derivación. No forma parte de la interfaz del operador.' }),
    seccionDerivacion(),
    seccionSimulacion(),
    seccionPlataformas()
  );
}

/* --------------------------------------------------- última derivación */

function seccionDerivacion() {
  const traza = leerTraza();
  const seccion = el('section', { attrs: { 'aria-labelledby': 'demo-derivacion' } },
    el('h3', { clase: 'demo-subtitulo', texto: 'Última derivación (CU03)', attrs: { id: 'demo-derivacion' } }));

  if (!traza) {
    seccion.append(el('p', { clase: 'demo-tarjeta text-sm text-azul-200', texto: 'Derive un expediente para ver aquí la regla aplicada, la transición de estado, los observadores y el tiempo medido.' }));
    return seccion;
  }

  const t = traza.trazabilidad || {};
  const ms = Number(t.duracionMs) || 0;
  const cumple = ms <= LIMITE_RNF06_MS;
  const barra = el('span', { clase: cumple ? 'demo-barra-relleno' : 'demo-barra-relleno demo-barra-excedida' });
  // Ancho dinámico por CSSOM: compatible con la CSP (no hay estilos en línea en el HTML).
  barra.style.width = `${Math.max(2, Math.min(100, (ms / LIMITE_RNF06_MS) * 100))}%`;
  const notif = NOTIFICACION[traza.notificacion?.estadoEntrega] || NOTIFICACION.EN_PROCESO;

  seccion.append(
    el('div', { clase: 'demo-tarjeta' },
      el('p', { clase: 'codigo text-sm font-semibold', texto: `${traza.numeroProveido} · ${traza.idExpediente}` }),
      el('p', { clase: 'mt-1 text-xs text-azul-200', texto: `Responsable: ${responsableVisible(traza.responsableActual)}` })),

    bloque('Strategy · regla de plazo', el('div', {},
      el('p', { clase: 'codigo text-sm font-semibold', texto: t.estrategiaAplicada || '—' }),
      el('p', { clase: 'mt-1 text-xs text-azul-200', texto: REGLAS[t.estrategiaAplicada] || '' }),
      el('p', { clase: 'mt-1 text-xs text-azul-200', texto: `Plazo asignado: ${textoDias(traza.plazoAsignadoDias).toLowerCase()} · vence ${formatoFecha(traza.fechaVencimiento)}` }))),

    bloque('State · transición del expediente', el('p', { clase: 'flex flex-wrap items-center gap-2 text-sm font-semibold' },
      el('span', { clase: 'demo-chip', texto: t.estadoAnterior || '—' }),
      icono('en-tramite', 'h-4 w-4 text-azul-200'),
      el('span', { clase: 'demo-chip demo-chip-ok', texto: t.estadoNuevo || '—' }))),

    bloque('Observer · observadores notificados', el('ul', { clase: 'space-y-1 text-sm' },
      ...(t.observadoresEjecutados || []).map((o) => el('li', { clase: 'flex items-center gap-2' },
        icono('check', 'h-4 w-4 text-[#8FD3A8]'), el('span', { clase: 'codigo', texto: o }))),
      ...(t.observadoresFallidos || []).map((o) => el('li', { clase: 'flex items-center gap-2' },
        icono('cerrar', 'h-4 w-4 text-[#F4A3A3]'), el('span', { clase: 'codigo', texto: `${o} (falló, aislado)` }))))),

    bloque('RNF06 · tiempo de respuesta ≤ 3 s', el('div', {},
      el('p', { clase: 'flex items-baseline justify-between gap-2 text-sm' },
        el('span', { clase: 'codigo font-semibold', texto: `${ms} ms` }),
        el('span', { clase: cumple ? 'font-semibold text-[#8FD3A8]' : 'font-semibold text-[#F4A3A3]', texto: cumple ? 'Cumple' : 'Excede el límite' })),
      el('span', { clase: 'demo-barra mt-2', attrs: { role: 'img', 'aria-label': `${ms} ms de un máximo de ${LIMITE_RNF06_MS} ms` } }, barra),
      el('p', { clase: 'mt-1 text-xs text-azul-200', texto: 'Medido en el servidor para la derivación completa (regla, transición, persistencia y publicación del evento).' }))),

    bloque('CU04 · notificación asíncrona', el('p', { clase: 'text-sm' },
      el('span', { clase: notif.clase, texto: notif.texto }),
      traza.notificacion?.intentos ? el('span', { clase: 'ml-2 text-xs text-azul-200', texto: `${traza.notificacion.intentos} intento(s)` }) : null))
  );
  return seccion;
}

function bloque(titulo, contenido) {
  return el('div', { clase: 'demo-tarjeta' },
    el('p', { clase: 'mb-2 text-xs font-semibold uppercase tracking-[0.06em] text-azul-200', texto: titulo }),
    contenido);
}

/* ------------------------------------------------ simulación de fallo */

function seccionSimulacion() {
  const seccion = el('section', { attrs: { 'aria-labelledby': 'demo-fallo' } },
    el('h3', { clase: 'demo-subtitulo', texto: 'Flujo de excepción 7a', attrs: { id: 'demo-fallo' } }));

  if (!esJefatura() || !estado.simulacionDisponible) {
    seccion.append(el('p', { clase: 'demo-tarjeta text-sm text-azul-200', texto: estado.simulacionDisponible
      ? 'La simulación del fallo del notificador solo está disponible para Jefatura OTIGD.'
      : 'El servidor no tiene habilitada la simulación (requiere el perfil demo).' }));
    return seccion;
  }

  const activo = leer(CLAVE_FALLO) === 'si';
  const interruptor = el('button', {
    clase: 'interruptor interruptor-oscuro',
    attrs: { type: 'button', role: 'switch', 'aria-checked': String(activo), 'aria-describedby': 'demo-fallo-ayuda' }
  }, el('span', { clase: 'interruptor-pista', attrs: { 'aria-hidden': 'true' } }, el('span', { clase: 'interruptor-perilla' })),
  'Simular fallo del notificador');

  interruptor.addEventListener('click', async () => {
    const nuevo = interruptor.getAttribute('aria-checked') !== 'true';
    interruptor.disabled = true;
    try {
      const { datos } = await api.simularFallo(nuevo);
      guardar(CLAVE_FALLO, datos.activo ? 'si' : null);
      interruptor.setAttribute('aria-checked', String(Boolean(datos.activo)));
      toast({
        tipo: datos.activo ? 'aviso' : 'info',
        titulo: datos.activo ? 'Fallo del notificador simulado' : 'Notificador restablecido',
        mensaje: datos.activo
          ? 'Las próximas notificaciones quedarán en cola de reintento.'
          : 'Las notificaciones en cola se reenviarán en el próximo reproceso (cada 30 s).',
        duracion: 5000
      });
    } catch (error) {
      if (error instanceof ErrorApi && (error.estado === 403 || error.estado === 404)) {
        estado.simulacionDisponible = false;
        guardar(CLAVE_FALLO, null);
        pintar();
        return;
      }
      if (!(error instanceof ErrorApi && error.estado === 401)) {
        toast({ tipo: 'error', titulo: 'No se pudo cambiar la simulación', mensaje: mensajeDeError(error) });
      }
    } finally {
      interruptor.disabled = false;
    }
  });

  seccion.append(el('div', { clase: 'demo-tarjeta' }, interruptor,
    el('p', { clase: 'mt-2 text-xs text-azul-200', attrs: { id: 'demo-fallo-ayuda' }, texto: 'Hace fallar al observador de notificación: tras 3 intentos con espera (100, 200 y 400 ms) la notificación queda en cola y se reprocesa cada 30 s. La derivación no se revierte.' })));
  return seccion;
}

/* ------------------------------------------- plataformas del Estado */

function seccionPlataformas() {
  const lista = el('div', { clase: 'space-y-2' }, esqueleto('h-12 w-full bg-white/10'), esqueleto('h-12 w-full bg-white/10'));
  const seccion = el('section', { attrs: { 'aria-labelledby': 'demo-plataformas' } },
    el('h3', { clase: 'demo-subtitulo', texto: 'Plataformas del Estado (RNF10)', attrs: { id: 'demo-plataformas' } }),
    lista);

  // Se consulta una vez por apertura del panel; los repintados por eventos reutilizan la respuesta.
  if (!estado.plataformas) estado.plataformas = api.plataformas();
  estado.plataformas.then(({ datos }) => {
    vaciar(lista).append(...datos.map((p) => el('div', { clase: 'demo-tarjeta flex items-start justify-between gap-3' },
      el('div', { clase: 'min-w-0' },
        el('p', { clase: 'text-sm font-semibold', texto: p.plataforma }),
        el('p', { clase: 'text-xs text-azul-200', texto: `${p.protocolo} · ${p.normativa}` })),
      el('span', { clase: 'demo-chip shrink-0', texto: p.estado === 'STUB_ACTIVO' ? 'Simulada' : p.estado }))));
  }).catch((error) => {
    estado.plataformas = null;
    if (error instanceof ErrorApi && error.estado === 401) return;
    vaciar(lista).append(aviso('error', 'No se pudo consultar el estado de las plataformas', mensajeDeError(error)));
  });
  return seccion;
}

/* -------------------------------------------------------------- eventos */

document.addEventListener('sgd:derivacion', (ev) => {
  guardar(CLAVE_TRAZA, JSON.stringify(ev.detail));
  pintar();
});

document.addEventListener('sgd:notificacion', (ev) => {
  const traza = leerTraza();
  if (!traza || traza.numeroProveido !== ev.detail.numeroProveido) return;
  traza.notificacion = { estadoEntrega: ev.detail.estadoEntrega, intentos: ev.detail.intentos };
  guardar(CLAVE_TRAZA, JSON.stringify(traza));
  pintar();
});
