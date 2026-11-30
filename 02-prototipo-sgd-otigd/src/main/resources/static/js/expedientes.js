/**
 * Bandeja y detalle de expedientes (consulta). La bandeja completa llega en la fase 2.
 */
import { el, estadoVacio } from './ui.js';

export async function vistaBandeja(contenedor) {
  document.title = 'Bandeja · Trámite Documentario OTIGD';
  contenedor.append(
    el('h1', { clase: 'text-2xl font-semibold', texto: 'Bandeja de expedientes' }),
    el('div', { clase: 'tarjeta mt-6' },
      estadoVacio({
        icono: 'carpeta',
        titulo: 'Bandeja en construcción',
        mensaje: 'La lista de expedientes, los filtros y la derivación se incorporan en la siguiente fase.'
      }))
  );
}
