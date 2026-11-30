/**
 * Vocabulario de negocio del expediente: insignias de estado, plazo y prioridad.
 * Cada insignia combina icono y texto; el color nunca es la única señal.
 */
import { el, icono, formatoFecha } from './ui.js';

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

export const NOMBRE_PRIORIDAD = {
  MUY_URGENTE: 'Muy urgente',
  URGENTE: 'Urgente',
  NORMAL: 'Normal'
};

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
  const nombre = NOMBRE_PRIORIDAD[codigo] || codigo || '—';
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

export function textoDias(n) {
  const d = Number(n);
  if (d === 0) return 'En el día';
  return `${d} ${d === 1 ? 'día hábil' : 'días hábiles'}`;
}
