/**
 * CU11 Autenticar usuario: pantalla de inicio de sesión, datos de la sesión en la cabecera,
 * contador de inactividad (aviso a los 2 minutos) y cierre de sesión.
 * El nombre y el rol mostrados salen siempre de GET /api/auth/session.
 */
import { api, sesionLocal, ErrorApi, ErrorRed, mensajeDeError } from './api.js';
import { $, el, icono, aviso, vaciar, abrirDialogo, formatoMinutos, toast, anunciar, avatar, iniciales } from './ui.js';

const CLAVE_DURACION = 'sgd-otigd.duracion';
const DURACION_POR_DEFECTO = 15 * 60;
const AVISO_SEGUNDOS = 120;

export const ROLES = {
  OPERADOR_MESA_PARTES: 'Mesa de Partes',
  JEFATURA_OTIGD: 'Jefatura OTIGD',
  EQUIPO_OTIGD: 'Especialista OTIGD',
  UNIDAD_SOLICITANTE: 'Unidad solicitante'
};

// Usuarios ficticios del perfil demo (README del prototipo y docs/API_V2.md).
const USUARIOS_DEMO = [
  { usuario: 'mesa.partes', clave: 'MesaPartes#2026', rol: 'Mesa de Partes' },
  { usuario: 'jefatura.otigd', clave: 'Jefatura#2026', rol: 'Jefatura OTIGD (ve la bitácora)' },
  { usuario: 'esp.sistemas', clave: 'Sistemas#2026', rol: 'Especialista de Sistemas' },
  { usuario: 'esp.seguridad', clave: 'Seguridad#2026', rol: 'Especialista de Seguridad' },
  { usuario: 'esp.soporte', clave: 'Soporte#2026', rol: 'Especialista de Soporte Técnico' },
  { usuario: 'unidad.solicitante', clave: 'Solicitante#2026', rol: 'Unidad solicitante (no deriva)' }
];

const estado = {
  sesion: null,
  duracion: DURACION_POR_DEFECTO,
  expiraEn: 0,
  intervalo: null,
  avisoAbierto: false,
  alSalir: () => {},
  bloqueo: null
};

/** "Carlos Huamán Quispe (Jefe OTIGD)" → "Carlos Huamán Quispe" */
export function nombreVisible(nombreCompleto) {
  return String(nombreCompleto || '').replace(/\s*\([^)]*\)\s*$/, '').trim() || 'Usuario';
}

export const sesionActual = () => estado.sesion;
export const esJefatura = () => estado.sesion?.rol === 'JEFATURA_OTIGD';

/* ======================================================= pantalla de login */

/**
 * Conecta el formulario estático de #vista-login. alIngresar(sesion) se llama tras un login correcto
 * con los datos de GET /api/auth/session.
 */
export function montarLogin({ alIngresar }) {
  const form = $('#form-login');
  const usuario = $('#login-usuario');
  const clave = $('#login-clave');
  const boton = $('#login-enviar');
  const verClave = $('#login-ver-clave');

  verClave.addEventListener('click', () => {
    const mostrar = clave.type === 'password';
    clave.type = mostrar ? 'text' : 'password';
    verClave.setAttribute('aria-pressed', String(mostrar));
    verClave.setAttribute('aria-label', mostrar ? 'Ocultar clave' : 'Mostrar clave');
    verClave.replaceChildren(icono(mostrar ? 'ojo-tachado' : 'ojo', 'h-5 w-5'));
  });

  usuario.addEventListener('input', () => {
    limpiarErrorCampo(usuario);
    // El bloqueo es por usuario: con otro usuario se puede volver a intentar.
    if (estado.bloqueo && usuario.value.trim() !== estado.bloqueo.usuario) {
      terminarBloqueo(false);
    }
  });
  clave.addEventListener('input', () => limpiarErrorCampo(clave));

  pintarUsuariosDemo(usuario, clave, boton);

  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const u = usuario.value.trim();
    const c = clave.value;
    let valido = true;
    if (!u) {
      marcarErrorCampo(usuario, 'Ingrese su usuario.');
      valido = false;
    }
    if (!c) {
      marcarErrorCampo(clave, 'Ingrese su clave.');
      valido = false;
    }
    if (!valido) {
      (u ? clave : usuario).focus();
      return;
    }

    ocupado(boton, true);
    mensajeLogin(null);
    try {
      const { datos } = await api.login(u, c);
      sesionLocal.guardar(datos.token);
      guardarDuracion(datos.expiraEnSegundos);
      const { datos: sesion } = await api.sesion();
      clave.value = '';
      alIngresar(sesion);
    } catch (error) {
      manejarErrorLogin(error, u, clave);
    } finally {
      ocupado(boton, false);
      if (estado.bloqueo) boton.disabled = true;
    }
  });
}

/** Muestra la pantalla de login. mensaje: { tipo, titulo, texto } opcional. */
export function mostrarLogin(mensaje) {
  detenerReloj();
  estado.sesion = null;
  $('#app').hidden = true;
  $('#vista-login').hidden = false;
  document.title = 'Iniciar sesión · Trámite Documentario OTIGD';
  mensajeLogin(mensaje || null);
  const usuario = $('#login-usuario');
  requestAnimationFrame(() => (usuario.value ? $('#login-clave') : usuario).focus());
}

function manejarErrorLogin(error, usuarioIntentado, campoClave) {
  if (error instanceof ErrorApi && error.estado === 423) {
    iniciarBloqueo(usuarioIntentado, error.segundosEspera || 600);
    return;
  }
  if (error instanceof ErrorApi && error.estado === 401) {
    campoClave.value = '';
    mensajeLogin({
      tipo: 'error',
      titulo: error.message || 'Usuario o clave incorrectos.',
      texto: 'Verifique sus datos. Tras 5 intentos fallidos el usuario se bloquea durante 10 minutos.'
    });
    campoClave.focus();
    return;
  }
  if (error instanceof ErrorApi && error.errores.length > 0) {
    const campos = { username: $('#login-usuario'), clave: campoClave };
    error.errores.forEach((e) => campos[e.campo] && marcarErrorCampo(campos[e.campo], e.mensaje));
    return;
  }
  mensajeLogin(error instanceof ErrorRed
    ? {
        tipo: 'error',
        titulo: 'No se pudo contactar al servidor',
        texto: 'Revise la conexión o que el sistema esté en ejecución y vuelva a intentarlo.'
      }
    : { tipo: 'error', titulo: 'No se pudo iniciar sesión', texto: mensajeDeError(error) });
}

function iniciarBloqueo(usuario, segundos) {
  terminarBloqueo(false);
  const fin = Date.now() + segundos * 1000;
  const tiempo = el('strong', { clase: 'codigo', texto: formatoMinutos(segundos) });
  const nodo = aviso('error', 'Usuario bloqueado temporalmente', null,
    el('p', { clase: 'mt-0.5' },
      `Por seguridad, el usuario ${usuario} quedó bloqueado tras 5 intentos fallidos. Podrá intentarlo de nuevo en `,
      tiempo, ' minutos.'));
  vaciar($('#login-mensaje')).append(nodo);
  $('#login-enviar').disabled = true;
  const intervalo = setInterval(() => {
    const restante = Math.ceil((fin - Date.now()) / 1000);
    if (restante <= 0) {
      terminarBloqueo(true);
    } else {
      tiempo.textContent = formatoMinutos(restante);
    }
  }, 1000);
  estado.bloqueo = { usuario, intervalo };
}

function terminarBloqueo(avisar) {
  if (!estado.bloqueo) return;
  clearInterval(estado.bloqueo.intervalo);
  estado.bloqueo = null;
  $('#login-enviar').disabled = false;
  mensajeLogin(avisar ? { tipo: 'info', titulo: 'El bloqueo terminó', texto: 'Ya puede volver a ingresar.' } : null);
}

function mensajeLogin(mensaje) {
  const zona = vaciar($('#login-mensaje'));
  if (mensaje) zona.append(aviso(mensaje.tipo, mensaje.titulo, mensaje.texto));
}

function pintarUsuariosDemo(usuario, clave, boton) {
  const lista = $('#lista-usuarios-demo');
  const botones = [];
  USUARIOS_DEMO.forEach((d, indice) => {
    const destino = indice < 2 ? lista : $('#lista-usuarios-demo-extra');
    const cuenta = el('button', {
      clase: 'cuenta-demo',
      attrs: { type: 'button', 'aria-label': `Usar el usuario ${d.usuario}`, 'aria-pressed': 'false' },
      on: {
        click: () => {
          usuario.value = d.usuario;
          clave.value = d.clave;
          usuario.dispatchEvent(new Event('input'));
          limpiarErrorCampo(clave);
          botones.forEach((b) => b.setAttribute('aria-pressed', String(b === cuenta)));
          boton.focus();
        }
      }
    },
      avatar(d.rol),
      el('span', { clase: 'min-w-0' },
        el('span', { clase: 'codigo block text-sm font-bold text-tinta', texto: d.usuario }),
        el('span', { clase: 'block text-xs text-tinta-2' }, d.rol, ' · clave ', el('span', { clase: 'codigo', texto: d.clave }))),
      icono('flecha-der', 'h-4 w-4 shrink-0'));
    botones.push(cuenta);
    destino.append(el('li', {}, cuenta));
  });
  // Si el usuario edita los campos a mano, ninguna cuenta queda marcada.
  usuario.addEventListener('input', () => {
    botones.forEach((b) => {
      if (b.getAttribute('aria-label') !== `Usar el usuario ${usuario.value.trim()}`) b.setAttribute('aria-pressed', 'false');
    });
  });
}

/* ========================================================== campos y botón */

export function marcarErrorCampo(campo, mensaje) {
  limpiarErrorCampo(campo);
  const id = `${campo.id}-error`;
  campo.setAttribute('aria-invalid', 'true');
  const previas = (campo.getAttribute('aria-describedby') || '').split(' ').filter(Boolean);
  campo.setAttribute('aria-describedby', [...previas, id].join(' '));
  const nodo = el('p', { clase: 'error-campo', attrs: { id } }, icono('error', 'mt-px h-4 w-4 shrink-0'), mensaje);
  (campo.closest('[data-campo]') || campo.parentElement).append(nodo);
}

export function limpiarErrorCampo(campo) {
  const id = `${campo.id}-error`;
  document.getElementById(id)?.remove();
  campo.removeAttribute('aria-invalid');
  const restantes = (campo.getAttribute('aria-describedby') || '').split(' ').filter((x) => x && x !== id);
  if (restantes.length) campo.setAttribute('aria-describedby', restantes.join(' '));
  else campo.removeAttribute('aria-describedby');
}

/** Estado "trabajando" de un botón de envío, sin cambiar su ancho bruscamente. */
const contenidoOriginal = new WeakMap();

export function ocupado(boton, activo, textoOcupado = 'Procesando…') {
  if (activo) {
    if (!contenidoOriginal.has(boton)) contenidoOriginal.set(boton, [...boton.childNodes]);
    boton.disabled = true;
    boton.setAttribute('aria-busy', 'true');
    boton.replaceChildren(el('span', { clase: 'giro', attrs: { 'aria-hidden': 'true' } }), textoOcupado);
  } else {
    boton.disabled = false;
    boton.removeAttribute('aria-busy');
    const original = contenidoOriginal.get(boton);
    if (original) boton.replaceChildren(...original);
    contenidoOriginal.delete(boton);
  }
}

/* ============================================= sesión activa y cabecera */

/** Pinta la cabecera con la sesión del servidor e inicia el contador de inactividad. */
export function iniciarSesionUI(sesion, { alSalir }) {
  estado.sesion = sesion;
  estado.alSalir = alSalir;
  estado.duracion = leerDuracion();
  const restante = Number(sesion.segundosRestantes);
  estado.expiraEn = Date.now() + (Number.isFinite(restante) && restante > 0 ? restante : estado.duracion) * 1000;

  $('#usuario-nombre').textContent = nombreVisible(sesion.nombreCompleto);
  $('#usuario-avatar').textContent = iniciales(sesion.nombreCompleto);
  $('#usuario-nombre').title = sesion.nombreCompleto;
  $('#usuario-rol').textContent = ROLES[sesion.rol] || sesion.rol;
  // Copia para el menú del celular, donde la barra superior no tiene espacio para el perfil.
  $('#menu-usuario-nombre').textContent = nombreVisible(sesion.nombreCompleto);
  $('#menu-usuario-avatar').textContent = iniciales(sesion.nombreCompleto);
  $('#menu-usuario-rol').textContent = ROLES[sesion.rol] || sesion.rol;
  $('#nav-bitacora').hidden = sesion.rol !== 'JEFATURA_OTIGD';

  const salir = $('#btn-salir');
  if (!salir.dataset.listo) {
    salir.dataset.listo = 'si';
    salir.addEventListener('click', () => cerrarSesion());
    $('#dlg-sesion-seguir').addEventListener('click', seguirConectado);
    $('#dlg-sesion-salir').addEventListener('click', () => {
      $('#dialogo-sesion').close('salir');
      cerrarSesion();
    });
  }
  arrancarReloj();
}

/** Toda respuesta válida del servidor renueva la inactividad (la llama api.js). */
export function registrarActividad() {
  if (!estado.sesion) return;
  estado.expiraEn = Date.now() + estado.duracion * 1000;
  actualizarReloj();
}

/** Cierre por el usuario: invalida el token en el servidor y vuelve al login. */
export async function cerrarSesion() {
  detenerReloj();
  try {
    await api.logout();
  } catch {
    /* Si el servidor no responde, la sesión igual se descarta en este navegador. */
  }
  sesionLocal.borrar();
  estado.alSalir();
  mostrarLogin({ tipo: 'info', titulo: 'Sesión cerrada', texto: 'Cerró su sesión correctamente.' });
}

/** Cierre forzado (401 del servidor o fin del contador). */
export function expirarSesion() {
  if (!estado.sesion) return;
  detenerReloj();
  sesionLocal.borrar();
  estado.alSalir();
  mostrarLogin({ tipo: 'aviso', titulo: 'Su sesión expiró', texto: 'Por seguridad, ingrese nuevamente para continuar.' });
}

function arrancarReloj() {
  detenerReloj();
  actualizarReloj();
  estado.intervalo = setInterval(actualizarReloj, 1000);
}

function detenerReloj() {
  clearInterval(estado.intervalo);
  estado.intervalo = null;
  const dialogo = $('#dialogo-sesion');
  if (dialogo && dialogo.open) dialogo.close('fin');
  estado.avisoAbierto = false;
}

function actualizarReloj() {
  if (!estado.sesion) return;
  const restante = Math.ceil((estado.expiraEn - Date.now()) / 1000);
  if (restante <= 0) {
    expirarSesion();
    return;
  }
  const texto = formatoMinutos(restante);
  $('#reloj-texto').textContent = texto;
  $('#reloj-sesion').setAttribute('aria-label', `Tiempo de sesión restante por inactividad: ${texto} minutos`);
  $('#reloj-sesion').classList.toggle('reloj-alerta', restante <= AVISO_SEGUNDOS);

  if (restante <= AVISO_SEGUNDOS) {
    $('#dlg-sesion-tiempo').textContent = texto;
    if (!estado.avisoAbierto) {
      estado.avisoAbierto = true;
      abrirDialogo($('#dialogo-sesion'), {
        foco: $('#dlg-sesion-seguir'),
        alCerrar: () => { estado.avisoAbierto = false; }
      });
    }
  } else if (estado.avisoAbierto) {
    $('#dialogo-sesion').close('renovada');
  }
}

async function seguirConectado() {
  const boton = $('#dlg-sesion-seguir');
  ocupado(boton, true, 'Renovando…');
  try {
    const { datos } = await api.sesion();
    // El rol y el nombre se vuelven a tomar del servidor.
    estado.sesion = datos;
    registrarActividad();
    $('#dialogo-sesion').close('renovada');
    anunciar('Sesión renovada por 15 minutos.');
    toast({ tipo: 'exito', titulo: 'Sesión renovada', mensaje: 'Puede continuar trabajando.', duracion: 4000 });
  } catch (error) {
    if (!(error instanceof ErrorApi && error.estado === 401)) {
      toast({ tipo: 'error', titulo: 'No se pudo renovar la sesión', mensaje: mensajeDeError(error) });
    }
  } finally {
    ocupado(boton, false);
  }
}

function guardarDuracion(segundos) {
  const valor = Number(segundos) > 0 ? Number(segundos) : DURACION_POR_DEFECTO;
  estado.duracion = valor;
  try {
    sessionStorage.setItem(CLAVE_DURACION, String(valor));
  } catch {
    /* se usa el valor en memoria */
  }
}

function leerDuracion() {
  try {
    const v = Number(sessionStorage.getItem(CLAVE_DURACION));
    if (v > 0) return v;
  } catch {
    /* sin almacenamiento */
  }
  return estado.duracion || DURACION_POR_DEFECTO;
}
