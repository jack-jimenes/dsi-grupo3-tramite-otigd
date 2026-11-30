/**
 * Cliente de la API REST v2 (docs/API_V2.md).
 *
 * - Envía X-Session-Token en todo /api/** salvo el login.
 * - Interpreta los errores application/problem+json (RFC 9457), incluida la lista errores[].
 * - Un 401 en una ruta protegida cierra la sesión local y avisa al módulo de autenticación.
 * - Un fallo de red se informa una vez por operación para mostrar el banner de reintento.
 */

const CLAVE_TOKEN = 'sgd-otigd.token';

const oyentes = {
  sesionExpirada: () => {},
  actividad: () => {},
  errorRed: () => {},
  conexionRecuperada: () => {}
};

/** Registra los manejadores globales (los provee main.js). */
export function configurarApi(manejadores) {
  Object.assign(oyentes, manejadores);
}

/* ---------------------------------------------------------------- token */

// Respaldo en memoria si el navegador bloquea sessionStorage (modo privado estricto).
let memoria = null;

export const sesionLocal = {
  token() {
    try {
      return sessionStorage.getItem(CLAVE_TOKEN);
    } catch {
      return null;
    }
  },
  guardar(token) {
    try {
      sessionStorage.setItem(CLAVE_TOKEN, token);
    } catch {
      /* Sin almacenamiento la sesión dura lo que la pestaña abierta: se mantiene en memoria. */
    }
    memoria = token;
  },
  borrar() {
    try {
      sessionStorage.removeItem(CLAVE_TOKEN);
    } catch {
      /* nada que borrar */
    }
    memoria = null;
  }
};

const tokenActual = () => sesionLocal.token() || memoria;

/* --------------------------------------------------------------- errores */

/** Error HTTP con el cuerpo ProblemDetail del servidor. */
export class ErrorApi extends Error {
  constructor(estado, problema, cabeceras) {
    super((problema && (problema.detail || problema.title)) || `Error HTTP ${estado}`);
    this.name = 'ErrorApi';
    this.estado = estado;
    this.problema = problema || {};
    this.cabeceras = cabeceras;
  }

  get codigo() {
    return this.problema.codigo || null;
  }

  get titulo() {
    return this.problema.title || 'No se pudo completar la operación';
  }

  /** [{campo, mensaje}] cuando el servidor rechaza campos (400 VALIDACION_CAMPOS). */
  get errores() {
    return Array.isArray(this.problema.errores) ? this.problema.errores : [];
  }

  get correlationId() {
    return this.problema.correlationId || (this.cabeceras && this.cabeceras.get('X-Correlation-Id')) || null;
  }

  /** Segundos de espera de un 423, desde Retry-After o segundosRestantes. */
  get segundosEspera() {
    const cabecera = this.cabeceras && Number(this.cabeceras.get('Retry-After'));
    if (Number.isFinite(cabecera) && cabecera > 0) return cabecera;
    const cuerpo = Number(this.problema.segundosRestantes);
    return Number.isFinite(cuerpo) && cuerpo > 0 ? cuerpo : null;
  }
}

/** El servidor no respondió (sin red, servidor detenido o respuesta cortada). */
export class ErrorRed extends Error {
  constructor(causa) {
    super('No se pudo contactar al servidor.');
    this.name = 'ErrorRed';
    this.causa = causa;
  }
}

/** Texto para el usuario a partir de cualquier error capturado. */
export function mensajeDeError(error) {
  if (error instanceof ErrorRed) return 'No se pudo contactar al servidor. Revise la conexión y vuelva a intentarlo.';
  if (error instanceof ErrorApi) {
    if (error.estado >= 500) {
      const ref = error.correlationId ? ` Código de referencia: ${error.correlationId.slice(0, 8)}.` : '';
      return `El servidor no pudo completar la operación.${ref}`;
    }
    return error.message;
  }
  return 'Ocurrió un error inesperado en la página. Recárguela e intente de nuevo.';
}

/* ------------------------------------------------------------- solicitud */

/**
 * Realiza una petición JSON. Devuelve { datos, estado, cabeceras }.
 * opciones: { metodo, cuerpo, cabeceras, publica, senal }
 */
export async function solicitar(ruta, opciones = {}) {
  const { metodo = 'GET', cuerpo, cabeceras = {}, publica = false, senal } = opciones;
  const headers = { Accept: 'application/json, application/problem+json', ...cabeceras };
  if (cuerpo !== undefined) headers['Content-Type'] = 'application/json';
  const token = tokenActual();
  if (token && !publica) headers['X-Session-Token'] = token;

  let respuesta;
  try {
    respuesta = await fetch(ruta, {
      method: metodo,
      headers,
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
      credentials: 'same-origin',
      cache: 'no-store',
      signal: senal
    });
  } catch (causa) {
    if (causa && causa.name === 'AbortError') throw causa;
    const error = new ErrorRed(causa);
    oyentes.errorRed(error);
    throw error;
  }

  oyentes.conexionRecuperada();
  const datos = await leerCuerpo(respuesta);

  if (!respuesta.ok) {
    const error = new ErrorApi(respuesta.status, datos && typeof datos === 'object' ? datos : null, respuesta.headers);
    if (respuesta.status === 401 && !publica) {
      sesionLocal.borrar();
      oyentes.sesionExpirada(error);
    }
    throw error;
  }

  if (!publica) oyentes.actividad();
  return { datos, estado: respuesta.status, cabeceras: respuesta.headers };
}

async function leerCuerpo(respuesta) {
  if (respuesta.status === 204) return null;
  const tipo = respuesta.headers.get('Content-Type') || '';
  try {
    if (tipo.includes('json')) return await respuesta.json();
    const texto = await respuesta.text();
    return texto ? { detail: texto } : null;
  } catch {
    return null;
  }
}

/** Construye una query string omitiendo los valores vacíos. */
export function consulta(parametros) {
  const p = new URLSearchParams();
  for (const [clave, valor] of Object.entries(parametros)) {
    if (valor !== undefined && valor !== null && valor !== '') p.set(clave, valor);
  }
  const texto = p.toString();
  return texto ? `?${texto}` : '';
}

/* ------------------------------------------------- recursos del contrato */

export const api = {
  login: (username, clave) =>
    solicitar('/api/auth/login', { metodo: 'POST', cuerpo: { username, clave }, publica: true }),
  sesion: () => solicitar('/api/auth/session'),
  logout: () => solicitar('/api/auth/logout', { metodo: 'POST' }),

  expedientes: (filtros, opciones) => solicitar(`/api/expedientes${consulta(filtros)}`, opciones),
  expediente: (id, opciones) => solicitar(`/api/expedientes/${encodeURIComponent(id)}`, opciones),
  derivar: (id, version, cuerpo) =>
    solicitar(`/api/expedientes/${encodeURIComponent(id)}/derivar`, {
      metodo: 'POST',
      cuerpo,
      cabeceras: version !== undefined && version !== null ? { 'If-Match': `"${version}"` } : {}
    }),
  proveido: (numero) => solicitar(`/api/derivaciones/${encodeURIComponent(numero)}`),
  estadoNotificacion: (numero) => solicitar(`/api/derivaciones/${encodeURIComponent(numero)}/notificacion`),

  misNotificaciones: (soloNoLeidas) => solicitar(`/api/notificaciones/mias${consulta({ soloNoLeidas })}`),
  marcarLeida: (id) => solicitar(`/api/notificaciones/${encodeURIComponent(id)}/leida`, { metodo: 'PATCH' }),

  bitacora: (filtros, opciones) => solicitar(`/api/bitacora${consulta(filtros)}`, opciones),
  catalogos: () => solicitar('/api/catalogos'),
  plataformas: () => solicitar('/api/stubs/plataformas'),
  simularFallo: (activo) => solicitar(`/api/demo/simular-fallo${consulta({ activo })}`, { metodo: 'POST' })
};
