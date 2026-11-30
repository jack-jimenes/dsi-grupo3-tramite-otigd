# Cambios pendientes en el informe, el entregable S15, la presentación y el guion

Este archivo reúne los cambios de texto que hay que aplicar a mano en los documentos de entrega (`.docx`, `.pptx`
y sus espejos `.md`) para que coincidan con el prototipo. **Ningún documento de entrega se editó automáticamente.**
Cada entrada indica el documento, la ubicación, el texto actual y el texto propuesto.

> Estado: en construcción. La Fase 3 agrega RNF03 (TLS y SHA-256), RNF06 y RNF08 con evidencia, feriados, total de
> diagramas (C7), totales de pruebas y cobertura, defecto 3 y Tabla 9 de trazabilidad.

---

## 1. Acción de bitácora `DERIVAR_EXPEDIENTE` → `DERIVACION_EXITOSA`

**Motivo (hallazgo B6):** la bitácora distinguía mal el resultado de la derivación. Ahora el registro de la derivación
confirmada se escribe después del commit con la acción `DERIVACION_EXITOSA`, y una derivación que no se completa queda
como `DERIVACION_FALLIDA`. El nombre `DERIVAR_EXPEDIENTE` ya no existe en el código ni en las pruebas.

### 1.1 Guion de la exposición S15

- **Documento:** `03-hito-s15-exposicion/Guion_Exposicion_S15_30min_Grupo3.md`
- **Ubicación:** "Secuencia exacta de clics en vivo", Escenario 1, viñeta "Mostrar resultado" (línea 40).
- **Texto actual:**
  > **Mostrar resultado:** Estado cambia a `En trámite` (`State`), aparece la notificación `ENTREGADA` en la bandeja (`Observer` + `CU04`) y la entrada `DERIVAR_EXPEDIENTE` en la bitácora inalterable (`RNF02`).
- **Texto propuesto:**
  > **Mostrar resultado:** Estado cambia a `En trámite` (`State`), aparece la notificación `ENTREGADA` en la bandeja (`Observer` + `CU04`) y la entrada `DERIVACION_EXITOSA` en la bitácora inalterable (`RNF02`).

### 1.2 Capturas que muestran el nombre antiguo

La captura `01-diagramas/capturas-prototipo/02_derivacion_exitosa_observer_bitacora.png` muestra
`DERIVAR_EXPEDIENTE (EXP-2026-0001)` en el panel "Bitácora de Auditoría Inmutable". La misma imagen (verificado por
hash SHA-256) está incrustada en:

| Documento | Ubicación | Archivo interno |
|---|---|---|
| `04-hito-s16-informe-final/Informe_Final_DSI_Grupo3_CasoA.docx` | Figura 21, "Derivación exitosa de EXP-2026-0001 con notificación entregada y bitácora" | `word/media/image22.png` |
| `03-hito-s15-exposicion/Entregable_S15_Avance_U3_U4_Grupo3.docx` | Figura 9, "Evidencia de ejecución de CU03: derivación exitosa, bandeja Observer y bitácora RNF02" | `word/media/image10.png` |
| `03-hito-s15-exposicion/Presentacion_S15_Grupo3_CasoA.pptx` | Diapositiva 23, "Derivación aceptada, aviso en bandeja y registro en bitácora" | `ppt/media/image15.png` |

- **Cambio propuesto:** reemplazar la captura cuando exista el frontend nuevo (Prompt B, Figuras 20–22), tomándola
  después de una derivación real para que la bitácora muestre `DERIVACION_EXITOSA`. Los pies de figura no nombran la
  acción y pueden quedarse igual.

### 1.3 Tablas de pruebas de caja negra (fila CN01)

Las tablas no nombran la acción, pero la fila CN01 es la que verifica el registro de la derivación en la bitácora.
La prueba ahora comprueba la acción exacta (`DERIVACION_EXITOSA` con el destinatario en el detalle) y la respuesta es
HTTP 201 (contrato v2, hallazgo B17).

- **Informe final, Tabla 10 "Casos de prueba de Caja Negra (CN01–CN14)", fila CN01**
  - Texto actual:
    `| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 | HTTP 200, En trámite, notif ENTREGADA | HTTP 200, notif ENTREGADA, bitácora OK | Pasó |`
  - Texto propuesto:
    `| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 | HTTP 201, En trámite, notif ENTREGADA, bitácora DERIVACION_EXITOSA | HTTP 201, notif ENTREGADA, bitácora DERIVACION_EXITOSA | Pasó |`
- **Entregable S15, sección 5.2 "Casos de Prueba — Caja Negra (CN01–CN14)", fila CN01**
  - Texto actual:
    `| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 (límite sup.) | HTTP 200, En trámite, ReglaPorPrioridad, notif ENTREGADA | HTTP 200, notif ENTREGADA, bitácora registrada | Pasó |`
  - Texto propuesto:
    `| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 (límite sup.) | HTTP 201, En trámite, ReglaPorPrioridad, notif ENTREGADA | HTTP 201, notif ENTREGADA, bitácora DERIVACION_EXITOSA | Pasó |`

### 1.4 Otros cambios de la Fase 2 en las mismas tablas

Aplican a la Tabla 10 del informe y a la sección 5.2 del entregable S15:

| Caso | Antes | Ahora | Motivo |
|---|---|---|---|
| CN01–CN04, CN14 | HTTP 200 | HTTP 201 | `POST /derivar` crea el proveído y responde 201 con `Location` (B17). |
| CN05 (plazo = 3) | HTTP 400 `REGLA_DERIVACION` | HTTP 400 `VALIDACION_CAMPOS` | El proveído valida `plazoDias` entre 0 y 2 antes de llegar a la estrategia (B16). |
| CN06 (plazo = -1) | HTTP 400 `REGLA_DERIVACION` | HTTP 400 `VALIDACION_CAMPOS` | Ídem. La rama de plazo negativo de la regla sigue cubierta por CB04. |

El resto de la Tabla 10 (CN07–CN13) no cambia. Los totales de pruebas y de cobertura se actualizan en la Fase 3.
