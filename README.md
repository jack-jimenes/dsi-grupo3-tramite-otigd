# Proyecto Integrador DSI — Grupo 3 (Caso A: OTIGD – Junta Nacional de Justicia)

**Curso:** Diseño de Sistemas de Información (UNMSM – FISI, Plan 2018, Ciclo VI, Semestre 2026-2)  
**Docente:** Andrade Mogollón, Teodoro  
**Metodología:** Agile Unified Process (AUP) · **Estándares:** UML 2.5.1, BPMN 2.0, ISO/IEC/IEEE 42010:2011, ISO/IEC 25010:2011, APA 7.ª ed.  
**Escenario:** Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia (JNJ) *(escenario académico simulado con datos ficticios)*.

---

## Mapa del Repositorio

| Carpeta | Contenido | Propósito |
|---|---|---|
| [`00-base-oficial/`](00-base-oficial/) | Guía, Plantilla oficial, Entregable 1 y Entregable 2 originales + extractos `.md` en `texto-referencia/` | Base oficial sin alteraciones y referencia rápida en texto plano. |
| [`01-diagramas/`](01-diagramas/) | 17 diagramas vectoriales (`svg/`), PNGs (`png/`), índice (`INDICE_FIGURAS.md`) y capturas reales (`capturas-prototipo/`) | Modelos BPMN 2.0 (AS-IS/TO-BE) y UML 2.5.1 corregidos y nuevos (U-III y U-IV). |
| [`02-prototipo-sgd-otigd/`](02-prototipo-sgd-otigd/) | Código Java 17 / Spring Boot 3.4, Docker Compose, UI HTML5/JS/Tailwind y 27 pruebas JUnit 5 + JaCoCo | *Vertical slice* estricto de `CU03: Derivar expediente` (+ `CU04` y `CU11`). |
| [`03-hito-s15-exposicion/`](03-hito-s15-exposicion/) | `Entregable_S15_Avance_U3_U4_Grupo3.docx` (+ `.md`), `Presentacion_S15_Grupo3_CasoA.pptx` y `Guion_Exposicion_S15_30min_Grupo3.md` | **Hito A (Semana 15):** Avance obligatorio hasta S14 + sustentación ≤ 30 min. |
| [`04-hito-s16-informe-final/`](04-hito-s16-informe-final/) | `Informe_Final_DSI_Grupo3_CasoA.docx` (+ `.md`) | **Hito B (Semana 16):** Consolidación final según `Plantilla_Informe_Final_DSI.pdf`. |

---

## Ejecución Rápida del Prototipo Vertical (`CU03`)

### Opción 1 — Ejecución local en 1 comando (H2 en memoria, cero configuración)
Requisitos: Java 17+ y Maven 3.9+.
```bash
cd 02-prototipo-sgd-otigd
mvn spring-boot:run
```
Abrir en el navegador: **`http://localhost:8080`**

### Opción 2 — Despliegue con Docker Compose (PostgreSQL 15 + API)
```bash
cd 02-prototipo-sgd-otigd
mvn clean package -DskipTests
docker compose up --build
```

### Pruebas (Caja Negra + Caja Blanca) y Cobertura JaCoCo
```bash
cd 02-prototipo-sgd-otigd
mvn clean test jacoco:report
```
- **Resultado verificado:** `27/27` pruebas aprobadas (`14` Caja Negra `CN01–CN14` + `13` Caja Blanca `CB01–CB13`).
- **Cobertura medida (JaCoCo 0.8.13):** `84.76 %` instrucciones (`4187/4940`), `87.84 %` líneas (`1069/1217`), `65.94 %` ramas (`151/229`), `100 %` en `dominio.eventos` y `configuracion`, `94.7 %` en `dominio.estado`.
- Reporte HTML: `02-prototipo-sgd-otigd/target/site/jacoco/index.html`.

---

## Trazabilidad Rápida Diseño ↔ Código (Patrones GoF)

| Patrón | Problema real que resuelve | Clases en `pe.gob.jnj.otigd.sgd.*` |
|---|---|---|
| **State** | Bloqueo de derivación en `Observado` y `Resuelto` (RF08) | `dominio.estado.IEstadoExpediente`, `EstadoRegistrado`, `EstadoEnTramite`, `EstadoObservado`, `EstadoResuelto` |
| **Strategy** | Plazos configurables por prioridad o tipo técnico (RF06, RNF11) | `dominio.reglas.IReglaDerivacion`, `ReglaPorPrioridad`, `ReglaPorTipo`, `SelectorEstrategiaDerivacion` |
| **Observer** | Notificación asíncrona (CU04) y bitácora inmutable (RNF02) desacopladas | `dominio.eventos.ISujetoDerivacion`, `PublicadorEventosDerivacion`, `IObservadorDerivacion`, `BitacoraAuditoriaObserver`, `NotificadorBandejaObserver` |

---

## Integrantes — Grupo 3
- Arias Mandarachi, Bastian
- Carrasco Farroñan, Wilson Oswaldo
- Jimenes Trujillo, Jack Bryan
- Peña Torres, Adan Imanol
- Quispe Mejía, Ricardo Antonio
- Yucra Tintaya, Anthony Josue

> Nota para Semana 16: antes de entregar `Informe_Final_DSI_Grupo3_CasoA.docx`, completar los códigos universitarios `[Código]` de cada integrante en la tabla de portada.
