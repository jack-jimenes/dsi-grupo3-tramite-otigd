/**
 * Punto de entrada del cliente: arranque, enrutador por hash y enlace entre módulos.
 * Rutas: #/inicio · #/bandeja · #/expedientes/{id} · #/derivacion · #/seguimiento ·
 *        #/notificaciones · #/bitacora. La bandeja acepta filtros: #/bandeja?estado=EN_TRAMITE.
 */
import { api, configurarApi, sesionLocal, ErrorRed, mensajeDeError } from './api.js';
import {
  montarLogin, mostrarLogin, iniciarSesionUI, registrarActividad, expirarSesion
} from './auth.js';
import {
  $, hidratarIconos, mostrarBannerRed, ocultarBannerRed, vaciar, estadoVacio, aviso, el, icono, animarEntrada
} from './ui.js';
import { vistaBandeja, vistaExpediente } from './expedientes.js';
import { vistaInicio } from './inicio.js';
import { vistaDerivacion, vistaSeguimiento } from './tramites.js';
import { cargarCatalogo, olvidarCatalogo } from './etiquetas.js';
import { vistaNotificaciones, actualizarCampana, limpiarCampana } from './notificaciones.js';
import { vistaBitacora } from './bitacora.js';
import { iniciarDemo, detenerDemo } from './demo.js';
import { montarRecorrido, reanudarRecorrido, detenerRecorrido } from './recorrido.js';
import { emblemaDePuntos } from './efectos.js';
import { mostrarCargador } from './cargador.js';
import { nombreVisible, sesionActual, ROLES } from './auth.js';

/**
 * Cada vista expone montar(contenedor, contexto) y, opcionalmente, actualizar() (misma vista con
 * otros parámetros, sin reconstruir la pantalla) y desmontar().
 */
const RUTAS = [
  { patron: /^#\/inicio$/, vista: vistaInicio, nav: 'inicio', titulo: 'Inicio' },
  { patron: /^#\/bandeja$/, vista: vistaBandeja, nav: 'bandeja', titulo: 'Bandeja de expedientes' },
  { patron: /^#\/expedientes\/([^/]+)$/, vista: vistaExpediente, nav: 'bandeja', titulo: 'Expediente' },
  { patron: /^#\/derivacion$/, vista: vistaDerivacion, nav: 'derivacion', titulo: 'Derivar expediente' },
  { patron: /^#\/seguimiento$/, vista: vistaSeguimiento, nav: 'seguimiento', titulo: 'Seguimiento de plazos' },
  { patron: /^#\/notificaciones$/, vista: vistaNotificaciones, nav: 'notificaciones', titulo: 'Mis notificaciones' },
  { patron: /^#\/bitacora$/, vista: vistaBitacora, nav: 'bitacora', titulo: 'Bitácora de auditoría' }
];

const enrutador = {
  controlador: null,
  montada: null,
  pantalla: null,

  iniciar() {
    if (!location.hash || location.hash === '#') {
      history.replaceState(null, '', '#/inicio');
    }
    this.desmontar();
    return this.resolver({ enfocar: false });
  },

  desmontar() {
    if (this.montada && this.montada.desmontar) this.montada.desmontar();
    this.montada = null;
  },

  async resolver({ enfocar = true, forzar = false } = {}) {
    if ($('#app').hidden) return;

    const [hash, textoConsulta = ''] = location.hash.split('?');
    const consulta = new URLSearchParams(textoConsulta);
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
    const pantalla = hash;
    if (pantalla !== this.pantalla) {
      this.pantalla = pantalla;
      window.scrollTo(0, 0);
      $('#contenido').scrollTo(0, 0);
      $('#app').scrollTo(0, 0);
    }
    marcarNavegacion(ruta ? ruta.nav : null);
    $('#app').dataset.pagina = ruta ? ruta.nav : 'otra';
    pintarMigas(ruta, parametros);
    cerrarMenu();
    actualizarCampana();
    const contenedor = $('#contenido');

    // Misma vista con otros parámetros: se actualiza sin reconstruir (conserva filtros y scroll).
    if (!forzar && ruta && this.montada === ruta.vista && ruta.vista.actualizar) {
      try {
        await ruta.vista.actualizar(contenedor, { parametros, consulta });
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
        mensaje: 'Revise el enlace o vuelva al inicio.',
        accion: { texto: 'Ir al inicio', fn: () => { location.hash = '#/inicio'; } }
      })));
      return;
    }

    this.montada = ruta.vista;
    animarEntrada(contenedor);
    try {
      await ruta.vista.montar(contenedor, { parametros, consulta, signal });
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

/** Saludo según la hora de Lima. */
function saludo() {
  const hora = Number(new Intl.DateTimeFormat('es-PE', { hour: 'numeric', hour12: false, timeZone: 'America/Lima' }).format(new Date()));
  if (hora < 12) return 'Buenos días,';
  if (hora < 19) return 'Buenas tardes,';
  return 'Buenas noches,';
}

/**
 * Cabecera izquierda: en el inicio, el saludo con el nombre y el cargo; en las demás pantallas,
 * las migas de pan (Inicio / Bandeja de expedientes / EXP-2026-0001).
 */
function pintarMigas(ruta, parametros) {
  const destino = vaciar($('#ruta-actual'));
  const sesion = sesionActual();
  if (ruta?.nav === 'inicio' && sesion) {
    destino.append(el('p', { clase: 'saludo' },
      el('span', { clase: 'saludo-hola', texto: saludo() }),
      el('strong', { clase: 'saludo-nombre', texto: nombreVisible(sesion.nombreCompleto) }),
      el('span', { clase: 'saludo-rol', texto: ROLES[sesion.rol] || sesion.rol })));
    return;
  }
  const migas = el('ol', { clase: 'migas' });
  const paso = (texto, href) => migas.append(el('li', {}, href
    ? el('a', { texto, attrs: { href } })
    : el('strong', { texto, attrs: { 'aria-current': 'page' } })));
  paso('Inicio', '#/inicio');
  if (ruta?.nav === 'bandeja' && parametros[0]) {
    paso('Bandeja de expedientes', '#/bandeja');
    paso(parametros[0]);
    migas.lastChild.firstChild.classList.add('codigo');
  } else {
    paso(ruta ? ruta.titulo : 'Página no encontrada');
  }
  destino.append(el('nav', { attrs: { 'aria-label': 'Ubicación' } }, migas));
}

function marcarNavegacion(actual) {
  document.querySelectorAll('[data-nav]').forEach((a) => {
    if (a.dataset.nav === actual) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

/**
 * Entra a la aplicación detrás de la pantalla de carga: la bandeja se monta y consulta sus datos
 * mientras el emblema se traza; el cargador se retira cuando ambas cosas terminaron
 * (o a los 5 s como máximo, si el servidor tarda).
 */
async function entrarApp(sesion, { minimo = 2000 } = {}) {
  const nombre = nombreVisible(sesion.nombreCompleto).split(' ')[0];
  const cargador = mostrarCargador({ nombre, minimo });
  $('#vista-login').hidden = true;
  $('#app').hidden = false;
  iniciarSesionUI(sesion, { alSalir: salirApp });
  iniciarDemo();
  // Las etiquetas de prioridad salen del catálogo; si falla, se usan los nombres de respaldo.
  cargarCatalogo().catch(() => {});
  pintarPerfil(sesion);
  const primeraPantalla = enrutador.iniciar().catch(() => {});
  await Promise.race([primeraPantalla, new Promise((r) => { setTimeout(r, 5000); })]);
  await cargador.cerrar();
  // Si el recorrido completo empezó en el inicio de sesión, continúa dentro del sistema.
  reanudarRecorrido();
}

function salirApp() {
  detenerRecorrido();
  cerrarPerfil();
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
// En celulares y tablets, tocar fuera del menú lateral lo cierra.
document.addEventListener('click', (ev) => {
  if ($('#app').classList.contains('menu-abierto') && !ev.target.closest('#navegacion-lateral, #btn-menu')) cerrarMenu();
});
document.addEventListener('keydown', (ev) => {
  if (ev.key === 'Escape' && $('#app').classList.contains('menu-abierto')) {
    cerrarMenu();
    $('#btn-menu').focus();
  }
  // ⌘K / Ctrl+K enfoca el buscador global desde cualquier pantalla.
  if (ev.key?.toLowerCase() === 'k' && (ev.metaKey || ev.ctrlKey) && !$('#app').hidden && !document.querySelector('dialog[open]')) {
    ev.preventDefault();
    $('#buscar-global').focus();
    return;
  }
  // "/" enfoca la búsqueda de la bandeja, salvo que se esté escribiendo en un campo.
  const escribiendo = ev.target.closest?.('input, textarea, select, [contenteditable="true"]');
  if (ev.key === '/' && !escribiendo && !ev.ctrlKey && !ev.metaKey && !ev.altKey && !document.querySelector('dialog[open]')) {
    const buscar = $('#filtro-q') || $('#buscar-global');
    if (buscar && buscar.getClientRects().length > 0) {
      ev.preventDefault();
      buscar.focus();
      buscar.select();
    }
  }
});

/* ---------------------------------------------------- buscador global */

const ES_MAC = /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent);

function montarBuscador() {
  const form = $('#busqueda-global');
  const campo = $('#buscar-global');
  $('#buscar-global-tecla').textContent = ES_MAC ? '⌘ K' : 'Ctrl K';
  form.addEventListener('submit', (ev) => {
    ev.preventDefault();
    const q = campo.value.trim();
    if (!q) {
      location.hash = '#/bandeja';
      return;
    }
    // Un número de expediente completo abre su ficha; cualquier otro texto busca en la bandeja.
    const numero = q.toUpperCase().match(/^EXP-\d{4}-\d{4}$/);
    location.hash = numero ? `#/expedientes/${numero[0]}` : `#/bandeja?q=${encodeURIComponent(q)}`;
    campo.value = '';
    campo.blur();
  });
}

/* ------------------------------------------------------ menú de perfil */

function pintarPerfil(sesion) {
  const nombre = nombreVisible(sesion.nombreCompleto);
  $('#btn-perfil').setAttribute('aria-label', `Perfil de ${nombre}`);
  $('#perfil-nombre').textContent = nombre;
  $('#perfil-rol').textContent = ROLES[sesion.rol] || sesion.rol;
}

function cerrarPerfil() {
  const menu = $('#menu-perfil');
  menu.hidden = true;
  $('#btn-perfil').setAttribute('aria-expanded', 'false');
}

function montarPerfil() {
  const boton = $('#btn-perfil');
  const menu = $('#menu-perfil');
  boton.addEventListener('click', () => {
    const abrir = menu.hidden;
    menu.hidden = !abrir;
    boton.setAttribute('aria-expanded', String(abrir));
    if (abrir) menu.querySelector('button, a')?.focus();
  });
  document.addEventListener('click', (ev) => {
    if (!menu.hidden && !ev.target.closest('#menu-perfil, #btn-perfil')) cerrarPerfil();
  });
  menu.addEventListener('keydown', (ev) => {
    if (ev.key === 'Escape') {
      cerrarPerfil();
      boton.focus();
    }
  });
  $('#perfil-salir').addEventListener('click', () => {
    cerrarPerfil();
    $('#btn-salir').click();
  });
  $('#perfil-recorrido').addEventListener('click', () => {
    cerrarPerfil();
    $('#btn-recorrido').click();
  });
}

async function arrancar() {
  hidratarIconos();
  montarBuscador();
  montarPerfil();
  emblemaDePuntos($('#login-emblema'), { paso: 3 });
  montarLogin({ alIngresar: (sesion) => entrarApp(sesion) });
  montarRecorrido();
  if (!sesionLocal.token()) {
    mostrarLogin();
    return;
  }
  try {
    const { datos } = await api.sesion();
    // Al recargar con sesión vigente la transición es más breve.
    entrarApp(datos, { minimo: 1100 });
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
