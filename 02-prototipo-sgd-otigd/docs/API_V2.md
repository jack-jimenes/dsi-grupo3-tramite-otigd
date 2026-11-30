# API v2 del prototipo SGD-OTIGD (CU03 + CU04 + CU11)

Contrato REST que consume el cliente web. Todas las rutas cuelgan de `http://localhost:8080`.
Los ejemplos de este documento son respuestas reales capturadas del prototipo (perfil `demo`, datos ficticios).

Con el perfil `dev` la especificación OpenAPI está en `/v3/api-docs` y la interfaz en `/swagger-ui.html`.

## 1. Convenciones

| Tema | Regla |
|---|---|
| Autenticación | Cabecera `X-Session-Token: <token>` en todo `/api/**` salvo `POST /api/auth/login`. Sin token, o con token vencido o inexistente: **401**. |
| Inactividad | 15 minutos sin peticiones (`sgd.sesion.minutos-inactividad`). Cada petición válida renueva el plazo. |
| Correlación | El servidor responde siempre `X-Correlation-Id`. Si el cliente envía uno válido (`[A-Za-z0-9-]{1,64}`), se reutiliza. |
| Concurrencia | `GET /api/expedientes/{id}` devuelve `version` y `ETag: "<version>"`. `POST .../derivar` acepta `If-Match: "<version>"` (opcional) y responde el `ETag` nuevo. Si la versión no coincide, o hay una escritura simultánea: **409**. |
| Fechas | ISO-8601 en hora de Lima (`America/Lima`): `2026-11-30`, `2026-11-30T09:15:00`. Los plazos se cuentan en días hábiles (sin fines de semana ni feriados nacionales configurados). |
| Paginación | `page` desde 0 y `size` de 1 a 100 (20 por defecto). Respuesta `{contenido[], pagina, tamano, total}`. |
| Codificación | Cuerpos en UTF-8 (`Content-Type: application/json`). |
| CSP | `default-src 'self'; script-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'; img-src 'self' data:`. **El cliente no puede usar scripts ni estilos en línea ni CDN externos**: todo el JS y el CSS deben servirse desde `/static`. |

## 2. Endpoints

| Método y ruta | Auth | Respuesta |
|---|---|---|
| `POST /api/auth/login` | pública | 200 `{token, username, nombreCompleto, rol, expiraEnSegundos}`; 401; 423 con `Retry-After` |
| `GET /api/auth/session` | sesión | 200 `{username, nombreCompleto, rol, segundosRestantes}`; 401 |
| `POST /api/auth/logout` | sesión | 204 |
| `GET /api/expedientes?estado=&prioridad=&vencimiento=&q=&page=&size=` | sesión | 200 página de resúmenes |
| `GET /api/expedientes/{id}` | sesión | 200 detalle + `ETag`; 404 |
| `POST /api/expedientes/{id}/derivar` | sesión + rol que deriva | **201** + `Location` + `ETag`; 400; 403; 404; 409 |
| `GET /api/derivaciones/{numeroProveido}` | sesión | 200 proveído; 404 |
| `GET /api/derivaciones/{numeroProveido}/notificacion` | sesión | 200 `{estadoEntrega, intentos}`; 404 |
| `GET /api/notificaciones/mias?soloNoLeidas=` | sesión | 200 lista de notificaciones del usuario o de su equipo |
| `PATCH /api/notificaciones/{id}/leida` | sesión (destinatario) | 204; 403 si es de otro destinatario; 404 |
| `GET /api/bitacora?page=&size=&accion=&usuario=` | solo `JEFATURA_OTIGD` | 200 página; 403 |
| `GET /api/catalogos` | sesión | 200 `{destinatarios[], equipos[], prioridades[]}` |
| `GET /api/stubs/plataformas` | sesión | 200 lista de stubs (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ, SGD PERÚ) |
| `POST /api/demo/simular-fallo?activo=` | perfil `demo` + `JEFATURA_OTIGD` | 200 `{activo}`; 403; 404 fuera del perfil |

Adiciones respecto del contrato original (compatibles): `version`/`ETag`/`If-Match` para el control de concurrencia,
`GET /api/derivaciones/{numeroProveido}` (recurso al que apunta el `Location` del 201) y los campos
`idExpediente`, `responsableActual`, `prioridad`, `plazoAsignadoDias` y `trazabilidad.observadoresFallidos` en la respuesta de derivar.

## 3. Autenticación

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

Credenciales incorrectas o usuario inexistente reciben el mismo mensaje:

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

Al quinto intento fallido el usuario queda bloqueado 10 minutos (`sgd.auth.minutos-bloqueo`), incluso con la clave correcta:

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

```json
{"username": "jefatura.otigd", "nombreCompleto": "Carlos Huamán Quispe (Jefe OTIGD)", "rol": "JEFATURA_OTIGD", "segundosRestantes": 899}
```

`POST /api/auth/logout` responde `204 No Content` y el token deja de ser válido.

## 4. Expedientes

### 4.1 Lista (bandeja)

Filtros opcionales y combinables:

| Parámetro | Valores |
|---|---|
| `estado` | `REGISTRADO`, `EN_TRAMITE`, `OBSERVADO`, `RESUELTO` |
| `prioridad` | `MUY_URGENTE`, `URGENTE`, `NORMAL` |
| `vencimiento` | `EN_PLAZO`, `VENCE_HOY`, `VENCIDO`, `SIN_PLAZO` (un expediente resuelto o sin plazo es `SIN_PLAZO`) |
| `q` | Texto (máx. 100) buscado en el identificador y el asunto, sin distinguir mayúsculas; `%` y `_` se buscan literalmente |

`GET /api/expedientes?size=2`:

```json
{
  "contenido": [
    {"id": "EXP-2026-0001", "version": 0, "asunto": "Solicitud de adecuación de módulo de consultas de Mesa de Partes Virtual",
     "tipoCodigo": "CAMBIO_SOFTWARE", "tipo": "Cambio de Software", "estadoCodigo": "REGISTRADO", "estado": "Registrado",
     "prioridad": "NORMAL", "responsableActual": "Sin asignar", "fechaVencimiento": null,
     "indicadorVencimiento": "SIN_PLAZO", "derivable": true, "motivoNoDerivable": null},
    {"id": "EXP-2026-0002", "version": 0, "asunto": "Evaluación de ampliación de capacidad de almacenamiento de respaldo nocturno",
     "tipoCodigo": "INFRAESTRUCTURA", "tipo": "Infraestructura TI", "estadoCodigo": "EN_TRAMITE", "estado": "En trámite",
     "prioridad": "URGENTE", "responsableActual": "Valeria Torres Vega (Esp. Sistemas) (esp.sistemas)",
     "fechaVencimiento": "2026-12-01", "indicadorVencimiento": "EN_PLAZO", "derivable": true, "motivoNoDerivable": null}
  ],
  "pagina": 0,
  "tamano": 2,
  "total": 5
}
```

`derivable` combina el estado (patrón State) con el rol del usuario. `GET /api/expedientes?estado=OBSERVADO`:

```json
{"contenido": [{"id": "EXP-2026-0004", "estado": "Observado", "derivable": false,
  "motivoNoDerivable": "El expediente está observado; debe subsanarse antes de derivarse.", "…": "…"}],
 "pagina": 0, "tamano": 20, "total": 1}
```

Para un rol sin permiso de derivar (`unidad.solicitante`), todos llegan con `derivable: false` y
`motivoNoDerivable: "Su rol no tiene permiso para derivar expedientes."`.

### 4.2 Detalle

```http
GET /api/expedientes/EXP-2026-0003

HTTP/1.1 200
ETag: "0"
```

```json
{
  "id": "EXP-2026-0003", "version": 0,
  "asunto": "Revisión urgente de reglas TLS 1.3 y política de control de acceso SGSI",
  "fechaRegistro": "2026-11-30", "unidadSolicitante": "Comité de Gobierno y Transformación Digital (CGTD)",
  "tipoCodigo": "SEGURIDAD_INFO", "tipo": "Seguridad de la Información", "tipoPlazoBaseDias": 1,
  "estadoCodigo": "REGISTRADO", "estado": "Registrado", "prioridad": "NORMAL", "responsableActual": "Sin asignar",
  "fechaVencimiento": null, "indicadorVencimiento": "SIN_PLAZO", "derivable": true, "motivoNoDerivable": null,
  "motivoObservacion": null, "resultadoAtencion": null,
  "adjuntos": [{"nombreArchivo": "auditoria_sgsi_2026.pdf", "tamanoMB": 3.1,
    "codigoIntegridadHash": "0eafd3480ca8f1f8ae009adcabf37a52f6f814f3f2f54ab0ffe260d51806a802", "integridadVerificada": true}],
  "actuaciones": [{"fechaHora": "2026-11-30T01:15:38.901439",
    "descripcionAccion": "Expediente registrado para evaluación de seguridad de la información",
    "estadoResultante": "Registrado", "usuarioResponsable": "Lucía Mendoza Paredes (Mesa de Partes)"}],
  "derivaciones": []
}
```

`integridadVerificada` recalcula el SHA-256 del contenido del adjunto y lo compara con el hash registrado.

### 4.3 Derivar (CU03)

```http
POST /api/expedientes/EXP-2026-0001/derivar
X-Session-Token: …
If-Match: "0"
Content-Type: application/json

{"tipoDestino": "USUARIO", "codigoDestino": "esp.sistemas", "tramite": "Atención técnica", "prioridad": "NORMAL",
 "indicaciones": "Revisar requerimiento del módulo de consultas", "plazoDias": 2, "conformidadSimulada": true}
```

| Campo | Regla |
|---|---|
| `tipoDestino` | `USUARIO` o `EQUIPO` (obligatorio) |
| `codigoDestino` | Username o código de equipo (obligatorio, máx. 64) |
| `tramite` | Obligatorio, máx. 150 |
| `prioridad` | `MUY_URGENTE` (0 días), `URGENTE` (1), `NORMAL` (2) |
| `indicaciones` | Obligatorio, máx. 1000 |
| `plazoDias` | 0 a 2; además la estrategia aplica el máximo de la prioridad y, en Seguridad de la Información, el del tipo |
| `conformidadSimulada` | Debe ser `true` |

```http
HTTP/1.1 201
Location: /api/derivaciones/PROV-2026-0002
ETag: "1"
```

```json
{
  "numeroProveido": "PROV-2026-0002",
  "idExpediente": "EXP-2026-0001",
  "estadoActual": "En trámite",
  "responsableActual": "Valeria Torres Vega (Esp. Sistemas) (esp.sistemas)",
  "prioridad": "NORMAL",
  "plazoAsignadoDias": 2,
  "fechaVencimiento": "2026-12-02",
  "notificacion": {"estadoEntrega": "ENTREGADA", "intentos": 1},
  "trazabilidad": {
    "estrategiaAplicada": "ReglaPorPrioridad",
    "estadoAnterior": "Registrado",
    "estadoNuevo": "En trámite",
    "observadoresEjecutados": ["BitacoraAuditoriaObserver", "NotificadorBandejaObserver"],
    "observadoresFallidos": [],
    "duracionMs": 49
  }
}
```

La notificación es asíncrona: `notificacion.estadoEntrega` puede llegar todavía como `EN_PROCESO`. En ese caso el
cliente consulta `GET /api/derivaciones/{numeroProveido}/notificacion` hasta obtener `ENTREGADA` o `FALLIDA_EN_COLA`.
`trazabilidad` alimenta el "Modo demostración" del cliente (patrón aplicado, transición de estado, observadores y tiempo).

Errores habituales:

- Versión desactualizada (otro usuario derivó antes):

```json
{"type": "urn:sgd-otigd:problema:expediente-modificado", "title": "Expediente modificado", "status": 409,
 "detail": "El expediente fue modificado por otro usuario; recargue y vuelva a intentar.",
 "instance": "/api/expedientes/EXP-2026-0001/derivar", "codigo": "EXPEDIENTE_MODIFICADO", "correlationId": "…"}
```

- Estado que no admite derivación (patrón State):

```json
{"type": "urn:sgd-otigd:problema:estado-invalido", "title": "Transición de estado inválida", "status": 409,
 "detail": "El expediente EXP-2026-0004 está en estado Observado y no puede derivarse hasta ser subsanado.",
 "instance": "/api/expedientes/EXP-2026-0004/derivar", "codigo": "ESTADO_INVALIDO", "correlationId": "…"}
```

- Validación (todos los campos inválidos a la vez):

```json
{"type": "urn:sgd-otigd:problema:validacion-campos", "title": "Datos inválidos", "status": 400,
 "detail": "4 campo(s) con errores de validación.", "instance": "/api/expedientes/EXP-2026-0003/derivar",
 "codigo": "VALIDACION_CAMPOS", "correlationId": "…",
 "errores": [
   {"campo": "tramite", "mensaje": "El trámite del proveído es obligatorio."},
   {"campo": "indicaciones", "mensaje": "Las indicaciones son obligatorias."},
   {"campo": "codigoDestino", "mensaje": "El código o usuario destinatario es obligatorio."},
   {"campo": "plazoDias", "mensaje": "El plazo no puede superar 2 días hábiles."}]}
```

- Valor fuera de un enum (`"tipoDestino": "OFICINA"`):

```json
{"codigo": "VALIDACION_CAMPOS", "status": 400,
 "errores": [{"campo": "tipoDestino", "mensaje": "Valor no permitido. Use uno de: [USUARIO, EQUIPO]."}], "…": "…"}
```

- Regla de negocio (Strategy), por ejemplo `MUY_URGENTE` con 1 día: 400 `REGLA_DERIVACION`.

### 4.4 Proveído y estado de la notificación

`GET /api/derivaciones/PROV-2026-0002`:

```json
{"numeroProveido": "PROV-2026-0002", "fechaEmision": "2026-11-30T04:16:37.304151",
 "origen": "Lucía Mendoza Paredes (Mesa de Partes)", "destino": "Valeria Torres Vega (Esp. Sistemas)",
 "codigoDestino": "esp.sistemas", "tramite": "Atención técnica", "prioridad": "NORMAL", "plazoAsignadoDias": 2,
 "fechaVencimiento": "2026-12-02", "indicaciones": "Revisar requerimiento del módulo de consultas"}
```

`GET /api/derivaciones/PROV-2026-0002/notificacion`:

```json
{"estadoEntrega": "ENTREGADA", "intentos": 1}
```

| `estadoEntrega` | Significado |
|---|---|
| `EN_PROCESO` | El despachador asíncrono aún no termina (incluye los reintentos con espera de 100, 200 y 400 ms). |
| `ENTREGADA` | La notificación está en la bandeja del destinatario. |
| `FALLIDA_EN_COLA` | Falló tras 3 intentos (flujo 7a); queda en la cola y se reprocesa cada 30 s. |

## 5. Notificaciones (CU04)

`GET /api/notificaciones/mias?soloNoLeidas=true` (sesión de `esp.sistemas`; el usuario ve las suyas y las de su equipo):

```json
[{"id": 1, "idExpediente": "EXP-2026-0001", "origen": "Lucía Mendoza Paredes (Mesa de Partes)",
  "destino": "Valeria Torres Vega (Esp. Sistemas)", "codigoDestino": "esp.sistemas", "prioridad": "NORMAL",
  "plazoDias": 2, "fechaVencimiento": "2026-12-02",
  "mensaje": "Se derivó el expediente EXP-2026-0001 (Atención técnica) desde Lucía Mendoza Paredes (Mesa de Partes). Plazo máximo: 2 día(s) hábil(es) (vence 2026-12-02).",
  "fechaEmision": "2026-11-30T04:16:37.329155", "leido": false, "estadoEntrega": "ENTREGADA", "intentos": 1}]
```

`PATCH /api/notificaciones/1/leida` responde `204 No Content`. Si la notificación es de otro destinatario: 403 (se
audita como `ACCESO_DENEGADO`); si no existe: 404.

## 6. Catálogos, bitácora, stubs y demo

### 6.1 Catálogos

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

Los usuarios `UNIDAD_SOLICITANTE` no son destinatarios y no se expone el correo institucional. Regla útil para el cliente:
los expedientes de tipo `SEGURIDAD_INFO` solo se derivan al equipo `INFRA_SEG`, a sus integrantes o a Jefatura OTIGD.

### 6.2 Bitácora (solo Jefatura OTIGD)

`GET /api/bitacora?page=0&size=2&accion=LOGIN_EXITOSO`:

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

Acciones registradas: `LOGIN_EXITOSO`, `LOGIN_FALLIDO`, `LOGIN_BLOQUEADO`, `USUARIO_BLOQUEADO`, `SESION_CERRADA`,
`ACCESO_DENEGADO`, `DERIVACION_EXITOSA`, `DERIVACION_FALLIDA`, `OBSERVADOR_FALLIDO`, `NOTIFICACION_EN_COLA`,
`NOTIFICACION_REENTREGADA`, `NOTIFICACION_DESCARTADA`.

### 6.3 Simulación de fallo (perfil `demo`, Jefatura)

`POST /api/demo/simular-fallo?activo=true` → `{"activo": true}`. Mientras está activo, las notificaciones terminan en
`FALLIDA_EN_COLA` (flujo 7a); al desactivarlo, el reproceso periódico las entrega.

## 7. Errores (`application/problem+json`, RFC 9457)

Campos siempre presentes: `type`, `title`, `status`, `detail`, `codigo` y `correlationId` (más `instance` cuando aplica).

| HTTP | `codigo` | Cuándo |
|---|---|---|
| 400 | `VALIDACION_CAMPOS` | Bean Validation o valor fuera de un enum; incluye `errores[{campo, mensaje}]` con **todos** los campos inválidos. |
| 400 | `FORMATO_INVALIDO` | JSON mal formado o no codificado en UTF-8. |
| 400 | `REGLA_DERIVACION` | Regla de negocio de CU03 (plazo de la estrategia, destino, conformidad, `If-Match` mal formado). |
| 401 | `SESION_INVALIDA` | Sin sesión, sesión vencida o credenciales inválidas. |
| 403 | `ACCESO_DENEGADO` | Rol sin permiso o recurso de otro usuario (se audita). |
| 404 | `EXPEDIENTE_NO_ENCONTRADO` / `NOT_FOUND` | Recurso inexistente. |
| 409 | `ESTADO_INVALIDO` | Transición de estado no permitida (patrón State). |
| 409 | `EXPEDIENTE_MODIFICADO` | Versión desactualizada o escritura concurrente. |
| 423 | `USUARIO_BLOQUEADO` | Bloqueo temporal por intentos fallidos; con `Retry-After` y `segundosRestantes`. |
| 500 | `ERROR_INTERNO` | Error no previsto; sin stack trace, solo `correlationId`. |
