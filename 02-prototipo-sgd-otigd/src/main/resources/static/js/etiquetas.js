/**
 * Vocabulario de negocio del expediente: insignias de estado, plazo y prioridad.
 * Cada insignia combina icono y texto; el color nunca es la única señal.
 */
import { api } from './api.js';
import { el, icono, formatoFecha, formatoFechaHora } from './ui.js';

// Nombres de clase completos (Tailwind conserva solo las clases escritas literalmente).
const ESTADOS = {
  REGISTRADO: { clase: 'insignia insignia-neutra', icono: 'registrado' },
  EN_TRAMITE: { clase: 'insignia insignia-info', icono: 'en-tramite' },
  OBSERVADO: { clase: 'insignia insignia-aviso', icono: 'observado' },
  RESUELTO: { clase: 'insignia insignia-exito', icono: 'resuelto' }
};

export const NOMBRE_ESTADO = {
  REGISTRADO: 'Registrado',
  EN_TRAMITE: 'En trámite',
  OBSERVADO: 'Observado',
  RESUELTO: 'Resuelto'
};

const PLAZOS = {
  EN_PLAZO: { clase: 'insignia insignia-exito', icono: 'calendario', texto: 'En plazo' },
  VENCE_HOY: { clase: 'insignia insignia-aviso', icono: 'reloj', texto: 'Vence hoy' },
  VENCIDO: { clase: 'insignia insignia-error', icono: 'alerta', texto: 'Vencido' }
};

export const NOMBRE_PLAZO = {
  EN_PLAZO: 'En plazo',
  VENCE_HOY: 'Vence hoy',
  VENCIDO: 'Vencido',
  SIN_PLAZO: 'Sin plazo'
};

// Respaldo mientras el catálogo no ha cargado; coincide con las etiquetas de GET /api/catalogos.
export const NOMBRE_PRIORIDAD = {
  MUY_URGENTE: 'Muy urgente',
  URGENTE: 'Urgente',
  NORMAL: 'Normal'
};

/* ------------------------------------------------------------- catálogo */

let catalogoPromesa = null;
let catalogoCargado = null;

/** Catálogo de destinatarios, equipos y prioridades (una consulta por sesión). */
export function cargarCatalogo() {
  if (!catalogoPromesa) {
    catalogoPromesa = api.catalogos().then((r) => {
      catalogoCargado = r.datos;
      return r.datos;
    }).catch((error) => {
      catalogoPromesa = null;
      throw error;
    });
  }
  return catalogoPromesa;
}

/** Olvida el catálogo en memoria (al cerrar sesión). */
export function olvidarCatalogo() {
  catalogoPromesa = null;
  catalogoCargado = null;
}

/**
 * Etiqueta de prioridad del catálogo: "Muy urgente (en el día)".
 * corta: solo el nombre, sin la aclaración del plazo ("Muy urgente").
 */
export function etiquetaPrioridad(codigo, { corta = false } = {}) {
  const p = catalogoCargado?.prioridades?.find((x) => x.codigo === codigo);
  const etiqueta = p ? p.etiqueta : NOMBRE_PRIORIDAD[codigo];
  if (!etiqueta) return codigo || '—';
  return corta ? etiqueta.replace(/\s*\(.*\)\s*$/, '') : etiqueta;
}

/**
 * Vuelve legible un texto redactado por el servidor (historial, bitácora, notificaciones):
 * códigos de prioridad → etiqueta del catálogo; fechas ISO → formato es-PE en hora de Lima.
 * Devuelve texto plano: se sigue insertando con textContent.
 */
export function textoLegible(texto) {
  if (!texto) return texto;
  return String(texto)
    .replace(/\b\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?/g, (m) => formatoFechaHora(m))
    .replace(/\b\d{4}-\d{2}-\d{2}\b/g, (m) => formatoFecha(m))
    .replace(/\b(MUY_URGENTE|URGENTE|NORMAL)\b/g, (codigo) => {
      const etiqueta = etiquetaPrioridad(codigo);
      return etiqueta.charAt(0).toLowerCase() + etiqueta.slice(1);
    });
}

export function insigniaEstado(codigo, nombre) {
  const e = ESTADOS[codigo] || ESTADOS.REGISTRADO;
  return el('span', { clase: e.clase }, icono(e.icono, 'h-3.5 w-3.5'), nombre || NOMBRE_ESTADO[codigo] || codigo);
}

/** Insignia de vencimiento. SIN_PLAZO no muestra insignia (devuelve null). */
export function insigniaPlazo(indicador) {
  const p = PLAZOS[indicador];
  if (!p) return null;
  return el('span', { clase: p.clase }, icono(p.icono, 'h-3.5 w-3.5'), p.texto);
}

/** Prioridad como texto; "Muy urgente" se resalta con peso y un icono. */
export function textoPrioridad(codigo) {
  const nombre = etiquetaPrioridad(codigo, { corta: true });
  if (codigo === 'MUY_URGENTE') {
    return el('span', { clase: 'inline-flex items-center gap-1 font-semibold text-error' }, icono('alerta', 'h-3.5 w-3.5'), nombre);
  }
  if (codigo === 'URGENTE') return el('span', { clase: 'font-semibold text-tinta', texto: nombre });
  return el('span', { texto: nombre });
}

/**
 * "Valeria Torres Vega (Esp. Sistemas) (esp.sistemas)" → "Valeria Torres Vega (Esp. Sistemas)".
 * Solo se retira el último paréntesis si es un nombre de usuario.
 */
export function responsableVisible(texto) {
  return String(texto || '').replace(/\s*\([a-z0-9]+(?:\.[a-z0-9]+)+\)\s*$/, '') || '—';
}

/**
 * Identifica al responsable actual a partir del texto del contrato:
 * "Nombre (usuario)" → { tipo: 'USUARIO', codigo } · "Equipo X" → { tipo: 'EQUIPO', nombre } · otro → null.
 */
export function responsableActual(texto) {
  const t = String(texto || '');
  const usuario = t.match(/\(([a-z0-9]+(?:\.[a-z0-9]+)+)\)\s*$/);
  if (usuario) return { tipo: 'USUARIO', codigo: usuario[1] };
  if (t.startsWith('Equipo ')) return { tipo: 'EQUIPO', nombre: t.slice('Equipo '.length) };
  return null;
}

export function textoVencimiento(fecha, indicador) {
  if (!fecha) return 'Sin plazo asignado';
  if (indicador === 'SIN_PLAZO') return `Plazo cerrado (vencía el ${formatoFecha(fecha)})`;
  return `Vence el ${formatoFecha(fecha)}`;
}

/**
 * Plazo en lenguaje natural para la bandeja: "Vence hoy", "Vence mañana", "Vence en 3 días",
 * "Venció hace 2 días". Cuenta días calendario en hora de Lima; null si no hay plazo vigente.
 * Devuelve { texto, clase } con nombres de clase literales.
 */
export function plazoRelativo(fecha, indicador) {
  if (!fecha || !indicador || indicador === 'SIN_PLAZO') return null;
  const hoy = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Lima' }).format(new Date());
  const dias = Math.round((Date.parse(`${fecha}T00:00:00Z`) - Date.parse(`${hoy}T00:00:00Z`)) / 86400000);
  if (Number.isNaN(dias)) return null;
  if (indicador === 'VENCIDO' || dias < 0) {
    const n = Math.abs(dias);
    return { texto: n <= 0 ? 'Vencido' : `Venció hace ${n} ${n === 1 ? 'día' : 'días'}`, clase: 'plazo-texto-vencido', icono: 'alerta' };
  }
  if (indicador === 'VENCE_HOY' || dias === 0) return { texto: 'Vence hoy', clase: 'plazo-texto-hoy', icono: 'reloj' };
  if (dias === 1) return { texto: 'Vence mañana', clase: 'plazo-texto-en', icono: 'calendario' };
  return { texto: `Vence en ${dias} días`, clase: 'plazo-texto-en', icono: 'calendario' };
}

export function textoDias(n) {
  const d = Number(n);
  if (d === 0) return 'En el día';
  return `${d} ${d === 1 ? 'día hábil' : 'días hábiles'}`;
}
