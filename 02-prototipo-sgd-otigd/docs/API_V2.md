# API v2 del prototipo SGD-OTIGD (CU03 + CU04 + CU11)

Contrato REST que consume el cliente web. Todas las rutas cuelgan de `http://localhost:8080`.

> **Estado:** la Fase 1 implementa autenticación, sesión, catálogos, bitácora, stubs, simulación de fallo y el
> formato de errores. Las filas marcadas *Fase 2* mantienen todavía la forma anterior y se completan en la fase siguiente.

## 1. Convenciones

| Tema | Regla |
|---|---|
| Autenticación | Cabecera `X-Session-Token: <token>` en todo `/api/**` salvo `POST /api/auth/login`. Sin token, o con token vencido o inexistente: **401**. |
| Inactividad | 15 minutos sin peticiones (configurable con `sgd.sesion.minutos-inactividad`). Cada petición válida renueva el plazo. |
| Correlación | El servidor responde siempre `X-Correlation-Id`. Si el cliente envía uno válido (`[A-Za-z0-9-]{1,64}`), se reutiliza. |
| Concurrencia | `GET /api/expedientes/{id}` devuelve `version` y la cabecera `ETag: "<version>"`. `POST .../derivar` acepta `If-Match: "<version>"` opcional; si no coincide: **409**. |
| Fechas | ISO-8601 en hora de Lima (`America/Lima`): `2026-11-30`, `2026-11-30T09:15:00`. |
| CSP | `default-src 'self'; script-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'; img-src 'self' data:`. **El cliente no puede usar scripts ni estilos en línea ni CDN externos**: todo el JS y el CSS deben servirse desde `/static`. |

## 2. Endpoints

| Método y ruta | Auth | Respuesta | Estado |
|---|---|---|---|
| `POST /api/auth/login` | pública | 200 `LoginResponse`; 401; 423 con `Retry-After` | Fase 1 |
| `GET /api/auth/session` | sesión | 200 `SesionResponse`; 401 | Fase 1 |
| `POST /api/auth/logout` | sesión | 204 | Fase 1 |
| `GET /api/expedientes?estado=&prioridad=&vencimiento=&q=&page=&size=` | sesión | 200 página de resúmenes | *Fase 2* (hoy: lista sin paginar, ya con `version`) |
| `GET /api/expedientes/{id}` | sesión | 200 detalle + `ETag` | Fase 1 parcial (`version`, `ETag`, `integridadVerificada`); DTO final en *Fase 2* |
| `POST /api/expedientes/{id}/derivar` | sesión + rol que deriva | 201 + `Location` | *Fase 2* (hoy: 200 con la respuesta anterior; `If-Match` ya activo) |
| `GET /api/derivaciones/{numeroProveido}/notificacion` | sesión | 200 `{estadoEntrega, intentos}` | *Fase 2* |
| `GET /api/notificaciones/mias?soloNoLeidas=` | sesión | 200 lista | *Fase 2* |
| `PATCH /api/notificaciones/{id}/leida` | sesión | 204 | *Fase 2* |
| `GET /api/bitacora?page=&size=&accion=&usuario=` | solo `JEFATURA_OTIGD` | 200 página; 403 | Fase 1 |
| `GET /api/catalogos` | sesión | 200 `CatalogosDTO` | Fase 1 |
| `GET /api/stubs/plataformas` | sesión | 200 lista | Fase 1 |
| `GET /api/bandeja/{codigo}` | sesión; propia o del equipo, ajenas y `TODOS` solo Jefatura | 200 `{notificaciones[], colaReintentos[]*, simularFallo*}` (*solo Jefatura); 403 | Transitorio: lo reemplaza `/notificaciones/mias` en *Fase 2* |
| `POST /api/demo/simular-fallo?activo=` | perfil `demo` + `JEFATURA_OTIGD` | 200 `{activo}`; 403; 404 fuera del perfil | Fase 1 |

## 3. Ejemplos

### 3.1 Login

```http
POST /api/auth/login
Content-Type: application/json

{"username": "jefatura.otigd", "clave": "Jefatura#2026"}
```

```json
{
  "token": "5b3c0f0e-8a51-4a37-9a3e-0f6f3c1f2d10",
  "username": "jefatura.otigd",
  "nombreCompleto": "Carlos Huamán Quispe (Jefe OTIGD)",
  "rol": "JEFATURA_OTIGD",
  "expiraEnSegundos": 900
}
```

Credenciales incorrectas o usuario inexistente (mismo mensaje en ambos casos):

```json
{
  "type": "urn:sgd-otigd:problema:sesion-invalida",
  "title": "Sesión inválida",
  "status": 401,
  "detail": "Usuario o clave incorrectos.",
  "instance": "/api/auth/login",
  "codigo": "SESION_INVALIDA",
  "correlationId": "2f0b6c8e-4d1a-4c55-9b0f-6a7d7e1c9a01"
}
```

Al quinto intento fallido el usuario queda bloqueado 10 minutos (`sgd.auth.minutos-bloqueo`):

```http
HTTP/1.1 423 Locked
Retry-After: 600
Content-Type: application/problem+json
```

```json
{
  "type": "urn:sgd-otigd:problema:usuario-bloqueado",
  "title": "Usuario bloqueado",
  "status": 423,
  "detail": "Usuario bloqueado temporalmente por intentos fallidos. Intente nuevamente en 600 segundos.",
  "codigo": "USUARIO_BLOQUEADO",
  "segundosRestantes": 600,
  "correlationId": "…"
}
```

### 3.2 Sesión y logout

```http
GET /api/auth/session
X-Session-Token: 5b3c0f0e-…
```

```json
{"username": "jefatura.otigd", "nombreCompleto": "Carlos Huamán Quispe (Jefe OTIGD)", "rol": "JEFATURA_OTIGD", "segundosRestantes": 899}
```

`POST /api/auth/logout` responde `204 No Content` y el token deja de ser válido.

### 3.3 Catálogos

```json
{
  "destinatarios": [
    {"username": "mesa.partes", "nombreCompleto": "Lucía Mendoza Paredes (Mesa de Partes)", "rol": "OPERADOR_MESA_PARTES", "equipo": null},
    {"username": "esp.sistemas", "nombreCompleto": "Valeria Torres Vega (Esp. Sistemas)", "rol": "EQUIPO_OTIGD", "equipo": "SISTEMAS"}
  ],
  "equipos": [
    {"codigo": "INFRA_SEG", "nombre": "Infraestructura y Seguridad de la Información", "siglas": "ISI"}
  ],
  "prioridades": [
    {"codigo": "MUY_URGENTE", "etiqueta": "Muy urgente (en el día)", "plazoMaximoDias": 0},
    {"codigo": "URGENTE", "etiqueta": "Urgente (hasta 1 día hábil)", "plazoMaximoDias": 1},
    {"codigo": "NORMAL", "etiqueta": "Normal (hasta 2 días hábiles)", "plazoMaximoDias": 2}
  ]
}
```

Los usuarios con rol `UNIDAD_SOLICITANTE` no aparecen como destinatarios. No se expone el correo institucional.

### 3.4 Bitácora (solo Jefatura OTIGD)

```http
GET /api/bitacora?page=0&size=2&accion=LOGIN_EXITOSO
X-Session-Token: …
```

```json
{
  "contenido": [
    {"id": 41, "fechaHora": "2026-11-30T09:15:02", "usuario": "jefatura.otigd", "direccionRed": "127.0.0.1",
     "accion": "LOGIN_EXITOSO", "idExpediente": "-", "detalle": "Inicio de sesión con rol JEFATURA_OTIGD"}
  ],
  "pagina": 0,
  "tamano": 2,
  "total": 1
}
```

`size` admite de 1 a 100; fuera de rango responde 400 con `errores`. Otros roles reciben 403 y el intento queda en la bitácora como `ACCESO_DENEGADO`.

Acciones registradas: `LOGIN_EXITOSO`, `LOGIN_FALLIDO`, `LOGIN_BLOQUEADO`, `USUARIO_BLOQUEADO`, `SESION_CERRADA`, `ACCESO_DENEGADO`, `DERIVAR_EXPEDIENTE`, `NOTIFICACION_EN_COLA`.

### 3.5 Derivar con control de versión

```http
GET /api/expedientes/EXP-2026-0001
X-Session-Token: …

HTTP/1.1 200 OK
ETag: "0"
```

```http
POST /api/expedientes/EXP-2026-0001/derivar
X-Session-Token: …
If-Match: "0"
Content-Type: application/json

{"tipoDestino": "USUARIO", "codigoDestino": "esp.sistemas", "tramite": "Atención técnica",
 "prioridad": "NORMAL", "indicaciones": "Revisar requerimiento", "plazoDias": 2, "conformidadSimulada": true}
```

Si otro usuario derivó antes:

```json
{
  "type": "urn:sgd-otigd:problema:expediente-modificado",
  "title": "Expediente modificado",
  "status": 409,
  "detail": "El expediente fue modificado por otro usuario; recargue y vuelva a intentar.",
  "codigo": "EXPEDIENTE_MODIFICADO",
  "correlationId": "…"
}
```

Sin `If-Match`, el bloqueo optimista de la base de datos (`@Version`) detecta igual la escritura concurrente y responde el mismo 409.

### 3.6 Simulación de fallo (perfil `demo`)

```http
POST /api/demo/simular-fallo?activo=true
X-Session-Token: <token de jefatura.otigd>
```

```json
{"activo": true}
```

## 4. Errores (`application/problem+json`, RFC 9457)

Campos siempre presentes: `type`, `title`, `status`, `detail`, `codigo`, `correlationId` (más `instance` cuando aplica).

| HTTP | `codigo` | Cuándo |
|---|---|---|
| 400 | `VALIDACION_CAMPOS` | Bean Validation; incluye `errores[{campo, mensaje}]` con **todos** los campos inválidos. |
| 400 | `FORMATO_INVALIDO` | JSON mal formado o enum desconocido. |
| 400 | `REGLA_DERIVACION` | Regla de negocio de CU03 (plazo, destino, conformidad, `If-Match` mal formado). |
| 401 | `SESION_INVALIDA` | Sin sesión, sesión vencida o credenciales inválidas. |
| 403 | `ACCESO_DENEGADO` | Rol sin permiso (se audita). |
| 404 | `EXPEDIENTE_NO_ENCONTRADO` / `NOT_FOUND` | Recurso inexistente. |
| 409 | `ESTADO_INVALIDO` | Transición de estado no permitida (patrón State). |
| 409 | `EXPEDIENTE_MODIFICADO` | Versión desactualizada o escritura concurrente. |
| 423 | `USUARIO_BLOQUEADO` | Bloqueo temporal por intentos fallidos; con `Retry-After` y `segundosRestantes`. |
| 500 | `ERROR_INTERNO` | Error no previsto; sin stack trace, solo `correlationId`. |

Ejemplo de validación:

```json
{
  "type": "urn:sgd-otigd:problema:validacion-campos",
  "title": "Datos inválidos",
  "status": 400,
  "detail": "3 campo(s) con errores de validación.",
  "codigo": "VALIDACION_CAMPOS",
  "errores": [
    {"campo": "codigoDestino", "mensaje": "El código o usuario destinatario es obligatorio."},
    {"campo": "tramite", "mensaje": "El trámite del proveído es obligatorio."},
    {"campo": "indicaciones", "mensaje": "Las indicaciones son obligatorias."}
  ],
  "correlationId": "…"
}
```
