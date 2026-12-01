/**
 * Punto de entrada del cliente: arranque, enrutador por hash y enlace entre módulos.
 * Rutas: #/bandeja · #/expedientes/{id} · #/notificaciones · #/bitacora
 */
import { api, configurarApi, sesionLocal, ErrorRed, mensajeDeError } from './api.js';
import {
  montarLogin, mostrarLogin, iniciarSesionUI, registrarActividad, expirarSesion
} from './auth.js';
import {
  $, hidratarIconos, mostrarBannerRed, ocultarBannerRed, vaciar, estadoVacio, aviso, el, icono, animarEntrada
} from './ui.js';
import { vistaExpedientes } from './expedientes.js';
import { cargarCatalogo, olvidarCatalogo } from './etiquetas.js';
import { vistaNotificaciones, actualizarCampana, limpiarCampana } from './notificaciones.js';
import { vistaBitacora } from './bitacora.js';
import { iniciarDemo, detenerDemo } from './demo.js';
import { montarRecorrido, reanudarRecorrido, detenerRecorrido } from './recorrido.js';

/**
 * Cada vista expone montar(contenedor, contexto) y, opcionalmente, actualizar() (misma vista con
 * otros parámetros, sin reconstruir la pantalla) y desmontar().
 */
const RUTAS = [
  { patron: /^#\/bandeja$/, vista: vistaExpedientes, nav: 'bandeja' },
  { patron: /^#\/expedientes\/([^/]+)$/, vista: vistaExpedientes, nav: 'bandeja' },
  { patron: /^#\/notificaciones$/, vista: vistaNotificaciones, nav: 'notificaciones' },
  { patron: /^#\/bitacora$/, vista: vistaBitacora, nav: 'bitacora' }
];

const enrutador = {
  controlador: null,
  montada: null,
  pantalla: null,

  iniciar() {
    if (!location.hash || location.hash === '#') {
      history.replaceState(null, '', '#/bandeja');
    }
    this.desmontar();
    this.resolver({ enfocar: false });
  },

  desmontar() {
    if (this.montada && this.montada.desmontar) this.montada.desmontar();
    this.montada = null;
  },

  async resolver({ enfocar = true, forzar = false } = {}) {
    if ($('#app').hidden) return;

    const hash = location.hash;
    let ruta = null;
    let parametros = [];
    for (const r of RUTAS) {
      const m = hash.match(r.patron);
      if (m) {
        ruta = r;
        parametros = m.slice(1).map(decodeURIComponent);
        break;
      }
    }
    // En pantallas angostas se desplaza la página entera: cada pantalla nueva empieza arriba.
    const pantalla = hash.split('?')[0];
    if (pantalla !== this.pantalla) {
      this.pantalla = pantalla;
      window.scrollTo(0, 0);
      $('#contenido .bandeja-layout')?.scrollTo(0, 0);
    }
    marcarNavegacion(ruta ? ruta.nav : null);
    $('#contenido').classList.toggle('vista-secundaria', ruta?.nav !== 'bandeja');
    pintarMigas(ruta, parametros);
    cerrarMenu();
    actualizarCampana();
    const contenedor = $('#contenido');

    // Misma vista con otros parámetros: se actualiza sin reconstruir (conserva filtros y scroll).
    if (!forzar && ruta && this.montada === ruta.vista && ruta.vista.actualizar) {
      try {
        await ruta.vista.actualizar(contenedor, { parametros });
      } catch (error) {
        mostrarErrorVista(contenedor, error);
      }
      return;
    }

    if (this.controlador) this.controlador.abort();
    this.controlador = new AbortController();
    const { signal } = this.controlador;
    this.desmontar();
    vaciar(contenedor);

    if (!ruta) {
      document.title = 'Página no encontrada · Trámite Documentario OTIGD';
      contenedor.append(el('h1', { clase: 'sr-only', texto: 'Página no encontrada' }), el('div', { clase: 'tarjeta' }, estadoVacio({
        icono: 'documento',
        titulo: 'Esta dirección no corresponde a ninguna pantalla',
        mensaje: 'Revise el enlace o vuelva a la bandeja de expedientes.',
        accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
      })));
      return;
    }

    this.montada = ruta.vista;
    animarEntrada(contenedor);
    try {
      await ruta.vista.montar(contenedor, { parametros, signal });
    } catch (error) {
      if (signal.aborted || (error && error.name === 'AbortError')) return;
      mostrarErrorVista(contenedor, error);
      return;
    }

    if (enfocar) {
      const titulo = [...contenedor.querySelectorAll('h1')].find((nodo) => nodo.getClientRects().length > 0);
      if (titulo) {
        titulo.setAttribute('tabindex', '-1');
        titulo.focus({ preventScroll: true });
      }
    }
  },

  recargar() {
    this.resolver({ enfocar: false, forzar: true });
  }
};

function mostrarErrorVista(contenedor, error) {
  // Un 401 ya devolvió al login.
  if (error && error.estado === 401) return;
  const titulo = error instanceof ErrorRed ? 'No se pudo cargar la información' : 'No se pudo cargar la pantalla';
  vaciar(contenedor).append(aviso('error', titulo, mensajeDeError(error)));
}

/** Migas de pan de la cabecera: "Trámite › Bandeja › EXP-2026-0001". */
function pintarMigas(ruta, parametros) {
  const destino = $('#ruta-actual');
  const nav = ruta?.nav;
  const titulo = nav === 'bitacora' ? 'Bitácora de auditoría'
    : nav === 'notificaciones' ? 'Mis notificaciones'
    : 'Bandeja de expedientes';
  const icono_ = nav === 'bitacora' ? 'bitacora' : nav === 'notificaciones' ? 'campana' : 'bandeja';
  const separador = () => el('span', { clase: 'miga-sep', texto: '/', attrs: { 'aria-hidden': 'true' } });
  vaciar(destino).append(icono(icono_, 'h-4 w-4 shrink-0 text-tinta-3'));
  if (nav === 'bandeja' && parametros[0]) {
    destino.append(
      el('a', { clase: 'hover:text-tinta', texto: 'Bandeja', attrs: { href: '#/bandeja' } }),
      separador(),
      el('strong', { clase: 'codigo', texto: parametros[0] }));
  } else {
    destino.append(el('strong', { texto: titulo }));
  }
}

function marcarNavegacion(actual) {
  document.querySelectorAll('[data-nav]').forEach((a) => {
    if (a.dataset.nav === actual) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

function entrarApp(sesion) {
  $('#vista-login').hidden = true;
  $('#app').hidden = false;
  iniciarSesionUI(sesion, { alSalir: salirApp });
  iniciarDemo();
  // Las etiquetas de prioridad salen del catálogo; si falla, se usan los nombres de respaldo.
  cargarCatalogo().catch(() => {});
  enrutador.iniciar();
  // Si el recorrido completo empezó en el inicio de sesión, continúa dentro del sistema.
  reanudarRecorrido();
}

function salirApp() {
  detenerRecorrido();
  for (const dialogo of [...document.querySelectorAll('dialog[open]')].reverse()) {
    dialogo.close('fin');
  }
  if (enrutador.controlador) enrutador.controlador.abort();
  enrutador.desmontar();
  olvidarCatalogo();
  detenerDemo();
  limpiarCampana();
  ocultarBannerRed();
  vaciar($('#contenido'));
  vaciar($('#zona-toasts'));
}

configurarApi({
  sesionExpirada: () => expirarSesion(),
  actividad: () => registrarActividad(),
  errorRed: () => {
    if (!$('#app').hidden) mostrarBannerRed(() => enrutador.recargar());
  },
  conexionRecuperada: () => ocultarBannerRed()
});

// Tras una derivación el usuario puede ser también destinatario (por ejemplo, Jefatura).
document.addEventListener('sgd:notificacion', (ev) => {
  if (ev.detail.estadoEntrega !== 'EN_PROCESO') actualizarCampana();
});

window.addEventListener('hashchange', () => {
  $('.panel-lateral[open]')?.close('navegacion');
  enrutador.resolver().catch(() => { /* cada vista muestra sus propios errores */ });
});

function cerrarMenu() {
  $('#app').classList.remove('menu-abierto');
  $('#btn-menu').setAttribute('aria-expanded', 'false');
}

$('#btn-menu').addEventListener('click', () => {
  const abierto = $('#app').classList.toggle('menu-abierto');
  $('#btn-menu').setAttribute('aria-expanded', String(abierto));
});
$('#navegacion-lateral').addEventListener('click', (ev) => {
  if (ev.target.closest('a, button')) cerrarMenu();
});
document.addEventListener('keydown', (ev) => {
  if (ev.key === 'Escape' && $('#app').classList.contains('menu-abierto')) {
    cerrarMenu();
    $('#btn-menu').focus();
  }
  // "/" enfoca la búsqueda de la bandeja, salvo que se esté escribiendo en un campo.
  const escribiendo = ev.target.closest?.('input, textarea, select, [contenteditable="true"]');
  if (ev.key === '/' && !escribiendo && !ev.ctrlKey && !ev.metaKey && !ev.altKey && !document.querySelector('dialog[open]')) {
    const buscar = $('#filtro-q');
    if (buscar && buscar.getClientRects().length > 0) {
      ev.preventDefault();
      buscar.focus();
      buscar.select();
    }
  }
});

async function arrancar() {
  hidratarIconos();
  montarLogin({ alIngresar: entrarApp });
  montarRecorrido();
  if (!sesionLocal.token()) {
    mostrarLogin();
    return;
  }
  try {
    const { datos } = await api.sesion();
    entrarApp(datos);
  } catch (error) {
    if (error instanceof ErrorRed) {
      mostrarLogin({
        tipo: 'error',
        titulo: 'No se pudo contactar al servidor',
        texto: 'Verifique que el sistema esté en ejecución y vuelva a cargar la página.'
      });
    } else {
      sesionLocal.borrar();
      mostrarLogin({ tipo: 'aviso', titulo: 'Su sesión expiró', texto: 'Ingrese nuevamente para continuar.' });
    }
  }
}

arrancar().catch((error) => {
  // Último recurso: nunca dejar la pantalla en blanco.
  const destino = $('#vista-login');
  destino.hidden = false;
  destino.prepend(el('div', { clase: 'p-4' }, aviso('error', 'No se pudo iniciar la aplicación', mensajeDeError(error))));
});
