/**
 * CU03 Derivar expediente: panel lateral en dos pasos (datos → revisión del proveído) y
 * seguimiento de la notificación al destinatario (CU04) hasta que se entrega o queda en cola.
 *
 * El proveído se presenta como el documento que se emite; su sello de recepción refleja el
 * estado real de la notificación consultado al servidor.
 */
import { api, ErrorApi, ErrorRed, mensajeDeError } from './api.js';
import {
  el, icono, vaciar, aviso, toast, confirmar, esqueleto, cargando, anunciar,
  formatoFecha, formatoFechaHora, formatoHora, formatoFechaActual
} from './ui.js';
import { sesionActual, ROLES, marcarErrorCampo, limpiarErrorCampo, ocupado } from './auth.js';
import {
  responsableActual, responsableVisible, textoDias, cargarCatalogo, etiquetaPrioridad
} from './etiquetas.js';

// Límites del contrato (docs/API_V2.md, sección 4.3).
const MAX_TRAMITE = 150;
const MAX_INDICACIONES = 1000;
const INTERVALO_SONDEO_MS = 500;
const LIMITE_SONDEO_MS = 10000;

/** Regla del contrato (sección 6.1): Seguridad de la Información solo se deriva a INFRA_SEG o a Jefatura. */
const TIPO_SEGURIDAD = 'SEGURIDAD_INFO';
const EQUIPO_SEGURIDAD = 'INFRA_SEG';

// Pasos de la derivación (nombres de clase completos: Tailwind conserva solo las clases escritas).
const CLASE_ETAPA = { hecha: 'der-etapa der-etapa-hecha', activa: 'der-etapa der-etapa-activa', pendiente: 'der-etapa' };
const NOMBRES_PASO = ['Datos', 'Revisión', 'Emitido'];

// Nombres de clase completos y literales para el punto de color de cada prioridad.
const PUNTO_PRIORIDAD = {
  MUY_URGENTE: 'prio-punto prio-punto-muy_urgente',
  URGENTE: 'prio-punto prio-punto-urgente',
  NORMAL: 'prio-punto prio-punto-normal'
};

/** Marca de confirmación que se dibuja con un trazo (decorativa). */
function checkAnimado() {
  const ns = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(ns, 'svg');
  svg.setAttribute('viewBox', '0 0 44 44');
  svg.setAttribute('fill', 'none');
  svg.setAttribute('stroke', 'currentColor');
  svg.setAttribute('stroke-width', '2.5');
  svg.setAttribute('stroke-linecap', 'round');
  svg.setAttribute('stroke-linejoin', 'round');
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('class', 'check-trazo');
  const circulo = document.createElementNS(ns, 'circle');
  circulo.setAttribute('cx', '22');
  circulo.setAttribute('cy', '22');
  circulo.setAttribute('r', '20');
  const trazo = document.createElementNS(ns, 'path');
  trazo.setAttribute('d', 'M13.5 22.5l6 6 11-12');
  svg.append(circulo, trazo);
  return svg;
}

/* ===================================================== proveído y sello */

/**
 * Documento del proveído. datos: { numero, fecha, expediente:{id, asunto}, origen, destino, tramite,
 * prioridad, plazoDias, vence, indicaciones }. opciones: { compacto, sello }.
 */
export function hojaProveido(datos, { compacto = false, sello = null } = {}) {
  const numero = datos.numero
    ? el('span', { clase: 'codigo', texto: datos.numero })
    : el('span', { clase: 'text-base font-normal italic text-tinta-2', texto: 'se asigna al emitir' });
  const fecha = datos.fecha ? formatoFechaHora(datos.fecha) : formatoFechaActual();

  const campos = el('dl', { clase: 'hoja-campos' },
    campo('De', datos.origen),
    campo('Para', datos.destino),
    campo('Trámite', datos.tramite),
    campo('Prioridad', etiquetaPrioridad(datos.prioridad)),
    campo('Plazo', textoDias(datos.plazoDias)),
    datos.vence !== undefined ? campo('Vence', datos.vence ? formatoFecha(datos.vence) : 'Se calcula al emitir') : null
  );

  return el('article', { clase: compacto ? 'hoja-proveido hoja-compacta' : 'hoja-proveido' },
    el('header', { clase: 'flex flex-wrap items-start justify-between gap-x-4 gap-y-1' },
      el('div', {},
        el('p', { clase: 'hoja-membrete', texto: 'Junta Nacional de Justicia · OTIGD' }),
        el('h3', { clase: 'mt-1 font-serif text-xl font-semibold text-tinta' }, 'Proveído N.° ', numero)),
      el('p', { clase: 'text-xs text-tinta-2', texto: `Lima, ${fecha}` })),
    datos.expediente
      ? el('p', { clase: 'mt-3 text-sm text-tinta' },
          el('span', { clase: 'font-semibold', texto: 'Expediente ' }),
          el('span', { clase: 'codigo font-semibold', texto: datos.expediente.id }),
          ` — ${datos.expediente.asunto}`)
      : null,
    campos,
    el('div', { clase: 'mt-4' },
      el('p', { clase: 'hoja-etiqueta', texto: 'Indicaciones' }),
      el('p', { clase: 'mt-1 whitespace-pre-line break-words font-serif text-[15px] leading-6 text-tinta', texto: datos.indicaciones })),
    sello ? el('div', { clase: 'hoja-sello' }, sello) : null
  );
}

function campo(etiqueta, valor) {
  return el('div', { clase: 'hoja-fila' },
    el('dt', { clase: 'hoja-etiqueta', texto: etiqueta }),
    el('dd', { clase: 'break-words text-sm text-tinta', texto: valor || '—' }));
}

const SELLOS = {
  EN_PROCESO: { clase: 'sello sello-enviando', titulo: 'Enviando…', detalle: 'Notificando al destinatario' },
  ENTREGADA: { clase: 'sello sello-entregado', titulo: 'Entregada', detalle: 'Notificación recibida' },
  FALLIDA_EN_COLA: { clase: 'sello sello-cola', titulo: 'En cola de reintento', detalle: 'Se reenviará automáticamente' },
  SIN_CONFIRMAR: { clase: 'sello sello-enviando', titulo: 'Sin confirmar', detalle: 'La notificación sigue en proceso' }
};

const TEXTO_NOTIFICACION = {
  EN_PROCESO: 'Notificación: enviando al destinatario…',
  ENTREGADA: 'Notificación entregada al destinatario.',
  FALLIDA_EN_COLA: 'Notificación en cola de reintento: el sistema la reenviará automáticamente.',
  SIN_CONFIRMAR: 'La notificación sigue en proceso. Verifíquela más tarde en la bandeja del destinatario.'
};

/** Sello de recepción para un estado de entrega. */
export function selloNotificacion(estadoEntrega, intentos) {
  const s = SELLOS[estadoEntrega] || SELLOS.EN_PROCESO;
  const detalle = estadoEntrega === 'ENTREGADA'
    ? `${s.detalle} · ${formatoHora().slice(0, 5)}`
    : estadoEntrega === 'FALLIDA_EN_COLA' && intentos ? `${intentos} intentos · ${s.detalle.toLowerCase()}` : s.detalle;
  return el('div', { clase: s.clase },
    el('span', { clase: 'sello-titulo', texto: s.titulo }),
    el('span', { clase: 'sello-detalle', texto: detalle }));
}

function lineaNotificacion(estadoEntrega) {
  const iconos = { EN_PROCESO: 'reloj', ENTREGADA: 'resuelto', FALLIDA_EN_COLA: 'alerta', SIN_CONFIRMAR: 'reloj' };
  const colores = { EN_PROCESO: 'text-tinta-2', ENTREGADA: 'text-exito', FALLIDA_EN_COLA: 'text-aviso', SIN_CONFIRMAR: 'text-tinta-2' };
  return el('p', { clase: `mt-2 flex items-start gap-1.5 text-sm font-semibold ${colores[estadoEntrega] || 'text-tinta-2'}` },
    icono(iconos[estadoEntrega] || 'reloj', 'mt-0.5 h-4 w-4 shrink-0'), TEXTO_NOTIFICACION[estadoEntrega] || TEXTO_NOTIFICACION.EN_PROCESO);
}

/**
 * Consulta el estado de la notificación cada 500 ms durante 10 s como máximo.
 * alCambiar({estadoEntrega, intentos}) recibe cada cambio; al agotar el tiempo informa SIN_CONFIRMAR.
 */
async function seguirNotificacion(numero, inicial, alCambiar) {
  let actual = inicial || { estadoEntrega: 'EN_PROCESO', intentos: 0 };
  alCambiar(actual);
  const limite = Date.now() + LIMITE_SONDEO_MS;
  while (actual.estadoEntrega === 'EN_PROCESO' && Date.now() < limite) {
    await new Promise((r) => setTimeout(r, INTERVALO_SONDEO_MS));
    try {
      const { datos } = await api.estadoNotificacion(numero);
      if (datos.estadoEntrega !== actual.estadoEntrega || datos.intentos !== actual.intentos) {
        actual = datos;
        alCambiar(actual);
      }
    } catch (error) {
      if (error instanceof ErrorApi && error.estado === 401) return actual;
      // Un fallo puntual del sondeo no detiene el seguimiento hasta el límite de tiempo.
    }
  }
  if (actual.estadoEntrega === 'EN_PROCESO') {
    actual = { ...actual, estadoEntrega: 'SIN_CONFIRMAR' };
    alCambiar(actual);
  }
  return actual;
}

/* ========================================================== panel CU03 */

/**
 * Abre el panel "Derivar expediente".
 * opciones.recargar(): Promise<detalle|null> vuelve a leer el expediente (tras un 409).
 * opciones.alEmitir(respuesta): se llama tras el 201.
 */
export async function abrirDerivacion(expedienteInicial, { recargar, alEmitir }) {
  let exp = expedienteInicial;
  let catalogo = null;
  let paso = 'datos';
  let enviando = false;
  let emitido = false;
  let vistaPrevia = null;
  let temporizadorVista = null;

  const f = {
    tipoDestino: 'USUARIO',
    codigoDestino: '',
    prioridad: exp.prioridad || 'NORMAL',
    plazoDias: null,
    tramite: '',
    indicaciones: '',
    conformidad: false
  };

  /* ------------------------------------------------ estructura del panel */
  const idTitulo = 'der-titulo';
  const titulo = el('h2', { texto: 'Derivar expediente', attrs: { id: idTitulo } });
  const subtitulo = el('p', { clase: 'mt-1 text-sm text-tinta-2' });
  const indicadorPaso = el('ol', { clase: 'der-paso', attrs: { 'aria-label': 'Pasos de la derivación' } });
  const cuerpo = el('div', { clase: 'der-cuerpo flex-1 overflow-y-auto px-5 py-6 sm:px-7' });
  const pie = el('div', { clase: 'der-pie' });
  const botonCerrar = el('button', {
    clase: 'btn btn-fantasma btn-icono -mr-2', attrs: { type: 'button', 'aria-label': 'Cerrar panel' },
    on: { click: () => intentarCerrar() }
  }, icono('cerrar'));

  const panel = el('dialog', { clase: 'panel-lateral', attrs: { 'aria-labelledby': idTitulo } },
    el('div', { clase: 'flex h-full flex-col' },
      el('div', { clase: 'der-cabecera' },
        el('div', { clase: 'min-w-0' }, titulo, subtitulo),
        el('div', { clase: 'flex items-center gap-4' }, el('div', { clase: 'max-md:hidden' }, indicadorPaso), botonCerrar)),
      cuerpo,
      pie));

  panel.addEventListener('keydown', (ev) => {
    if (ev.key !== 'Escape' || ev.defaultPrevented) return;
    ev.preventDefault();
    intentarCerrar();
  });

  // Medir el espacio real disponible también contempla pie, banner y cambios de tamaño.
  const contenido = document.getElementById('contenido');
  function ajustarPanel() {
    const caja = contenido.getBoundingClientRect();
    for (const propiedad of ['top', 'left', 'width', 'height']) panel.style[propiedad] = `${caja[propiedad]}px`;
  }
  const medidas = new ResizeObserver(ajustarPanel);
  medidas.observe(contenido);
  window.addEventListener('resize', ajustarPanel);
  document.body.classList.add('derivando');
  document.body.append(panel);
  panel.addEventListener('close', () => {
    medidas.disconnect();
    window.removeEventListener('resize', ajustarPanel);
    document.body.classList.remove('derivando');
    panel.remove();
  }, { once: true });

  // El panel cubre el contenido; la navegación y el cierre de sesión siguen disponibles.
  panel.show();
  ajustarPanel();
  botonCerrar.focus();
  pintarSubtitulo();
  vaciar(cuerpo).append(cargando('Cargando destinatarios…',
    esqueleto('h-4 w-32'), esqueleto('mt-2 h-10 w-full'), esqueleto('mt-6 h-4 w-32'), esqueleto('mt-2 h-10 w-full'),
    esqueleto('mt-6 h-4 w-32'), esqueleto('mt-2 h-24 w-full')));

  try {
    catalogo = await cargarCatalogo();
  } catch (error) {
    vaciar(cuerpo).append(aviso('error', 'No se pudieron cargar los destinatarios', mensajeDeError(error)));
    vaciar(pie).append(botonSecundario('Cerrar', () => panel.close()));
    return;
  }
  if (!panel.isConnected) return;
  f.plazoDias = plazoMaximo(f.prioridad);
  pintarDatos();

  /* --------------------------------------------------------- utilidades */

  function pintarSubtitulo() {
    subtitulo.replaceChildren(el('span', { clase: 'codigo font-semibold text-azul-900', texto: exp.id }), ` · ${exp.tipo}`);
  }

  function plazoMaximo(prioridad) {
    const p = catalogo.prioridades.find((x) => x.codigo === prioridad);
    const porPrioridad = p ? p.plazoMaximoDias : 2;
    return exp.tipoCodigo === TIPO_SEGURIDAD ? Math.min(porPrioridad, exp.tipoPlazoBaseDias) : porPrioridad;
  }

  function destinos(tipo) {
    const actual = responsableActual(exp.responsableActual);
    const soloSeguridad = exp.tipoCodigo === TIPO_SEGURIDAD;
    if (tipo === 'EQUIPO') {
      return catalogo.equipos
        .filter((e) => !(actual && actual.tipo === 'EQUIPO' && actual.nombre === e.nombre))
        .filter((e) => !soloSeguridad || e.codigo === EQUIPO_SEGURIDAD)
        .map((e) => ({ valor: e.codigo, texto: `${e.nombre} (${e.siglas})`, grupo: 'Equipos OTIGD' }));
    }
    return catalogo.destinatarios
      .filter((u) => !(actual && actual.tipo === 'USUARIO' && actual.codigo === u.username))
      .filter((u) => !soloSeguridad || u.equipo === EQUIPO_SEGURIDAD || u.rol === 'JEFATURA_OTIGD')
      .map((u) => ({ valor: u.username, texto: u.nombreCompleto, grupo: ROLES[u.rol] || u.rol }));
  }

  function nombreDestino() {
    const op = destinos(f.tipoDestino).find((d) => d.valor === f.codigoDestino);
    return op ? op.texto : f.codigoDestino;
  }

  function marcarPaso(n) {
    indicadorPaso.hidden = !n;
    const nodos = [];
    NOMBRES_PASO.forEach((nombre, i) => {
      const numero = i + 1;
      const hecha = numero < n || (n === 3 && numero === 3);
      const situacion = hecha ? 'hecha' : numero === n ? 'activa' : 'pendiente';
      nodos.push(el('li', { clase: CLASE_ETAPA[situacion], attrs: { 'aria-current': numero === n ? 'step' : false } },
        el('span', { clase: 'der-numero', attrs: { 'aria-hidden': 'true' } }, hecha ? icono('check', 'h-3 w-3') : String(numero)),
        nombre));
      if (numero < NOMBRES_PASO.length) {
        nodos.push(el('li', { clase: numero < n ? 'der-separador der-separador-hecho' : 'der-separador', attrs: { 'aria-hidden': 'true' } }));
      }
    });
    indicadorPaso.replaceChildren(...nodos);
  }

  function botonSecundario(texto, fn) {
    return el('button', { clase: 'btn btn-secundario', texto, attrs: { type: 'button' }, on: { click: fn } });
  }

  const formularioSucio = () => f.tramite.trim() || f.indicaciones.trim() || f.codigoDestino;

  async function intentarCerrar() {
    if (enviando) return;
    if (!emitido && paso !== 'bloqueado' && formularioSucio()) {
      const descartar = await confirmar({
        titulo: '¿Descartar el proveído?',
        mensaje: 'Los datos ingresados no se guardarán y el expediente no se derivará.',
        aceptar: 'Descartar',
        cancelar: 'Seguir editando',
        peligro: true
      });
      if (!descartar) return;
    }
    panel.close();
  }

  /* -------------------------------------------------------- paso 1: datos */

  function pintarDatos({ mensaje = null, errores = [] } = {}) {
    paso = 'datos';
    titulo.textContent = 'Derivar expediente';
    marcarPaso(1);
    const maximo = plazoMaximo(f.prioridad);
    if (f.plazoDias === null || f.plazoDias > maximo) f.plazoDias = maximo;

    const zonaMensaje = el('div', { clase: 'mb-5 empty:hidden', attrs: { 'aria-live': 'polite' } });
    if (mensaje) zonaMensaje.append(mensaje);

    // Tipo de destino
    const radiosTipo = [['USUARIO', 'Una persona', 'usuario'], ['EQUIPO', 'Un equipo', 'equipo']].map(([valor, texto, ic]) => {
      const input = el('input', {
        clase: 'peer sr-only',
        attrs: { type: 'radio', name: 'der-tipo', id: `der-tipo-${valor.toLowerCase()}`, value: valor, checked: f.tipoDestino === valor }
      });
      input.addEventListener('change', () => {
        f.tipoDestino = valor;
        f.codigoDestino = '';
        pintarOpciones();
        refrescarVista();
      });
      return el('div', {}, input,
        el('label', { clase: 'opcion-segmento', attrs: { for: input.id } }, icono(ic, 'h-4 w-4'), texto));
    });

    // Destinatario
    const selectDestino = el('select', { clase: 'campo', attrs: { id: 'der-destino', 'aria-describedby': 'der-destino-ayuda', required: true } });
    selectDestino.addEventListener('change', () => {
      f.codigoDestino = selectDestino.value;
      limpiarErrorCampo(selectDestino);
      refrescarVista();
    });
    const ayudaDestino = el('p', { clase: 'ayuda', attrs: { id: 'der-destino-ayuda' } });

    function pintarOpciones() {
      const opciones = destinos(f.tipoDestino);
      vaciar(selectDestino).append(el('option', {
        texto: opciones.length ? 'Seleccione…' : 'No hay destinatarios disponibles', attrs: { value: '' }
      }));
      const grupos = new Map();
      opciones.forEach((o) => {
        if (!grupos.has(o.grupo)) grupos.set(o.grupo, el('optgroup', { attrs: { label: o.grupo } }));
        grupos.get(o.grupo).append(el('option', { texto: o.texto, attrs: { value: o.valor } }));
      });
      grupos.forEach((g) => selectDestino.append(g));
      if (!opciones.some((o) => o.valor === f.codigoDestino)) f.codigoDestino = '';
      selectDestino.value = f.codigoDestino;
      const partes = [];
      const actual = responsableActual(exp.responsableActual);
      if (actual && actual.tipo === f.tipoDestino) {
        partes.push(`No incluye al responsable actual (${responsableVisible(exp.responsableActual)}).`);
      }
      if (exp.tipoCodigo === TIPO_SEGURIDAD) {
        partes.push('Los expedientes de Seguridad de la Información solo se derivan al equipo de Infraestructura y Seguridad, a sus integrantes o a Jefatura OTIGD.');
      }
      ayudaDestino.textContent = partes.join(' ');
      ayudaDestino.hidden = partes.length === 0;
    }

    // Prioridad
    const radiosPrioridad = catalogo.prioridades.map((p) => {
      const input = el('input', {
        clase: 'peer sr-only',
        attrs: { type: 'radio', name: 'der-prioridad', id: `der-prioridad-${p.codigo.toLowerCase()}`, value: p.codigo, checked: f.prioridad === p.codigo }
      });
      input.addEventListener('change', () => {
        f.prioridad = p.codigo;
        f.plazoDias = plazoMaximo(p.codigo);
        pintarPlazo();
        refrescarVista();
        anunciar(`Plazo ajustado a ${textoDias(f.plazoDias)}.`);
      });
      return el('div', {}, input, el('label', { clase: 'opcion-tarjeta', attrs: { for: input.id } },
        el('span', { clase: 'prio-marca font-bold' },
          el('span', { clase: PUNTO_PRIORIDAD[p.codigo] || 'prio-punto', attrs: { 'aria-hidden': 'true' } }),
          etiquetaPrioridad(p.codigo, { corta: true })),
        el('span', { clase: 'mt-0.5 text-xs text-tinta-2', texto: `Máximo: ${textoDias(p.plazoMaximoDias).toLowerCase()}` }),
        el('span', { clase: 'opcion-check', attrs: { 'aria-hidden': 'true' } }, icono('check', 'h-3 w-3'))));
    });

    // Plazo (solo valores permitidos)
    const selectPlazo = el('select', { clase: 'campo', attrs: { id: 'der-plazo', 'aria-describedby': 'der-plazo-ayuda' } });
    const ayudaPlazo = el('p', { clase: 'ayuda', attrs: { id: 'der-plazo-ayuda' } });
    selectPlazo.addEventListener('change', () => {
      f.plazoDias = Number(selectPlazo.value);
      limpiarErrorCampo(selectPlazo);
      refrescarVista();
    });
    function pintarPlazo() {
      const maximo = plazoMaximo(f.prioridad);
      vaciar(selectPlazo);
      for (let d = 0; d <= maximo; d += 1) selectPlazo.append(el('option', { texto: textoDias(d), attrs: { value: d } }));
      selectPlazo.value = String(f.plazoDias);
      const porTipo = exp.tipoCodigo === TIPO_SEGURIDAD && maximo < (catalogo.prioridades.find((x) => x.codigo === f.prioridad)?.plazoMaximoDias ?? maximo);
      ayudaPlazo.textContent = porTipo
        ? `Máximo ${textoDias(maximo).toLowerCase()}: los expedientes de Seguridad de la Información tienen un plazo base de ${textoDias(exp.tipoPlazoBaseDias).toLowerCase()}.`
        : `Máximo para la prioridad elegida: ${textoDias(maximo).toLowerCase()}. La fecha de vencimiento se calcula en días hábiles al emitir.`;
    }

    // Trámite e indicaciones con contador
    const tramite = el('input', {
      clase: 'campo', attrs: { id: 'der-tramite', type: 'text', maxlength: MAX_TRAMITE, required: true, placeholder: 'Ej.: Evaluación técnica y atención', 'aria-describedby': 'der-tramite-cuenta' }
    });
    tramite.value = f.tramite;
    const cuentaTramite = contador('der-tramite-cuenta', tramite, MAX_TRAMITE, (v) => { f.tramite = v; refrescarVista(); });

    const indicaciones = el('textarea', {
      clase: 'campo', attrs: { id: 'der-indicaciones', rows: '5', maxlength: MAX_INDICACIONES, required: true, placeholder: 'Instrucciones para el destinatario', 'aria-describedby': 'der-indicaciones-cuenta' }
    });
    indicaciones.value = f.indicaciones;
    const cuentaIndicaciones = contador('der-indicaciones-cuenta', indicaciones, MAX_INDICACIONES, (v) => { f.indicaciones = v; refrescarVista(); });

    // Conformidad
    const conformidad = el('input', {
      clase: 'mt-0.5 h-5 w-5 shrink-0 accent-azul-900', attrs: { type: 'checkbox', id: 'der-conformidad', checked: f.conformidad, 'aria-describedby': 'der-conformidad-ayuda' }
    });
    conformidad.addEventListener('change', () => {
      f.conformidad = conformidad.checked;
      limpiarErrorCampo(conformidad);
    });

    // Vista previa en vivo del proveído (solo en pantallas anchas; decorativa para lectores de pantalla,
    // que revisan el documento completo en el paso 2).
    const previa = el('div', { clase: 'mt-0' });
    vistaPrevia = previa;

    const form = el('form', {
      attrs: { id: 'form-derivar', novalidate: true },
      on: { submit: (ev) => { ev.preventDefault(); revisar(); } }
    },
      el('fieldset', { attrs: { 'data-campo': true } },
        el('legend', { clase: 'etiqueta', texto: 'Derivar a' }),
        el('div', { clase: 'segmentado' }, ...radiosTipo)),
      el('div', { attrs: { 'data-campo': true } },
        el('label', { clase: 'etiqueta', texto: 'Destinatario', attrs: { for: 'der-destino' } }),
        selectDestino, ayudaDestino),
      el('fieldset', { attrs: { 'data-campo': true } },
        el('legend', { clase: 'etiqueta', texto: 'Prioridad' }),
        el('div', { clase: 'grid grid-cols-1 gap-2.5 sm:grid-cols-3' }, ...radiosPrioridad)),
      el('div', { attrs: { 'data-campo': true } },
        el('label', { clase: 'etiqueta', texto: 'Plazo de atención', attrs: { for: 'der-plazo' } }),
        selectPlazo, ayudaPlazo),
      el('div', { attrs: { 'data-campo': true } },
        el('div', { clase: 'flex items-baseline justify-between gap-2' },
          el('label', { clase: 'etiqueta', texto: 'Trámite', attrs: { for: 'der-tramite' } }), cuentaTramite),
        tramite),
      el('div', { attrs: { 'data-campo': true } },
        el('div', { clase: 'flex items-baseline justify-between gap-2' },
          el('label', { clase: 'etiqueta', texto: 'Indicaciones', attrs: { for: 'der-indicaciones' } }), cuentaIndicaciones),
        indicaciones),
      el('div', { attrs: { 'data-campo': true } },
        el('div', { clase: 'conformidad' },
          conformidad,
          el('div', {},
            el('label', { clase: 'text-sm font-semibold text-tinta', texto: 'Doy conformidad al proveído', attrs: { for: 'der-conformidad' } }),
            el('p', { clase: 'ayuda', texto: 'Equivale a la firma del proveído. En este prototipo la firma digital se simula.', attrs: { id: 'der-conformidad-ayuda' } }))))
    );

    pintarOpciones();
    pintarPlazo();
    vaciar(cuerpo).append(zonaMensaje, el('div', { clase: 'der-espacio' },
      form,
      el('aside', { clase: 'der-vista-previa', attrs: { 'aria-hidden': 'true' } },
        el('p', { clase: 'der-vista-titulo' }, 'Vista previa del proveído', el('span', { clase: 'vivo', texto: 'En vivo' })),
        previa)));
    refrescarVista();
    cuerpo.scrollTop = 0;

    vaciar(pie).append(
      el('p', { clase: 'der-pie-nota', texto: 'Los datos no se guardan hasta emitir el proveído.' }),
      botonSecundario('Cancelar', () => intentarCerrar()),
      el('button', { clase: 'btn btn-primario', attrs: { type: 'submit', form: 'form-derivar' } }, 'Revisar proveído', icono('flecha-der', 'h-4 w-4'))
    );

    if (errores.length) mostrarErroresServidor(errores);
  }

  /** Repinta la vista previa con los datos actuales del formulario (agrupando cambios seguidos). */
  function refrescarVista() {
    if (!vistaPrevia) return;
    clearTimeout(temporizadorVista);
    temporizadorVista = setTimeout(() => {
      if (!vistaPrevia || !vistaPrevia.isConnected) return;
      const datos = datosHoja({
        destino: f.codigoDestino ? nombreDestino() : '—',
        tramite: f.tramite.trim() || '—',
        indicaciones: f.indicaciones.trim() || 'Las indicaciones aparecerán aquí a medida que las escriba.'
      });
      const hoja = hojaProveido(datos, { compacto: true });
      vaciar(vistaPrevia).append(hoja);
    }, 60);
  }

  function contador(id, campoTexto, maximo, alCambiar) {
    const nodo = el('span', { clase: 'text-xs text-tinta-2', attrs: { id } });
    const pintar = () => {
      const n = campoTexto.value.length;
      nodo.textContent = `${n} / ${maximo}`;
      nodo.classList.toggle('text-aviso', n >= maximo * 0.9);
      nodo.classList.toggle('font-semibold', n >= maximo * 0.9);
    };
    campoTexto.addEventListener('input', () => {
      alCambiar(campoTexto.value);
      limpiarErrorCampo(campoTexto);
      pintar();
    });
    pintar();
    return nodo;
  }

  function validar() {
    const errores = [];
    if (!f.codigoDestino) errores.push({ campo: 'codigoDestino', mensaje: 'Seleccione el destinatario.' });
    if (!f.tramite.trim()) errores.push({ campo: 'tramite', mensaje: 'Indique el trámite del proveído.' });
    else if (f.tramite.length > MAX_TRAMITE) errores.push({ campo: 'tramite', mensaje: `Use como máximo ${MAX_TRAMITE} caracteres.` });
    if (!f.indicaciones.trim()) errores.push({ campo: 'indicaciones', mensaje: 'Escriba las indicaciones para el destinatario.' });
    else if (f.indicaciones.length > MAX_INDICACIONES) errores.push({ campo: 'indicaciones', mensaje: `Use como máximo ${MAX_INDICACIONES} caracteres.` });
    const maximo = plazoMaximo(f.prioridad);
    if (f.plazoDias < 0 || f.plazoDias > maximo) errores.push({ campo: 'plazoDias', mensaje: `El plazo máximo es ${textoDias(maximo).toLowerCase()}.` });
    if (!f.conformidad) errores.push({ campo: 'conformidadSimulada', mensaje: 'Dé conformidad al proveído para continuar.' });
    return errores;
  }

  const CAMPOS = {
    tipoDestino: 'der-tipo-usuario',
    codigoDestino: 'der-destino',
    tramite: 'der-tramite',
    prioridad: 'der-prioridad-normal',
    indicaciones: 'der-indicaciones',
    plazoDias: 'der-plazo',
    conformidadSimulada: 'der-conformidad'
  };

  function mostrarErroresServidor(errores) {
    let primero = null;
    errores.forEach((e) => {
      const nodo = document.getElementById(CAMPOS[e.campo] || '');
      if (!nodo) return;
      marcarErrorCampo(nodo, e.mensaje);
      if (!primero) primero = nodo;
    });
    const sinCampo = errores.filter((e) => !CAMPOS[e.campo]);
    if (sinCampo.length) {
      cuerpo.querySelector('[aria-live]')?.append(aviso('error', 'Datos inválidos', sinCampo.map((e) => e.mensaje).join(' ')));
    }
    if (primero) primero.focus();
  }

  function revisar() {
    cuerpo.querySelectorAll('[aria-invalid="true"]').forEach((n) => limpiarErrorCampo(n));
    const errores = validar();
    if (errores.length) {
      const zona = vaciar(cuerpo.querySelector('[aria-live]'));
      zona.append(aviso('error', errores.length === 1 ? 'Revise el campo marcado' : `Revise los ${errores.length} campos marcados`, null));
      mostrarErroresServidor(errores);
      return;
    }
    pintarRevision();
  }

  /* --------------------------------------------- paso 2: revisión y envío */

  function datosHoja(extra = {}) {
    const sesion = sesionActual();
    return {
      numero: null,
      fecha: null,
      expediente: { id: exp.id, asunto: exp.asunto },
      origen: sesion ? sesion.nombreCompleto : '—',
      destino: nombreDestino(),
      tramite: f.tramite.trim(),
      prioridad: f.prioridad,
      plazoDias: f.plazoDias,
      vence: null,
      indicaciones: f.indicaciones.trim(),
      ...extra
    };
  }

  function pintarRevision(mensaje = null) {
    paso = 'revision';
    vistaPrevia = null;
    titulo.textContent = 'Revisar proveído';
    marcarPaso(2);
    const zonaMensaje = el('div', { clase: 'mb-5 empty:hidden', attrs: { 'aria-live': 'polite' } });
    if (mensaje) zonaMensaje.append(mensaje);
    vaciar(cuerpo).append(
      el('div', { clase: 'mx-auto max-w-3xl' },
        zonaMensaje,
        el('p', { clase: 'mb-5 text-sm text-tinta-2', texto: 'Así se emitirá el proveído. Revise los datos antes de emitirlo.' }),
        hojaProveido(datosHoja()))
    );
    cuerpo.scrollTop = 0;
    const emitir = el('button', { clase: 'btn btn-primario', attrs: { type: 'button' }, on: { click: () => enviar(emitir) } },
      icono('enviar', 'h-4 w-4'), 'Emitir proveído');
    vaciar(pie).append(
      el('p', { clase: 'der-pie-nota', texto: 'Al emitir, el expediente cambia de responsable y se notifica al destinatario.' }),
      botonSecundario('Volver a editar', () => pintarDatos()), emitir);
    emitir.focus();
  }

  async function enviar(boton) {
    if (enviando) return;
    enviando = true;
    ocupado(boton, true, 'Emitiendo…');
    pie.querySelectorAll('button').forEach((b) => { b.disabled = true; });
    botonCerrar.disabled = true;
    const cuerpoPeticion = {
      tipoDestino: f.tipoDestino,
      codigoDestino: f.codigoDestino,
      tramite: f.tramite.trim(),
      prioridad: f.prioridad,
      indicaciones: f.indicaciones.trim(),
      plazoDias: f.plazoDias,
      conformidadSimulada: f.conformidad
    };
    try {
      const { datos } = await api.derivar(exp.id, exp.version, cuerpoPeticion);
      if (!panel.open) return;
      enviando = false;
      botonCerrar.disabled = false;
      emitido = true;
      pintarEmitido(datos);
    } catch (error) {
      if (!panel.open) return;
      enviando = false;
      botonCerrar.disabled = false;
      manejarError(error);
    }
  }

  function manejarError(error) {
    if (error instanceof ErrorApi && error.estado === 401) return; // auth.js devuelve al login
    if (error instanceof ErrorApi && error.estado === 400 && error.errores.length) {
      pintarDatos({ mensaje: aviso('error', 'El servidor rechazó algunos datos', 'Corrija los campos marcados.'), errores: error.errores });
      return;
    }
    if (error instanceof ErrorApi && error.estado === 400) {
      pintarDatos({ mensaje: aviso('error', 'No se puede emitir el proveído', error.message) });
      return;
    }
    if (error instanceof ErrorApi && error.estado === 409) {
      pintarRevision(aviso('error',
        error.codigo === 'ESTADO_INVALIDO' ? 'El expediente ya no admite derivación' : 'El expediente cambió mientras lo revisaba',
        error.message,
        botonRecargar()));
      return;
    }
    if (error instanceof ErrorApi && error.estado === 403) {
      pintarRevision(aviso('error', 'Acción no permitida', error.message));
      pie.querySelector('.btn-primario')?.setAttribute('disabled', '');
      return;
    }
    if (error instanceof ErrorRed) {
      pintarRevision(aviso('error', 'No se confirmó la emisión del proveído',
        'Se perdió la conexión con el servidor. Recargue el expediente para comprobar si el proveído se emitió antes de volver a intentarlo.',
        botonRecargar()));
      return;
    }
    pintarRevision(aviso('error', 'No se pudo emitir el proveído', mensajeDeError(error)));
  }

  function botonRecargar() {
    const boton = el('button', { clase: 'btn btn-secundario btn-sm mt-3', attrs: { type: 'button' } }, icono('recargar', 'h-4 w-4'), 'Recargar expediente');
    boton.addEventListener('click', async () => {
      ocupado(boton, true, 'Recargando…');
      const nuevo = await recargar().catch(() => null);
      if (!panel.isConnected) return;
      if (!nuevo) {
        ocupado(boton, false);
        toast({ tipo: 'error', titulo: 'No se pudo recargar el expediente', mensaje: 'Inténtelo nuevamente en unos segundos.' });
        return;
      }
      exp = nuevo;
      pintarSubtitulo();
      if (!exp.derivable) {
        pintarBloqueado();
        return;
      }
      pintarDatos({ mensaje: aviso('info', 'Se cargó la versión actual del expediente', 'Revise los datos del proveído y vuelva a emitirlo.') });
    });
    return boton;
  }

  function pintarBloqueado() {
    paso = 'bloqueado';
    vistaPrevia = null;
    titulo.textContent = 'Derivación no disponible';
    marcarPaso(null);
    vaciar(cuerpo).append(aviso('aviso', 'Este expediente ya no se puede derivar', exp.motivoNoDerivable || ''));
    const cerrar = el('button', { clase: 'btn btn-primario', texto: 'Cerrar', attrs: { type: 'button' }, on: { click: () => panel.close() } });
    vaciar(pie).append(cerrar);
    cerrar.focus();
  }

  /* ------------------------------------------------- emitido y notificación */

  function pintarEmitido(r) {
    paso = 'emitido';
    vistaPrevia = null;
    titulo.textContent = 'Proveído emitido';
    marcarPaso(3);
    const destino = nombreDestino();
    const zonaSello = el('div', { attrs: { role: 'status', 'aria-live': 'polite' } });
    const datos = datosHoja({
      numero: r.numeroProveido,
      destino,
      prioridad: r.prioridad || f.prioridad,
      plazoDias: r.plazoAsignadoDias ?? f.plazoDias,
      vence: r.fechaVencimiento
    });
    const hoja = el('article', { clase: 'resultado-panel' },
      el('dl', { clase: 'resultado-codigos' },
        campo('Proveído', datos.numero), campo('Expediente', exp.id)),
      el('h3', { clase: 'resultado-asunto', texto: exp.asunto }),
      el('dl', { clase: 'resultado-datos' },
        campo('De', datos.origen), campo('Para', datos.destino),
        campo('Trámite', datos.tramite), campo('Prioridad', etiquetaPrioridad(datos.prioridad)),
        campo('Plazo', textoDias(datos.plazoDias)),
        campo('Vence', datos.vence ? formatoFecha(datos.vence) : 'Sin plazo asignado')),
      el('p', { clase: 'resultado-indicaciones' },
        el('strong', { texto: 'Indicaciones: ' }), datos.indicaciones),
      el('div', { clase: 'resultado-estado' }, zonaSello));

    vaciar(cuerpo).append(el('div', { clase: 'mx-auto max-w-3xl' },
      el('div', { clase: 'resultado-exito', attrs: { role: 'status' } },
        checkAnimado(),
        el('div', { clase: 'min-w-0' },
          el('p', { clase: 'text-base font-bold text-exito', texto: `Expediente derivado: ahora está ${String(r.estadoActual || '').toLowerCase()}` }),
          el('p', { clase: 'mt-0.5 text-sm text-exito', texto: `Responsable actual: ${responsableVisible(r.responsableActual) || destino}.` }))),
      el('div', { clase: 'mt-5' }, hoja)
    ));
    cuerpo.scrollTop = 0;

    const cerrar = el('button', { clase: 'btn btn-primario', texto: 'Volver al expediente', attrs: { type: 'button' }, on: { click: () => panel.close() } });
    vaciar(pie).append(cerrar);
    cerrar.focus();

    // Mientras el panel está abierto, el sello del proveído informa el estado de la notificación
    // (región aria-live). El aviso flotante aparece al cerrar el panel, con el estado de ese momento,
    // y se sigue actualizando hasta que el seguimiento termine; así nunca tapa el sello.
    let aviso201 = null;
    let ultimoEstado = r.notificacion || { estadoEntrega: 'EN_PROCESO', intentos: 0 };
    const opcionesAviso = (n) => ({
      tipo: n.estadoEntrega === 'FALLIDA_EN_COLA' ? 'aviso' : 'exito',
      extra: lineaNotificacion(n.estadoEntrega),
      duracion: n.estadoEntrega !== 'EN_PROCESO' ? 10000 : 0
    });
    panel.addEventListener('close', () => {
      // Al cerrar sesión el panel también se cierra: no se deja un aviso sobre la pantalla de acceso.
      if (panel.returnValue === 'fin' || document.getElementById('app').hidden) return;
      aviso201 = toast({
        titulo: `Proveído ${r.numeroProveido} emitido`,
        mensaje: `${r.idExpediente || exp.id} derivado a ${destino}.`,
        ...opcionesAviso(ultimoEstado)
      });
    }, { once: true });

    document.dispatchEvent(new CustomEvent('sgd:derivacion', { detail: r }));
    if (alEmitir) alEmitir(r);

    seguirNotificacion(r.numeroProveido, r.notificacion, (n) => {
      ultimoEstado = n;
      vaciar(zonaSello).append(selloNotificacion(n.estadoEntrega, n.intentos));
      if (aviso201) aviso201.actualizar(opcionesAviso(n));
      document.dispatchEvent(new CustomEvent('sgd:notificacion', { detail: { numeroProveido: r.numeroProveido, ...n } }));
    }).catch(() => {
      /* el seguimiento es informativo: un error aquí no afecta la derivación ya registrada */
    });
  }
}
