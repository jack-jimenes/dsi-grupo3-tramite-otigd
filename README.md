# SGD-OTIGD — Prototipo Vertical (`CU03: Derivar expediente`)

Prototipo funcional del **Sistema de Gestión de Trámite Documentario (SGD-OTIGD)** para la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia (JNJ) *(escenario académico simulado con datos ficticios)* — Grupo 3, Diseño de Sistemas de Información (UNMSM – FISI, 2026-2).

> **Alcance del prototipo:** Implementa el *vertical slice* completo de `CU03: Derivar expediente` junto con el soporte indispensable de `CU04: Notificar al destinatario` y `CU11: Autenticar usuario` (sesión con expiración por inactividad y control de acceso RBAC). Las integraciones externas con plataformas del Estado (`PIDE`, `MESA DIGITAL PERÚ`, `CASILLA ÚNICA PERÚ`, `SGD PERÚ`) operan mediante *stubs* simulados en `PlataformasEstadoStub.java`.

---

## Estructura del Repositorio

| Ruta | Contenido |
|---|---|
| [`02-prototipo-sgd-otigd/`](02-prototipo-sgd-otigd/) | Aplicación Spring Boot 3.4 (Java 17), cliente web HTML5/JS/Tailwind CSS, Docker Compose y suite JUnit 5 + JaCoCo. |
| [`02-prototipo-sgd-otigd/docs/API_V2.md`](02-prototipo-sgd-otigd/docs/API_V2.md) | Contrato REST v2, cabeceras de sesión/concurrencia (`X-Session-Token`, `ETag`/`If-Match`) y errores RFC 9457 (`ProblemDetail`). |
| [`02-prototipo-sgd-otigd/docs/FRONTEND.md`](02-prototipo-sgd-otigd/docs/FRONTEND.md) | Arquitectura del cliente web ligero, módulos ES, accesibilidad y compilación offline de Tailwind CSS. |
| [`.github/workflows/ci.yml`](.github/workflows/ci.yml) | Integración continua con `mvn -B verify` sobre JDK 17 (Temurin) y publicación de reporte JaCoCo. |

---

## Ejecución Rápida

### Opción 1 — Local con H2 en memoria (cero configuración)
Requisitos: **Java 17** (Temurin 17 recomendado, rango `[17,22)`) y **Maven 3.9+**.

```bash
cd 02-prototipo-sgd-otigd
mvn spring-boot:run
```

Abrir en el navegador: **`http://localhost:8080`**

### Opción 2 — Docker Compose (PostgreSQL 15 + API)
```bash
cd 02-prototipo-sgd-otigd
cp .env.example .env      # definir POSTGRES_PASSWORD
docker compose up --build
```

Para detalles de perfiles (`demo`, `dev`, `postgres`), usuarios de prueba y endpoints, ver [`02-prototipo-sgd-otigd/README.md`](02-prototipo-sgd-otigd/README.md).

---

## Pruebas y Cobertura (JUnit 5 + JaCoCo)

```bash
cd 02-prototipo-sgd-otigd
mvn clean verify
```

* **Suite verificada:** **85 pruebas** (`0` fallos, `0` errores, `0` omitidas), cubriendo Caja Negra (`CN01–CN14`), Caja Blanca (`CB01–CB13`), seguridad API v2 (`SEG01–SEG16`), concurrencia, rendimiento (`RNF06`), resiliencia de notificaciones, calendario laboral, contrato REST y frontend estático.
* **Cobertura JaCoCo 0.8.13:** **95.72 %** de instrucciones, **96.17 %** de líneas y **72.97 %** de ramas (`02-prototipo-sgd-otigd/target/site/jacoco/index.html`).

---

## Arquitectura y Patrones Implementados (`pe.gob.jnj.otigd.sgd.*`)

| Patrón GoF | Responsabilidad | Clases principales |
|---|---|---|
| **State** | Reglas de transición del ciclo de vida y bloqueo en `Observado` / `Resuelto` | `dominio.estado.IEstadoExpediente`, `EstadoRegistrado`, `EstadoEnTramite`, `EstadoObservado`, `EstadoResuelto` |
| **Strategy** | Plazos hábiles configurables por prioridad o tipo técnico | `dominio.reglas.IReglaDerivacion`, `ReglaPorPrioridad`, `ReglaPorTipo`, `SelectorEstrategiaDerivacion` |
| **Observer** | Despacho post-commit de notificaciones asíncronas (`CU04`) y auditoría | `dominio.eventos.ISujetoDerivacion`, `PublicadorEventosDerivacion`, `IObservadorDerivacion`, `BitacoraAuditoriaObserver`, `NotificadorBandejaObserver` |

---

## Integrantes — Grupo 3
* Arias Mandarachi, Bastian
* Carrasco Farroñan, Wilson Oswaldo
* Jimenes Trujillo, Jack Bryan
* Peña Torres, Adan Imanol
* Quispe Mejía, Ricardo Antonio
* Yucra Tintaya, Anthony Josue
