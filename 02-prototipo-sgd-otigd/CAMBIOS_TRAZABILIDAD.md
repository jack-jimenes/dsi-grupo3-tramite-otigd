# Cambios de trazabilidad del prototipo (diseño ↔ código)

Registro de clases nuevas y de cambios de firma introducidos por la corrección de hallazgos.
Sirve para actualizar los diagramas **05** (vista lógica), **07** (vista de desarrollo), **09** (clases de diseño),
**15** (secuencia CU03), **16** (componentes) y **17** (arquitectura web).

Ninguna clase, interfaz ni paquete del diagrama 09 se renombró ni se eliminó.

## 1. Clases nuevas

| Clase | Paquete | Capa | Motivo | Hallazgo | Diagramas |
|---|---|---|---|---|---|
| `InterceptorSesion` | `presentacion` | Presentación | Exige `X-Session-Token` en `/api/**` salvo el login y publica el usuario autenticado como atributo de la petición. | B1 | 09, 16, 17 |
| `ContadorProveidoEntity` | `infraestructura.persistencia` | Infraestructura | Contador anual de proveídos (`contador_proveido`) bloqueado con `PESSIMISTIC_WRITE`. | B3 | 09, 07 |
| `ContadorProveidoJpaRepository` | `infraestructura.persistencia` | Infraestructura | Alta idempotente del contador (`ON CONFLICT DO NOTHING`) y lectura con bloqueo. | B3 | 09, 07 |
| `UsuarioBloqueadoException` | `aplicacion` | Aplicación | Bloqueo temporal tras 5 intentos fallidos (HTTP 423 + `Retry-After`). | B2 | 09 |
| `ExpedienteModificadoException` | `aplicacion` | Aplicación | La versión enviada en `If-Match` ya no es la vigente (HTTP 409). | B4 | 09 |
| `Pagina<T>` (record) | `dominio.puertos` | Dominio | Resultado paginado de los puertos sin depender de Spring Data. | B1b | 09 |

Tipos anidados (no son clases de nivel superior, se listan para completar la trazabilidad):

| Tipo | Contenedor | Motivo |
|---|---|---|
| `LoginResponse`, `SesionResponse` | `AuthController` | Contrato v2 de login y sesión (`LoginRequest` ya existía; ahora con `@NotBlank`/`@Size`). |
| `PaginaDTO`, `RegistroBitacoraDTO`, `CatalogosDTO`, `DestinatarioDTO`, `EquipoDTO`, `PrioridadDTO`, `ActuacionDTO`, `NotificacionDTO` | `ExpedienteConsultaController` | Catálogos, bitácora, bandeja y actuaciones del detalle devuelven DTOs, no objetos de dominio (sin correo institucional). |
| `ControlIntentos` (privado) | `AuthService` | Conteo de intentos fallidos y fin del bloqueo por usuario. |
| Filtro anónimo `OncePerRequestFilter` | `ConfiguracionArquitectura` | Cabeceras de seguridad y `X-Correlation-Id`; se registró como bean para no crear otra clase. |

## 2. Cambios de firma en clases existentes

| Clase | Antes | Después | Hallazgo |
|---|---|---|---|
| `IEstadoExpediente` y sus 4 estados | `derivar(exp, proveido, plazo, actor, numero)`, `observar(exp, motivo, actor)`, `resolver(exp, resultado, actor)`, `subsanar(exp, actor)` | Se agrega el parámetro final `LocalDateTime momento` a los cuatro métodos. | B10 |
| `Expediente` | `derivar/observar/resolver/subsanar` y `agregarActuacion(desc, actor)` con `LocalDateTime.now()` | Mismo parámetro `momento`; nuevos `getVersion()` / `asignarVersion(Long)`. | B10, B4 |
| `DocumentoAdjunto` | Verificaba solo la longitud del hash. | `contenidoSimulado`, `desdeContenido(...)`, `calcularHash(...)` con `MessageDigest` SHA-256 y comparación en tiempo constante. | C1 |
| `Usuario.tienePermiso` | Solo distinguía `DERIVAR`. | Agrega `CONSULTAR_BITACORA`, `SIMULAR_FALLO` y `VER_BANDEJA_AJENA` (solo `JEFATURA_OTIGD`). | B1, B2b |
| `IExpedienteRepository` | `contarDerivaciones()` | Se elimina; se agregan `siguienteNumeroProveido(int anio)` y `obtenerHashClave(String)`. | B3, B2 |
| `IBitacora` | — | Se agrega `listarPagina(pagina, tamano, accion, usuario)`. | B1b |
| `AuthService` | Clave compartida, 15 min fijos, `setUltimaActividadParaPrueba`. | BCrypt (`PasswordEncoder`), minutos y bloqueo desde `.yml`, `validarSesionActiva`, `segundosRestantes`, `purgarSesionesVencidas` (`@Scheduled`); se elimina el hook de prueba. | B2, C4 |
| `DerivacionService` | `@Transactional` en todo el método; el evento se publicaba dentro de la transacción. | Autoriza fuera de la transacción; numeración, control de versión y persistencia van en `TransactionOperations`; notifica a los observadores **después del commit**. El comando agrega `versionEsperada`. | B3, B4, B5 (adelantado) |
| `NotificadorAsincrono` | `LocalDateTime.now()` | Recibe el `Clock` por constructor. | B10 |
| `ConfiguracionArquitectura` | `Clock.systemDefaultZone()` | `Clock` de `America/Lima`, `PasswordEncoder`, `@EnableScheduling`, registro de `InterceptorSesion` (`WebMvcConfigurer`) y filtro de cabeceras. | B10, B1, B17 |
| `GlobalExceptionHandler` | Mapa `{timestamp, status, codigo, mensaje}` | Extiende `ResponseEntityExceptionHandler` y devuelve `ProblemDetail` (RFC 9457). | API v2 |
| `ExpedienteRepositoryImpl.guardar` | Borraba y reinsertaba actuaciones y derivaciones. | Solo inserta las nuevas (historial append-only). | B8 (adelantado, necesario para `UNIQUE`) |

## 3. Cambios de esquema

| Tabla | Cambio | Hallazgo |
|---|---|---|
| `expedientes` | Columna `version` (`@Version`, bloqueo optimista). | B4 |
| `derivaciones` | `numero_proveido` `NOT NULL UNIQUE`. | B3 |
| `contador_proveido` | Tabla nueva (`anio` PK, `ultimo_numero`). | B3 |
| `usuarios` | Columna `clave_hash` (BCrypt, 60 caracteres). | B2 |
| `documentos_adjuntos` | Columna `contenido_simulado` (bytes del documento ficticio). | C1 |

## 4. Cambios de ruta

| Antes | Después | Motivo |
|---|---|---|
| `POST /api/notificaciones/simular-fallo` (pública) | `POST /api/demo/simular-fallo` (perfil `demo` + Jefatura) | B2b |
| `/h2-console` siempre activa | Solo con el perfil `dev` | B2b |

## 5. Pendiente de actualizar en los diagramas

- **09 Clases de diseño:** las seis clases nuevas, el parámetro `momento` en `IEstadoExpediente`, `version` en `Expediente` y los métodos nuevos de los puertos.
- **15 Secuencia CU03:** `autorizar` antes de abrir la transacción; `siguienteNumeroProveido` con bloqueo; `alt` de versión desactualizada (409); publicación a observadores después del commit.
- **16 Componentes / 17 Arquitectura web:** `InterceptorSesion` y filtro de cabeceras delante de los controladores.
- **05 / 07:** contador de proveídos y `Pagina<T>` en los puertos.

## 6. Fase 2 (resiliencia, calidad y resto del contrato)

| Clase nueva | Paquete | Capa | Motivo | Hallazgo |
|---|---|---|---|---|
| `CalendarioLaboral` | `dominio.reglas` | Dominio | Días hábiles sin fines de semana ni feriados de `sgd.calendario.feriados`. | B11, C5 |
| `IndicadorVencimiento` (enum) | `dominio.modelo` | Dominio | EN_PLAZO, VENCE_HOY, VENCIDO, SIN_PLAZO. | Contrato v2 |
| `ResumenExpediente` (record) | `dominio.puertos` | Dominio | Proyección de la lista sin cargar el agregado. | B9 |

Tipos anidados: `IExpedienteRepository.FiltroResumen`, `ProveidoDTO.TipoDestino`, `DerivacionResponseDTO.NotificacionEstadoDTO` / `TrazabilidadDTO`, `ExpedienteConsultaController.ExpedienteResumenDTO` / `ExpedienteDetalleDTO` / `AdjuntoDTO` / `DerivacionDTO`, `DerivacionService.ResultadoTransaccion`.

| Clase | Cambio | Hallazgo |
|---|---|---|
| `IEstadoExpediente` y estados | Nuevo `Optional<String> motivoNoDerivable()` (el patrón State decide si se puede derivar). | Contrato v2 |
| `IReglaDerivacion`, `ReglaPorPrioridad`, `ReglaPorTipo` | `getCalendarioLaboral()`; las reglas reciben el calendario por constructor (se mantiene el constructor sin argumentos). | B11 |
| `PublicadorEventosDerivacion` / `EventoExpedienteDerivado` | try/catch por observador; el evento registra observadores ejecutados y fallidos. `ISujetoDerivacion` no cambia. | B7 |
| `DerivacionService` | Recibe `IBitacora`; audita `DERIVACION_FALLIDA` y `OBSERVADOR_FALLIDO`; `ResultadoDerivacion` con estado anterior, observadores y duración. | B6, B7 |
| `NotificadorAsincrono` | Backoff exponencial, `reprocesarColaReintentos()` (`@Scheduled`), constantes `USUARIO_SISTEMA`/`DIRECCION_INTERNA`. El V(G) = 6 de `procesarConReintentos` no cambia. | B12 |
| `ConfiguracionArquitectura` | Pool con `CallerRunsPolicy`, hilos no daemon, bean de apagado ordenado, bean `CalendarioLaboral`, bean `OpenAPI` (perfil dev). | B14, B11, B17 |
| `INotificador` | `buscarPorNumeroProveido`, `listarParaDestinos`, `buscarPorId`, `marcarLeida`. | Contrato v2 |
| `IExpedienteRepository` | `buscarResumenes`, `buscarIdExpedientePorProveido`. | B9 |
| `Notificacion` | `numeroProveido` (`asociarProveido`). | Contrato v2 |
| `AuthService` | `denegar(...)` para 403 auditados por propiedad del recurso. | B1 |
| `ExpedienteEntity` | Colecciones y responsables `LAZY`. | B9 |

Rutas: se agregan `GET /api/derivaciones/{n}`, `GET /api/derivaciones/{n}/notificacion`, `GET /api/notificaciones/mias`, `PATCH /api/notificaciones/{id}/leida`; `POST /derivar` responde 201; se retira `GET /api/bandeja/{codigo}`.

## 7. Acción de bitácora renombrada: `DERIVAR_EXPEDIENTE` → `DERIVACION_EXITOSA`

Desde el commit `81436` (B6), `BitacoraAuditoriaObserver` registra la derivación confirmada como `DERIVACION_EXITOSA`
(después del commit) y `DerivacionService` registra `DERIVACION_FALLIDA` cuando la transacción falla. La acción
`DERIVAR_EXPEDIENTE` ya no existe en el código ni en las pruebas.

Dónde sigue apareciendo el nombre antiguo (fuera del prototipo; los cambios propuestos están en
`04-hito-s16-informe-final/CAMBIOS_PENDIENTES_INFORME.md`):

| Documento | Ubicación | Cómo aparece |
|---|---|---|
| `03-hito-s15-exposicion/Guion_Exposicion_S15_30min_Grupo3.md` | "Secuencia exacta de clics en vivo", Escenario 1, línea 40 ("Mostrar resultado") | Texto literal `DERIVAR_EXPEDIENTE` |
| `01-diagramas/capturas-prototipo/02_derivacion_exitosa_observer_bitacora.png` | Panel "Bitácora de Auditoría Inmutable" | Visible en la imagen |
| `04-hito-s16-informe-final/Informe_Final_DSI_Grupo3_CasoA.docx` / `.md` | Figura 21 (misma captura, `word/media/image22.png`) | Visible en la imagen |
| `03-hito-s15-exposicion/Entregable_S15_Avance_U3_U4_Grupo3.docx` / `.md` | Figura 9 (misma captura, `word/media/image10.png`) | Visible en la imagen |
| `03-hito-s15-exposicion/Presentacion_S15_Grupo3_CasoA.pptx` | Diapositiva 23 (misma captura, `ppt/media/image15.png`) | Visible en la imagen |
| Informe, Tabla 10, fila CN01; Entregable S15, sección 5.2, fila CN01 | Columna "Resultado obtenido" | No nombra la acción ("bitácora OK" / "bitácora registrada"); conviene precisarla |
| `AUDITORIA_PROTOTIPO_SGD_OTIGD.md`, hallazgo B6 | Descripción del hallazgo | Es el registro histórico de la auditoría; no se modifica |

## 8. Fase 3 (evidencia y DevOps)

No hay clases de producción nuevas. Cambios que afectan a los diagramas:

| Elemento | Cambio | Hallazgo | Diagramas |
|---|---|---|---|
| `Dockerfile` | Dos etapas (Maven/JDK 17 → JRE 17 Alpine), usuario sin privilegios, `TZ=America/Lima`, `HEALTHCHECK` sobre `/actuator/health` | B18 | 08 (vista física) |
| `spring-boot-starter-actuator` | Solo expone `/actuator/health`, sin detalles | B18 | 08, 16 |
| `docker-compose.yml`, `application-postgres.yml` | Credenciales desde `.env` (plantilla `.env.example`), sin valores por defecto | B18 | 08 |
| `pom.xml` | `maven-enforcer-plugin` con `requireJavaVersion [17,22)` | B19 | — |
| `.github/workflows/ci.yml` | `mvn -B verify` con Temurin 17 y reporte JaCoCo como artefacto | B20 | — |

Pruebas nuevas (no forman parte del diagrama de clases): `RendimientoDerivacionTest` (RNF06), y Awaitility en lugar de
esperas fijas en `CajaNegraDerivacionTest`, `DerivacionContratoTest` y `NotificacionesMiasTest`.
