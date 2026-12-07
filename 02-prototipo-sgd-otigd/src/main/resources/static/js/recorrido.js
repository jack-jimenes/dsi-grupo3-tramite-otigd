/**
 * Recorrido guiado para la demostración (driver.js, servido desde /vendor sin CDN).
 *
 * El botón "Recorrido guiado" abre un menú: recorrido completo o por caso de uso (CU11, bandeja,
 * CU03, CU04, bitácora y modo demostración). Cada paso prepara la pantalla que necesita (navega,
 * abre el expediente o el panel de derivación) y resalta el elemento real. El recorrido no emite
 * proveídos ni modifica datos: el panel de derivación se abre para explicarlo y se cierra sin enviar.
 *
 * Los textos se insertan con textContent (nunca como HTML). Si un paso no puede mostrarse con la
 * cuenta actual (por ejemplo, la bitácora sin rol de Jefatura), se explica en un globo centrado.
 */
import { driver } from '../vendor/driver/driver.js';
import { $, el, icono, abrirDialogo } from './ui.js';
import { esJefatura } from './auth.js';

const CLAVE_PENDIENTE = 'sgd-otigd.recorrido';
const ESPERA_MS = 5000;

/* ------------------------------------------------------------ utilidades */

const pausa = (ms) => new Promise((r) => setTimeout(r, ms));
const visible = (n) => !!n && n.isConnected && n.getClientRects().length > 0 && !n.closest('[hidden]');
const enLogin = () => !$('#vista-login').hidden;
const enApp = () => !$('#app').hidden;

/** Primer elemento visible entre varios selectores (permite alternativas en el celular). */
function primero(...selectores) {
  for (const s of selectores) {
    const n = typeof s === 'function' ? s() : $(s);
    if (visible(n)) return n;
  }
  return null;
}

/** Bloque que contiene a un elemento (sección, fieldset o campo). */
const bloque = (selector, contenedor = '[data-campo], fieldset, section') => () => $(selector)?.closest(contenedor) || $(selector);

/** Espera a que una condición devuelva un elemento visible. */
async function esperar(fn, ms = ESPERA_MS) {
  const limite = Date.now() + ms;
  while (Date.now() < limite) {
    const n = fn();
    if (visible(n)) return n;
    await pausa(60);
  }
  return null;
}

function leerPendiente() {
  try {
    return JSON.parse(sessionStorage.getItem(CLAVE_PENDIENTE) || 'null');
  } catch {
    return null;
  }
}

function guardarPendiente(valor) {
  try {
    if (valor) sessionStorage.setItem(CLAVE_PENDIENTE, JSON.stringify(valor));
    else sessionStorage.removeItem(CLAVE_PENDIENTE);
  } catch {
    /* sin almacenamiento: el recorrido simplemente no se reanuda */
  }
}

/* ------------------------------------------------- preparación de pantallas */

const estado = {
  guia: null,          // instancia de driver.js
  pasos: [],
  indice: 0,
  ocupado: false,
  expediente: null,    // expediente elegido para la demostración
  panelPropio: false,  // el recorrido abrió el panel de derivación
  demoPrevio: null     // el modo demostración estaba abierto antes del recorrido
};

async function irA(hash, listo) {
  if (location.hash !== hash) location.hash = hash;
  return esperar(listo);
}

const irInicio = () => irA('#/inicio', () => $('.indicadores'));
const irBandeja = () => irA('#/bandeja', () => $('#lista-expedientes .fila-expediente') || $('#lista-expedientes'));

/** Abre un expediente derivable (Registrado o En trámite) para mostrar el detalle y CU03. */
async function abrirExpediente() {
  if (estado.expediente && location.hash === `#/expedientes/${estado.expediente}` && visible($('#titulo-expediente'))) return true;
  if (!estado.expediente) {
    await irBandeja();
    const filas = [...document.querySelectorAll('#lista-expedientes .fila-expediente')];
    const candidatas = [
      ...filas.filter((f) => /Registrado/.test(f.textContent)),
      ...filas.filter((f) => /En trámite/.test(f.textContent)),
      ...filas
    ].map((f) => f.dataset.id).filter((id, i, a) => id && a.indexOf(id) === i);
    for (const id of candidatas.slice(0, 4)) {
      await irA(`#/expedientes/${encodeURIComponent(id)}`, () => $('#titulo-expediente'));
      const boton = $('.btn-derivar');
      // Sin botón, el rol no deriva: cualquier expediente sirve para mostrar el detalle.
      if (!boton || boton.getAttribute('aria-disabled') !== 'true') {
        estado.expediente = id;
        break;
      }
    }
    if (!estado.expediente && candidatas[0]) estado.expediente = candidatas[0];
  }
  if (!estado.expediente) return false;
  return !!(await irA(`#/expedientes/${encodeURIComponent(estado.expediente)}`, () => $('#titulo-expediente')));
}

async function abrirDerivacion() {
  if (visible($('#form-derivar'))) return true;
  if (!(await abrirExpediente())) return false;
  const boton = $('.btn-derivar');
  if (!boton || boton.getAttribute('aria-disabled') === 'true') return false;
  boton.click();
  estado.panelPropio = true;
  return !!(await esperar(() => $('#form-derivar')));
}

function cerrarDerivacion() {
  if (!estado.panelPropio) return;
  estado.panelPropio = false;
  const panel = $('.panel-lateral[open]');
  if (panel) panel.close('recorrido');
}

async function abrirDemo() {
  if (estado.demoPrevio === null) estado.demoPrevio = !!$('#panel-demo');
  if (!$('#panel-demo')) $('#interruptor-demo')?.click();
  return !!(await esperar(() => $('#panel-demo')));
}

function restaurarDemo() {
  if (estado.demoPrevio === null) return;
  const abierto = !!$('#panel-demo');
  if (abierto !== estado.demoPrevio) $('#interruptor-demo')?.click();
  estado.demoPrevio = null;
}

/** Deja la pantalla como la necesita el paso: cierra lo que sobra y navega. */
async function preparar(paso) {
  if (!paso.panel) cerrarDerivacion();
  if (!paso.demo) restaurarDemo();
  // En el celular el menú lateral tapa la pantalla: se cierra antes de cada paso.
  if ($('#app').classList.contains('menu-abierto')) $('#btn-menu')?.click();
  if (paso.antes) return paso.antes();
  return true;
}

/* ----------------------------------------------------------------- pasos */

const pasosLogin = () => [
  {
    titulo: 'Sistema de Trámite Documentario OTIGD',
    etiqueta: 'Inicio',
    texto: ['Prototipo del SGD de la OTIGD-JNJ. Este recorrido muestra, sobre la interfaz real, cómo se usa el sistema paso a paso.',
      'Use Siguiente y Anterior para avanzar; puede cerrarlo en cualquier momento.'],
    elemento: () => primero('.login-titular', '.login-identidad'),
    lado: 'bottom'
  },
  {
    titulo: 'Autenticar usuario',
    etiqueta: 'CU11',
    texto: ['Todos los casos de uso protegidos incluyen CU11. El usuario ingresa con la cuenta que le asignó la OTIGD; el servidor valida la clave y entrega un token de sesión.'],
    elemento: () => $('#form-login'),
    lado: 'left'
  },
  {
    titulo: 'Cuentas de demostración',
    etiqueta: 'Actores',
    texto: ['Cada cuenta representa un actor del modelo de casos de uso: Mesa de Partes, Jefatura OTIGD, los especialistas y la Unidad solicitante.',
      'Un clic en una cuenta completa el usuario y la clave.'],
    elemento: bloque('#lista-usuarios-demo', 'section'),
    lado: 'top'
  },
  {
    titulo: 'Seguridad del acceso',
    etiqueta: 'CU11 · Seguridad',
    texto: ['Tras 5 intentos fallidos el usuario queda bloqueado 10 minutos, y la sesión se cierra tras 15 minutos de inactividad.'],
    elemento: () => $('#login-enviar'),
    lado: 'top'
  }
];

const pasoContinuarLogin = {
  id: 'continuar-login',
  titulo: 'Ingrese para continuar',
  etiqueta: 'Siguiente parte',
  texto: ['Elija la cuenta jefatura.otigd (puede derivar y ver la bitácora) y presione Ingresar.',
    'El recorrido continuará solo dentro del sistema.'],
  elemento: () => primero('#lista-usuarios-demo .cuenta-demo', '#lista-usuarios-demo'),
  lado: 'top',
  boton: 'Entendido'
};

const pasosSesion = () => [
  {
    titulo: 'Sesión iniciada',
    etiqueta: 'CU11',
    texto: ['El nombre y el rol se leen siempre del servidor. Los permisos dependen del rol: por ejemplo, solo la Jefatura ve la bitácora y la Unidad solicitante no deriva.'],
    elemento: () => primero('.shell-ruta .saludo', '.shell-perfil', '#btn-menu'),
    lado: 'bottom',
    antes: irInicio
  },
  {
    titulo: 'Sesión de 15 minutos',
    etiqueta: 'CU11 · Seguridad',
    texto: ['El reloj de la barra lateral muestra el tiempo que queda por inactividad. Dos minutos antes del cierre aparece un aviso para seguir conectado.'],
    elemento: () => primero('#reloj-sesion', '#btn-menu'),
    lado: 'right'
  },
  {
    titulo: 'Cerrar sesión',
    etiqueta: 'CU11',
    texto: ['Invalida el token en el servidor y vuelve a la pantalla de inicio de sesión.'],
    elemento: () => primero('#btn-salir', '#btn-menu'),
    lado: 'right'
  }
];

const pasosBandeja = () => [
  {
    titulo: 'Inicio',
    etiqueta: 'Inicio',
    texto: ['Es la pantalla principal tras ingresar. Los indicadores cuentan los expedientes en bandeja, en trámite, por derivar y observados; un clic abre la bandeja ya filtrada.'],
    elemento: () => $('.indicadores'),
    lado: 'bottom',
    antes: irInicio
  },
  {
    titulo: 'Expediente destacado',
    etiqueta: 'Inicio',
    texto: ['El expediente abierto que más apremia: primero los vencidos o que vencen hoy, luego la prioridad y la fecha de vencimiento.'],
    elemento: () => $('.destacado'),
    lado: 'bottom',
    antes: irInicio
  },
  {
    titulo: 'Estado y plazos',
    etiqueta: 'Inicio',
    texto: ['La evolución cuenta los expedientes abiertos de cada día; la dona reparte la bandeja por estado y el medidor indica qué parte de los expedientes con plazo sigue en plazo. Todo se calcula con los datos del servidor.'],
    elemento: () => primero('.tarjeta-estados', '.inicio-rejilla'),
    lado: 'left',
    antes: irInicio
  },
  {
    titulo: 'Secciones del sistema',
    etiqueta: 'Navegación',
    texto: ['Cada trámite tiene su propia sección en la barra lateral: bandeja, derivar expediente, seguimiento de plazos, notificaciones y, para la Jefatura, la bitácora.'],
    elemento: () => primero('.shell-nav', '#btn-menu'),
    lado: 'right',
    antes: irInicio
  },
  {
    titulo: 'Buscar y filtrar',
    etiqueta: 'Bandeja',
    texto: ['Búsqueda por número o asunto (atajo: tecla /) y filtros por estado, prioridad y plazo.'],
    elemento: () => $('#contenido form[role="search"]'),
    lado: 'bottom',
    antes: irBandeja
  },
  {
    titulo: 'Lista de expedientes',
    etiqueta: 'Bandeja',
    texto: ['Cada fila muestra el número, el estado, el asunto, la prioridad y el semáforo del plazo. Se abre con un clic o con las flechas del teclado.'],
    elemento: () => $('#lista-expedientes'),
    lado: 'top',
    antes: irBandeja
  },
  {
    titulo: 'Detalle del expediente',
    etiqueta: 'Expediente',
    texto: ['Al abrir un expediente se ve su folio, tipo, estado, semáforo de plazo y prioridad.'],
    elemento: () => $('.detalle-cabecera'),
    lado: 'bottom',
    antes: abrirExpediente
  },
  {
    titulo: 'Ciclo de vida (patrón State)',
    etiqueta: 'Expediente · State',
    texto: ['Registrado, En trámite, Observado o Resuelto. El estado decide qué acciones se permiten: un expediente observado o resuelto no se puede derivar (409).'],
    elemento: () => $('.detalle-cabecera .ciclo'),
    lado: 'bottom',
    antes: abrirExpediente
  },
  {
    titulo: 'Datos y responsable',
    etiqueta: 'Expediente',
    texto: ['Unidad solicitante, responsable actual, plazo vigente en días hábiles y proveídos emitidos.'],
    elemento: () => $('.detalle-datos'),
    lado: 'top',
    antes: abrirExpediente
  },
  {
    titulo: 'Hoja de ruta, proveídos y adjuntos',
    etiqueta: 'Trazabilidad',
    texto: ['La hoja de ruta registra cada actuación sobre el expediente; la pestaña Proveídos lista las derivaciones emitidas.'],
    elemento: () => $('#detalle-tab-ruta')?.parentElement,
    lado: 'top',
    antes: abrirExpediente
  }
];

const sinDerivar = {
  titulo: 'Esta cuenta no puede derivar',
  texto: ['La derivación (CU03) requiere permiso para derivar y un expediente Registrado o En trámite.',
    'Ingrese como jefatura.otigd o mesa.partes para ver este paso.']
};

const pasosDerivar = () => [
  {
    titulo: 'Derivar expediente',
    etiqueta: 'CU03 · Caso crítico',
    texto: ['El botón se habilita solo si el usuario tiene permiso y el expediente está Registrado o En trámite.',
      'CU03 toca a la vez seguridad, bitácora, plazos, estados y notificación.'],
    elemento: () => {
      const boton = $('.btn-derivar');
      return boton && boton.getAttribute('aria-disabled') !== 'true' ? boton : null;
    },
    lado: 'bottom',
    antes: abrirExpediente,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Panel de derivación',
    etiqueta: 'CU03',
    texto: ['La derivación se hace en dos pasos: datos del proveído y revisión antes de emitir. En este recorrido no se emite nada.'],
    elemento: () => $('#der-titulo')?.closest('.der-cabecera'),
    lado: 'bottom',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Destino: usuario o equipo',
    etiqueta: 'CU03 · Flujo alterno 3a',
    texto: ['Se deriva a una persona o directamente a un equipo de la OTIGD.'],
    elemento: bloque('#der-tipo-usuario', 'fieldset'),
    lado: 'left',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Destinatario',
    etiqueta: 'CU03 · Validación',
    texto: ['Solo se ofrecen destinos válidos: nunca el responsable actual y, para Seguridad de la Información, solo el equipo de seguridad o la Jefatura.'],
    elemento: bloque('#der-destino', '[data-campo]'),
    lado: 'left',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Prioridad (patrón Strategy)',
    etiqueta: 'CU03 · Strategy',
    texto: ['La prioridad define el plazo máximo: muy urgente en el día, urgente 1 día hábil y normal 2 días hábiles. Cada regla de plazo es una estrategia intercambiable.'],
    elemento: bloque('#der-prioridad-normal', 'fieldset'),
    lado: 'left',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Plazo en días hábiles',
    etiqueta: 'CU03 · Plazos',
    texto: ['El sistema calcula la fecha de vencimiento en días hábiles, sin contar fines de semana ni feriados.'],
    elemento: bloque('#der-plazo', '[data-campo]'),
    lado: 'left',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Proveído',
    etiqueta: 'CU03',
    texto: ['El proveído lleva el trámite solicitado y las indicaciones para el destinatario. La vista previa muestra el documento tal como se emitirá; el número se asigna al emitir.'],
    elemento: () => primero('.der-vista-previa', bloque('#der-tramite', '[data-campo]')),
    lado: 'left',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  },
  {
    titulo: 'Revisar y emitir',
    etiqueta: 'CU03 · RNF06',
    texto: ['Al emitir, en una sola operación el sistema valida, cambia el estado a En trámite, registra la bitácora y responde en menos de 3 segundos.',
      'La notificación al destinatario se envía después, de forma asíncrona (patrón Observer).'],
    elemento: () => $('.der-pie'),
    lado: 'top',
    alinear: 'end',
    panel: true,
    antes: abrirDerivacion,
    siFalta: sinDerivar,
    grupo: 'cu03'
  }
];

const pasosNotificar = () => [
  {
    titulo: 'Notificar al destinatario',
    etiqueta: 'CU04',
    texto: ['La campana muestra cuántos avisos sin leer tiene el usuario. Se actualiza al navegar y después de cada derivación.'],
    elemento: () => $('#btn-campana'),
    lado: 'bottom',
    alinear: 'end'
  },
  {
    titulo: 'Mis notificaciones',
    etiqueta: 'CU04',
    texto: ['Cada aviso indica el expediente, quién lo derivó, la prioridad y el plazo. Se puede marcar como leído o ir al expediente.'],
    elemento: () => $('#lista-notificaciones'),
    lado: 'top',
    antes: () => irA('#/notificaciones', () => $('#lista-notificaciones'))
  },
  {
    titulo: 'Si falla el envío',
    etiqueta: 'CU03 · Flujo de excepción 7a',
    texto: ['La derivación no se pierde: la notificación se reintenta hasta tres veces, queda en cola para reprocesarse y el incidente se registra en la bitácora.',
      'Se puede simular desde el modo demostración.'],
    centrado: true,
    elemento: () => null,
    antes: () => irA('#/notificaciones', () => $('#lista-notificaciones'))
  }
];

const pasosBitacora = () => [
  {
    titulo: 'Bitácora de auditoría',
    etiqueta: 'Auditoría',
    texto: ['Registro inalterable de las acciones del sistema. Solo la Jefatura OTIGD tiene acceso.'],
    elemento: () => (esJefatura() ? primero('#nav-bitacora', '#btn-menu') : null),
    lado: 'right',
    siFalta: {
      titulo: 'Bitácora de auditoría',
      texto: ['Registro inalterable de las acciones del sistema. Solo la Jefatura OTIGD tiene acceso.',
        'Ingrese como jefatura.otigd para verla.']
    }
  },
  {
    titulo: 'Registro de cada acción',
    etiqueta: 'Auditoría · Trazabilidad',
    texto: ['Cada ingreso, derivación, notificación o fallo queda con fecha y hora, usuario, expediente, detalle y origen. Se filtra por acción y por usuario.'],
    elemento: () => primero(() => $('#contenido table'), '#contenido'),
    lado: 'top',
    antes: () => irA('#/bitacora', () => $('#bit-accion')),
    soloSi: esJefatura
  }
];

const pasosDemo = () => [
  {
    titulo: 'Modo demostración',
    etiqueta: 'Exposición',
    texto: ['Panel técnico para la exposición: muestra cómo los patrones de diseño y los requisitos no funcionales se ejecutan en cada derivación.'],
    elemento: () => primero('#interruptor-demo', '#btn-menu'),
    lado: 'right'
  },
  {
    titulo: 'Trazabilidad técnica',
    etiqueta: 'State · Strategy · Observer',
    texto: ['Tras una derivación muestra el cambio de estado (State), la regla de plazo aplicada (Strategy), la notificación asíncrona (Observer) y el tiempo de respuesta frente al límite de 3 segundos (RNF06).'],
    elemento: () => $('#panel-demo'),
    lado: 'left',
    demo: true,
    antes: abrirDemo
  },
  {
    titulo: 'Simular el fallo 7a',
    etiqueta: 'Flujo de excepción 7a',
    texto: ['Hace fallar el envío de la notificación para mostrar los reintentos y la cola, sin revertir la derivación.'],
    elemento: () => $('#demo-fallo')?.closest('section') || $('#demo-fallo')?.parentElement,
    lado: 'left',
    demo: true,
    antes: abrirDemo
  },
  {
    titulo: 'Plataformas del Estado',
    etiqueta: 'RNF10',
    texto: ['PIDE y SGD Perú están simuladas con stubs; aquí se ve su disponibilidad.'],
    elemento: () => $('#demo-plataformas')?.closest('section') || $('#demo-plataformas')?.parentElement,
    lado: 'left',
    demo: true,
    antes: abrirDemo
  }
];

const pasoFin = {
  titulo: 'Fin del recorrido',
  etiqueta: 'Listo',
  texto: ['Ese es el flujo completo: autenticación (CU11), bandeja, derivación con proveído (CU03), notificación (CU04), bitácora y trazabilidad técnica.',
    'Puede repetir cualquier parte desde el botón Recorrido guiado.'],
  centrado: true,
  elemento: () => null,
  antes: irInicio
};

/** Catálogo del menú. "sesion" indica que el recorrido necesita haber ingresado. */
const RECORRIDOS = [
  {
    id: 'completo', titulo: 'Recorrido completo', icono: 'ruta', sesion: false,
    descripcion: 'Todo el flujo de punta a punta, en el orden en que se usa.',
    pasos: () => (enLogin()
      ? [...pasosLogin(), pasoContinuarLogin]
      : [...pasosSesion(), ...pasosBandeja(), ...pasosDerivar(), ...pasosNotificar(), ...pasosBitacora(), ...pasosDemo(), pasoFin])
  },
  {
    id: 'cu11', titulo: 'CU11 · Autenticar usuario', icono: 'candado', sesion: false,
    descripcion: 'Inicio de sesión, cuentas por rol, bloqueo y sesión de 15 minutos.',
    pasos: () => (enLogin() ? pasosLogin() : pasosSesion())
  },
  {
    id: 'bandeja', titulo: 'Bandeja y expediente', icono: 'bandeja', sesion: true,
    descripcion: 'Inicio, indicadores, filtros, estados, plazos y detalle del expediente.',
    pasos: pasosBandeja
  },
  {
    id: 'cu03', titulo: 'CU03 · Derivar expediente', icono: 'enviar', sesion: true,
    descripcion: 'Destino, prioridad, plazo, proveído y emisión. No se envía nada.',
    pasos: pasosDerivar
  },
  {
    id: 'cu04', titulo: 'CU04 · Notificar al destinatario', icono: 'campana', sesion: true,
    descripcion: 'Campana, avisos sin leer y reintento si falla el envío (7a).',
    pasos: pasosNotificar
  },
  {
    id: 'bitacora', titulo: 'Bitácora de auditoría', icono: 'bitacora', sesion: true,
    descripcion: 'Registro inalterable de acciones. Solo para la Jefatura.',
    pasos: pasosBitacora
  },
  {
    id: 'demo', titulo: 'Modo demostración', icono: 'rayo', sesion: true,
    descripcion: 'Patrones State, Strategy y Observer, RNF06 y simulación de fallo.',
    pasos: pasosDemo
  }
];

/* ------------------------------------------------------------- driver.js */

function crearGuia() {
  return driver({
    animate: true,
    smoothScroll: true,
    allowClose: true,
    overlayClickBehavior: 'ninguno',
    overlayColor: '#0A192D',
    overlayOpacity: 0.62,
    stagePadding: 6,
    stageRadius: 12,
    popoverOffset: 12,
    disableActiveInteraction: true,
    popoverClass: 'recorrido-globo',
    onNextClick: () => { siguiente(); },
    onPrevClick: () => { anterior(); },
    onCloseClick: () => { terminar(); },
    onDestroyStarted: () => { terminar(); },
    onPopoverRender: (globo) => pintarGlobo(globo)
  });
}

/** Contenido del globo con nodos DOM y textContent: nunca se interpreta texto como HTML. */
function pintarGlobo(globo) {
  const paso = estado.pasos[estado.indice];
  if (!paso) return;
  const datos = paso.faltante || paso;
  globo.title.replaceChildren(datos.titulo);
  const parrafos = datos.texto.map((t) => el('p', { texto: t }));
  const etiqueta = paso.faltante ? null : paso.etiqueta;
  globo.description.replaceChildren(...(etiqueta ? [el('span', { clase: 'recorrido-etiqueta', texto: etiqueta })] : []), ...parrafos);
  globo.progress.textContent = `${estado.indice + 1} de ${estado.pasos.length}`;
  const ultimo = estado.indice === estado.pasos.length - 1;
  globo.nextButton.textContent = paso.boton || (ultimo ? 'Terminar' : 'Siguiente');
  globo.previousButton.textContent = 'Anterior';
  globo.closeButton.textContent = '×';
  globo.closeButton.setAttribute('aria-label', 'Cerrar el recorrido');
}

async function mostrar(indice) {
  if (estado.ocupado || !estado.guia) return;
  estado.ocupado = true;
  try {
    const i = indice;
    const paso = estado.pasos[i];
    const listo = await preparar(paso);
    if (!estado.guia) return;
    // preparar() ya esperó la pantalla; aquí solo se da margen a que el elemento termine de pintarse.
    const nodo = listo === false || paso.centrado ? null : await esperar(paso.elemento, 1500);
    if (!estado.guia) return;
    // Sin elemento el globo se muestra centrado; si el paso trae una explicación alternativa, se usa esa.
    paso.faltante = !nodo && paso.siFalta ? paso.siFalta : null;
    // Si la cuenta no puede hacer esa parte, se explica una vez y se omiten los demás pasos del grupo.
    if (paso.faltante && paso.grupo) {
      estado.pasos = estado.pasos.filter((otro, k) => k <= i || otro.grupo !== paso.grupo);
    }
    estado.indice = i;
    estado.guia.highlight({
      element: nodo || undefined,
      popover: {
        title: ' ',
        description: ' ',
        side: paso.lado || 'bottom',
        align: paso.alinear || 'start',
        showButtons: ['next', 'previous', 'close'],
        disableButtons: i === 0 ? ['previous'] : [],
        showProgress: true,
        progressText: ' '
      }
    });
  } finally {
    estado.ocupado = false;
  }
}

function siguiente() {
  const paso = estado.pasos[estado.indice];
  if (paso?.id === 'continuar-login') {
    guardarPendiente({ recorrido: 'completo' });
    terminar({ conservarPendiente: true });
    primero('#lista-usuarios-demo .cuenta-demo', '#login-usuario')?.focus();
    return;
  }
  if (estado.indice >= estado.pasos.length - 1) terminar();
  else mostrar(estado.indice + 1);
}

function anterior() {
  if (estado.indice > 0) mostrar(estado.indice - 1);
}

function terminar({ conservarPendiente = false } = {}) {
  if (!estado.guia) return;
  const guia = estado.guia;
  estado.guia = null;
  guia.destroy();
  cerrarDerivacion();
  restaurarDemo();
  estado.pasos = [];
  estado.expediente = null;
  if (!conservarPendiente) guardarPendiente(null);
  document.body.classList.remove('recorriendo');
}

function iniciar(id) {
  const def = RECORRIDOS.find((r) => r.id === id);
  if (!def) return;
  if (estado.guia) terminar();
  // Los pasos que no aplican a la cuenta actual (p. ej. la bitácora sin rol de Jefatura) se quitan al inicio.
  estado.pasos = def.pasos().filter((paso) => !paso.soloSi || paso.soloSi());
  estado.indice = 0;
  estado.expediente = null;
  estado.guia = crearGuia();
  document.body.classList.add('recorriendo');
  mostrar(0);
}

/* ------------------------------------------------------------------ menú */

function abrirMenu() {
  const conSesion = enApp();
  const idTitulo = 'recorrido-menu-titulo';
  const opciones = RECORRIDOS.map((r) => {
    const deshabilitado = r.sesion && !conSesion;
    return el('li', {},
      el('button', {
        clase: 'recorrido-opcion',
        attrs: { type: 'button', value: r.id, disabled: deshabilitado, 'aria-describedby': `recorrido-desc-${r.id}` }
      },
        el('span', { clase: 'recorrido-opcion-icono', attrs: { 'aria-hidden': 'true' } }, icono(r.icono, 'h-5 w-5')),
        el('span', { clase: 'min-w-0 flex-1' },
          el('span', { clase: 'block font-semibold text-tinta', texto: r.titulo }),
          el('span', {
            clase: 'block text-xs text-tinta-2',
            texto: deshabilitado ? 'Disponible después de iniciar sesión.' : r.descripcion,
            attrs: { id: `recorrido-desc-${r.id}` }
          })),
        icono('flecha-der', 'h-4 w-4 shrink-0 text-tinta-3')));
  });
  const cerrar = el('button', { clase: 'btn btn-secundario', texto: 'Cancelar', attrs: { type: 'button' } });
  const dialogo = el('dialog', { clase: 'dialogo recorrido-menu', attrs: { 'aria-labelledby': idTitulo } },
    el('div', { clase: 'p-6 pb-4' },
      el('h2', { clase: 'text-lg font-semibold', texto: 'Recorrido guiado', attrs: { id: idTitulo } }),
      el('p', { clase: 'mt-1 text-sm text-tinta-2', texto: 'Elija qué mostrar. El recorrido resalta la interfaz real y no modifica datos.' })),
    el('ul', { clase: 'recorrido-lista' }, ...opciones),
    el('div', { clase: 'flex justify-end border-t border-borde px-6 py-4' }, cerrar));

  dialogo.addEventListener('click', (ev) => {
    const opcion = ev.target.closest('.recorrido-opcion');
    if (opcion && !opcion.disabled) dialogo.close(opcion.value);
  });
  cerrar.addEventListener('click', () => dialogo.close(''));
  document.body.append(dialogo);
  abrirDialogo(dialogo, {
    cerrarConFondo: true,
    alCerrar: (valor) => {
      dialogo.remove();
      if (valor && valor !== 'fondo') iniciar(valor);
    }
  });
}

/* --------------------------------------------------------------- arranque */

/** Conecta los botones "Recorrido guiado" del inicio de sesión y de la cabecera. */
export function montarRecorrido() {
  for (const boton of [$('#login-recorrido'), $('#btn-recorrido')]) {
    boton?.addEventListener('click', () => abrirMenu());
  }
}

/** Tras ingresar: si el recorrido completo se empezó en el login, continúa dentro del sistema. */
export async function reanudarRecorrido() {
  const pendiente = leerPendiente();
  if (!pendiente) return;
  guardarPendiente(null);
  await esperar(() => $('#lista-expedientes') || $('#contenido h1'));
  iniciar(pendiente.recorrido);
}

/** Al cerrar sesión se detiene cualquier recorrido en curso. */
export function detenerRecorrido() {
  terminar();
}
