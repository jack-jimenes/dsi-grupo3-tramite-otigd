/**
 * Pantalla de carga entre el inicio de sesión y la aplicación: el emblema se traza, el anillo
 * se completa y el nombre del usuario aparece mientras la bandeja se carga detrás.
 * Dura al menos `minimo` ms (para que la transición se lea) y se retira con un desvanecido.
 * Es una región role="status": los lectores de pantalla anuncian "Preparando su espacio de trabajo".
 */
import { $, el, vaciar } from './ui.js';

const reducido = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
const esperar = (ms) => new Promise((r) => { setTimeout(r, ms); });

/**
 * Muestra el cargador. nombre: nombre de pila para el saludo (opcional).
 * Devuelve { cerrar() }, que espera el mínimo restante y retira la pantalla.
 */
export function mostrarCargador({ nombre = '', minimo = 2000, texto = 'Preparando su espacio de trabajo' } = {}) {
  const cargador = $('#cargador');
  if (!cargador) return { cerrar: async () => {} };
  const duracion = reducido() ? 300 : minimo;
  cargador.style.setProperty('--duracion-carga', `${duracion}ms`);
  cargador.classList.remove('cargador-saliendo');
  const saludo = vaciar($('#cargador-saludo'));
  if (nombre) saludo.append('Hola, ', el('em', { texto: nombre }));
  $('#cargador-texto').textContent = texto;
  cargador.hidden = false;
  document.body.setAttribute('aria-busy', 'true');
  const inicio = performance.now();
  let cerrado = false;

  return {
    async cerrar() {
      if (cerrado) return;
      cerrado = true;
      await esperar(Math.max(0, duracion - (performance.now() - inicio)));
      if (!reducido()) {
        cargador.classList.add('cargador-saliendo');
        await esperar(720);
      }
      cargador.hidden = true;
      cargador.classList.remove('cargador-saliendo');
      document.body.removeAttribute('aria-busy');
    }
  };
}
