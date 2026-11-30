# AGENTS.md — Guía de Auditoría y Revisión para Agentes del Grupo 3

Este repositorio está organizado para que cualquier integrante del **Grupo 3** y su agente de IA puedan auditar, contrastar contra la rúbrica oficial y verificar la trazabilidad 1:1 del proyecto **Caso A (OTIGD – JNJ)**.

---

## 1. Dónde leer primero (evitar parsear binarios innecesariamente)
1. **Reglas y rúbricas oficiales:** `00-base-oficial/Guia_Proyecto_Integrador_DSI.pdf` (Sección 5 y Sección 6) y `00-base-oficial/Plantilla_Informe_Final_DSI.pdf`.
2. **Base histórica extraída:** `00-base-oficial/texto-referencia/Entregable_1_referencia.md` y `Entregable_2_referencia.md` (los `.docx` originales están intactos en `00-base-oficial/`).
3. **Avance S15 en texto plano:** `03-hito-s15-exposicion/Entregable_S15_Avance_U3_U4_Grupo3.md` y `03-hito-s15-exposicion/Guion_Exposicion_S15_30min_Grupo3.md`.
4. **Informe Final S16 en texto plano:** `04-hito-s16-informe-final/Informe_Final_DSI_Grupo3_CasoA.md`.
5. **Índice completo de diagramas:** `01-diagramas/INDICE_FIGURAS.md`.

---

## 2. Lista de Chequeo contra la Rúbrica Oficial (Guía, Sección 5)

| Rúbrica | Qué verificar en este repo | Evidencia exacta |
|---|---|---|
| **5.1 Unidad I** | Datos concretos OTIGD–JNJ, RF01–RF11 y RNF01–RNF11 (ISO 25010), exclusiones claras, BPMN AS-IS + TO-BE | `01-diagramas/png/01_*` y `02_*`, `04-hito-s16-informe-final/` Sec. 2–3 |
| **5.2 Unidad II** | Casos de Uso (`CU11 Autenticar usuario`), Dominio depurado (`0..*`, `Equipo`), Vistas 4+1 (ISO 42010), tácticas SEI/ADD, Clases de diseño y Estados | `01-diagramas/png/03_*` a `10_*`, `04-hito-s16-informe-final/` Sec. 3.3–4.4 |
| **5.3 Unidad III** | Problemas reales del proyecto, **State + Strategy + Observer**, justificación GRASP/SOLID vs. sin patrón, **Refactoring Antes/Después** | `01-diagramas/png/11_*` a `14_*`, `03-hito-s15-exposicion/` Sec. 2 |
| **5.4 Unidad IV** | Arq. web trazada a RNF, Secuencia `CU03` con `alt`/`opt`/`loop`, Componentes UML 2.5.1, prototipo `CU03` sin sobre-alcance, Caja Negra (`CN01–CN14`), Caja Blanca (`CB01–CB13`, con grafo de flujo y V(G)) + JaCoCo + 2 defectos resueltos | `01-diagramas/png/15_*` a `17_*`, `01-diagramas/capturas-prototipo/`, `02-prototipo-sgd-otigd/` |

---

## 3. Comandos de Verificación Local
```bash
# Ejecutar todas las pruebas (Caja Negra + Caja Blanca) y regenerar cobertura JaCoCo:
cd 02-prototipo-sgd-otigd
mvn clean test jacoco:report

# Levantar el prototipo vertical en http://localhost:8080:
mvn spring-boot:run
```

## 4. Restricciones Estrictas a Vigilar en Toda Revisión
- **Prohibición de sobre-alcance (Guía Sec. 6):** El prototipo implementa **solo** `CU03` (+ soporte indispensable `CU04` y `CU11`). No agregar CRUDs ajenos ni integraciones reales con PIDE / MESA DIGITAL PERÚ / CASILLA ÚNICA PERÚ / SGD PERÚ (deben permanecer como stubs en `PlataformasEstadoStub.java`).
- **Trazabilidad 1:1:** Todo nombre de clase en `01-diagramas/png/09_clases_diseno_v2.png` debe existir exactamente con el mismo nombre en `02-prototipo-sgd-otigd/src/main/java/pe/gob/jnj/otigd/sgd/`.
- **Pendiente manual para entrega S16:** Reemplazar `[Código]` por los códigos universitarios reales de los 6 integrantes en la tabla de portada de `04-hito-s16-informe-final/Informe_Final_DSI_Grupo3_CasoA.docx`.
