/**
 * Punto de entrada del cliente: arranque, enrutador por hash y enlace entre módulos.
 * Rutas: #/bandeja · #/expedientes/{id} · #/notificaciones · #/bitacora
 */
import { api, configurarApi, sesionLocal, ErrorRed, mensajeDeError } from './api.js';
import {
  montarLogin, mostrarLogin, iniciarSesionUI, registrarActividad, expirarSesion
} from './auth.js';
import { $, hidratarIconos, mostrarBannerRed, ocultarBannerRed, vaciar, estadoVacio, aviso, el } from './ui.js';
import { vistaBandeja } from './expedientes.js';

const RUTAS = [
  { patron: /^#\/bandeja$/, vista: vistaBandeja, nav: 'bandeja' }
];

const enrutador = {
  controlador: null,
  primera: true,

  iniciar() {
    if (!location.hash || location.hash === '#') {
      history.replaceState(null, '', '#/bandeja');
    }
    this.primera = true;
    this.resolver();
  },

  async resolver() {
    if ($('#app').hidden) return;
    if (this.controlador) this.controlador.abort();
    this.controlador = new AbortController();
    const { signal } = this.controlador;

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

    const contenedor = vaciar($('#contenido'));
    marcarNavegacion(ruta ? ruta.nav : null);
    if (!ruta) {
      document.title = 'Página no encontrada · Trámite Documentario OTIGD';
      contenedor.append(estadoVacio({
        icono: 'documento',
        titulo: 'Esta dirección no corresponde a ninguna pantalla',
        mensaje: 'Revise el enlace o vuelva a la bandeja de expedientes.',
        accion: { texto: 'Ir a la bandeja', fn: () => { location.hash = '#/bandeja'; } }
      }));
      return;
    }

    try {
      await ruta.vista(contenedor, { parametros, signal });
    } catch (error) {
      if (signal.aborted || (error && error.name === 'AbortError')) return;
      // 401 ya devolvió al login; los errores de red muestran el banner con reintento.
      if (error instanceof ErrorRed || (error && error.estado === 401)) {
        if (error instanceof ErrorRed) {
          vaciar(contenedor).append(aviso('error', 'No se pudo cargar la información', mensajeDeError(error)));
        }
        return;
      }
      vaciar(contenedor).append(aviso('error', 'No se pudo cargar la pantalla', mensajeDeError(error)));
    }

    if (!this.primera) {
      const titulo = contenedor.querySelector('h1');
      if (titulo) {
        titulo.setAttribute('tabindex', '-1');
        titulo.focus({ preventScroll: false });
      }
    }
    this.primera = false;
  },

  recargar() {
    this.resolver();
  }
};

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
  enrutador.iniciar();
}

function salirApp() {
  if (enrutador.controlador) enrutador.controlador.abort();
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

window.addEventListener('hashchange', () => enrutador.resolver());

async function arrancar() {
  hidratarIconos();
  montarLogin({ alIngresar: entrarApp });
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
