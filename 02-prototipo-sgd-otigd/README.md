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

Para tener además la consola H2 en `/h2-console`:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo,dev
```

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

El contrato REST v2 (endpoints, ejemplos JSON y formato de errores `ProblemDetail`) está en [`docs/API_V2.md`](docs/API_V2.md).
Toda la API exige la cabecera `X-Session-Token` salvo `POST /api/auth/login`.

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
