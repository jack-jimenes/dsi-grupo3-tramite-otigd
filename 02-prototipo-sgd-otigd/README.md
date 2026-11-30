# Prototipo Vertical — `CU03: Derivar expediente` (OTIGD – JNJ)

Prototipo funcional del **vertical slice** para el curso *Diseño de Sistemas de Información* (UNMSM – FISI, 2026-2, Grupo 3, Caso A).

> **Alcance estricto (Guía, Sección 6):** Implementa exclusivamente el caso de uso crítico `CU03: Derivar expediente` junto con `CU04: Notificar al destinatario` y `CU11: Autenticar usuario` (sesión de 15 min y RBAC), manteniendo las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ, SGD PERÚ) como stubs simulados.

## Requisitos

- Java 17 (Temurin 17 recomendado). Con JDK 25 falla Mockito inline en las pruebas.
- Maven 3.9 o superior. No se necesita Node ni conexión a internet para ejecutar.

## Ejecución rápida (H2 embebido, cero configuración)
```bash
cd 02-prototipo-sgd-otigd
mvn spring-boot:run
```
Luego abrir `http://localhost:8080`. Sin perfil explícito se activa el perfil `demo`, que habilita `POST /api/demo/simular-fallo`.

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
```bash
cd 02-prototipo-sgd-otigd
mvn clean package -DskipTests
docker compose up --build
```

## Pruebas (Caja Negra + Caja Blanca) y Cobertura JaCoCo
```bash
cd 02-prototipo-sgd-otigd
mvn clean test jacoco:report
```
Reporte HTML generado en `target/site/jacoco/index.html`.

Los cambios de clases y firmas respecto del diagrama de clases de diseño están en [`CAMBIOS_TRAZABILIDAD.md`](CAMBIOS_TRAZABILIDAD.md).
