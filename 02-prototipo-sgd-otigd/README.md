# Prototipo Vertical — `CU03: Derivar expediente` (OTIGD – JNJ)

Prototipo funcional del **vertical slice** para el curso *Diseño de Sistemas de Información* (UNMSM – FISI, 2026-2, Grupo 3, Caso A).

> **Alcance estricto (Guía, Sección 6):** Implementa exclusivamente el caso de uso crítico `CU03: Derivar expediente` junto con `CU04: Notificar al destinatario` y `CU11: Autenticar usuario` (sesión de 15 min y RBAC), manteniendo las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ, SGD PERÚ) como stubs simulados.

## Requisitos

- Java 17 (Temurin 17 recomendado). El build exige Java `[17,22)` con `maven-enforcer-plugin`: con JDK 22 o superior
  (por ejemplo, JDK 25) se detiene con un mensaje, porque Mockito inline falla en las pruebas.
- Maven 3.9 o superior. No se necesita Node ni conexión a internet para ejecutar.
- Docker Desktop, solo para el despliegue con PostgreSQL.

## Ejecución rápida (H2 embebido, cero configuración)
```bash
cd 02-prototipo-sgd-otigd
mvn spring-boot:run
```
Luego abrir `http://localhost:8080` e iniciar sesión con uno de los usuarios de demostración (tabla de abajo o bloque
"Usuarios de demostración" de la pantalla de login). Sin perfil explícito se activa el perfil `demo`, que habilita
`POST /api/demo/simular-fallo`.

## Cliente web

Interfaz de cliente ligero (HTML5, módulos JavaScript ES y Tailwind CSS compilado) servida por la propia aplicación,
sin CDN ni recursos externos. Pantallas: inicio de sesión (CU11), bandeja de expedientes con búsqueda y filtros, detalle
con hoja de ruta, proveídos y adjuntos, derivación en dos pasos con seguimiento de la notificación (CU03 y CU04), "Mis
notificaciones" y bitácora (solo Jefatura OTIGD). Un **modo demostración**, que se activa desde el pie de página, abre
un panel con la trazabilidad técnica de la última derivación (patrones, RNF06 y stubs) para la exposición.

- Guía técnica (estructura, variables de diseño, decisiones y accesibilidad): [`docs/FRONTEND.md`](docs/FRONTEND.md).
- Recompilar el CSS tras cambiar estilos: `./build-css.sh` (CLI standalone de Tailwind v3.4.17, sin Node).

## Perfiles

| Perfil | Se activa | Qué agrega |
|---|---|---|
| `demo` | Por defecto (sin perfil explícito) | `POST /api/demo/simular-fallo` (solo Jefatura OTIGD) para demostrar el flujo de excepción 7a. |
| `dev` | A mano, junto con `demo` | Documentación OpenAPI (`/v3/api-docs`), Swagger UI (`/swagger-ui.html`) y consola H2 (`/h2-console`). |
| `postgres` | Docker Compose (`SPRING_PROFILES_ACTIVE=postgres`) | PostgreSQL 15 en lugar de H2. Sin `demo` ni `dev`. |

Para desarrollo local con Swagger y la consola H2:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo,dev
```

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`. Para probar la API, primero ejecute `POST /api/auth/login`, copie el `token` y péguelo en **Authorize** (esquema `sesion`, cabecera `X-Session-Token`).
- **Consola H2:** `http://localhost:8080/h2-console`, con JDBC URL `jdbc:h2:mem:sgd_otigd`, usuario `sa` y clave vacía.
- Fuera del perfil `dev`, esas tres rutas responden 404.

## Usuarios de demostración

Datos ficticios (Ley 29733). Las claves se guardan en la base solo como hash BCrypt. Tras 5 intentos fallidos el usuario queda bloqueado 10 minutos.

| Usuario | Clave | Rol | ¿Deriva? | ¿Ve la bitácora? |
|---|---|---|---|---|
| `mesa.partes` | `MesaPartes#2026` | `OPERADOR_MESA_PARTES` | Sí | No |
| `jefatura.otigd` | `Jefatura#2026` | `JEFATURA_OTIGD` | Sí | Sí |
| `esp.sistemas` | `Sistemas#2026` | `EQUIPO_OTIGD` (Sistemas) | Sí | No |
| `esp.seguridad` | `Seguridad#2026` | `EQUIPO_OTIGD` (Infraestructura y Seguridad) | Sí | No |
| `esp.soporte` | `Soporte#2026` | `EQUIPO_OTIGD` (Soporte Técnico) | Sí | No |
| `unidad.solicitante` | `Solicitante#2026` | `UNIDAD_SOLICITANTE` | No | No |

## API

El contrato REST v2 (endpoints, ejemplos JSON reales y formato de errores `ProblemDetail`) está en [`docs/API_V2.md`](docs/API_V2.md).
Toda la API exige la cabecera `X-Session-Token` salvo `POST /api/auth/login`.

| Endpoint | Uso |
|---|---|
| `POST /api/auth/login`, `GET /api/auth/session`, `POST /api/auth/logout` | CU11: sesión de 15 min |
| `GET /api/expedientes`, `GET /api/expedientes/{id}` | Bandeja paginada con filtros y detalle |
| `POST /api/expedientes/{id}/derivar` | CU03 (201 + `Location` + trazabilidad) |
| `GET /api/derivaciones/{numeroProveido}[/notificacion]` | Proveído emitido y estado de la notificación (polling) |
| `GET /api/notificaciones/mias`, `PATCH /api/notificaciones/{id}/leida` | CU04: bandeja del usuario |
| `GET /api/bitacora` | Bitácora paginada (solo Jefatura OTIGD) |
| `GET /api/catalogos`, `GET /api/stubs/plataformas` | Catálogos y stubs de plataformas del Estado |

## Ejecución con Docker Compose (PostgreSQL 15 + API)

La imagen se compila dentro de Docker (no hace falta compilar antes) y las credenciales se leen de un archivo `.env`
que no se versiona:

```bash
cd 02-prototipo-sgd-otigd
cp .env.example .env      # y cambie POSTGRES_PASSWORD
docker compose up --build
```

- Si falta una variable en `.env`, Compose se detiene con un mensaje ("Defina POSTGRES_PASSWORD en .env").
- El contenedor corre con un usuario sin privilegios, en hora de Lima (`TZ=America/Lima`), y su `HEALTHCHECK` consulta
  `http://localhost:8080/actuator/health` (el único endpoint del actuator expuesto, sin detalles).
- En PostgreSQL el esquema se crea con `ddl-auto: update` (sin migraciones), suficiente para el prototipo.

## Pruebas y cobertura

```bash
cd 02-prototipo-sgd-otigd
mvn clean verify          # compila, ejecuta las 85 pruebas y genera JaCoCo
```

Reporte HTML en `target/site/jacoco/index.html`. Última medición: **85 pruebas, 0 fallos; 95.72 % de instrucciones,
96.17 % de líneas y 72.97 % de ramas**.

| Suite | Pruebas | Qué cubre |
|---|---|---|
| `CajaNegraDerivacionTest` (CN01–CN14) | 14 | Particiones y valores límite de CU03 sobre la API |
| `CajaBlancaCoberturaTest` (CB01–CB10), `CajaBlancaCaminosBaseTest` (CB11–CB13) | 13 | Ramas de State/Strategy/Observer y caminos base de `procesarConReintentos` (V(G) = 6) |
| `SeguridadApiV2Test` (SEG01–SEG16) | 16 | Sesión, bloqueo por intentos, RBAC, 409 por versión, DTOs, cabeceras, ProblemDetail, actuator |
| `ConcurrenciaDerivacionTest` | 2 | 50 derivaciones simultáneas con proveídos únicos; dos usuarios sobre el mismo expediente (200 + 409) |
| `RendimientoDerivacionTest` (REN01–REN02) | 2 | RNF06: derivación con aviso entregado en ≤ 3 s, sin carga y con 50 usuarios |
| `DerivacionContratoTest` (DER01–DER06) | 6 | 201 + `Location` + trazabilidad, polling, validación del proveído |
| `ExpedientesConsultaTest` (EXP01–EXP07) | 7 | Lista paginada, filtros, indicador de vencimiento, `derivable`, sin N+1 |
| `NotificacionesMiasTest`, `NotificacionesResilienciaTest`, `ResilienciaDerivacionTest` | 12 | Bandeja del usuario, backoff, reproceso de la cola, aislamiento de observadores |
| `CalendarioLaboralTest` (CAL01–CAL05), `DocumentacionApiTest` (DOC01–DOC02) | 7 | Feriados en días hábiles; OpenAPI solo en `dev` |
| `MensajesUsuarioTest` (MSG01–MSG03) | 3 | Mensajes de error, historial y bitácora sin referencias a requisitos ni clases de diseño |
| `FrontendEstaticoTest` (FE01–FE03) | 3 | El cliente web se sirve completo, sin URL externas, `innerHTML` ni scripts, estilos o manejadores en línea |

**Integración continua:** [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) ejecuta `mvn -B verify` con
Temurin 17 en cada pull request y publica el reporte JaCoCo como artefacto.

**Windows (Git Bash):** si hay varios JDK instalados, fije Java 17 antes de compilar:

```bash
export JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot'
export PATH="/c/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot/bin:$PATH"
```
