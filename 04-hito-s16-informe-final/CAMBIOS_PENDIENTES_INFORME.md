# Cambios pendientes en el informe, el entregable S15, la presentación y el guion

Este archivo reúne los cambios de texto que hay que aplicar a mano en los documentos de entrega (`.docx`, `.pptx`
y sus espejos `.md`) para que coincidan con el prototipo. **Ningún documento de entrega se editó automáticamente.**
Cada entrada indica el documento, la ubicación, el texto actual y el texto propuesto.

Las citas de "texto actual" provienen de `Informe_Final_DSI_Grupo3_CasoA.md` y se verificaron contra el `.docx`
(ver la sección 10). Las cifras salen de ejecuciones reales registradas en `02-prototipo-sgd-otigd/evidencias/`.
Los cambios de la presentación y del guion de S15 están en `03-hito-s15-exposicion/CAMBIOS_PENDIENTES_EXPOSICION.md`.
Los cambios del frontend (Tailwind, Figuras 20–22) los agrega el trabajo del frontend en este mismo archivo.

| Sección | Tema | Hallazgo |
|---|---|---|
| 1 | Acción de bitácora `DERIVAR_EXPEDIENTE` → `DERIVACION_EXITOSA` | B6 |
| 2 | RNF03: TLS fuera del alcance del prototipo y SHA-256 real | C1 |
| 3 | RNF06 y RNF08 con evidencia medida | C2, T1 |
| 4 | Días hábiles con feriados | C5, B11 |
| 5 | Total de diagramas | C7 |
| 6 | Totales de pruebas y cobertura | T1–T3 |
| 7 | Defecto 3 (concurrencia) | B3, B4, T1 |
| 8 | Tabla 9 de trazabilidad con las clases nuevas | Trazabilidad 1:1 |
| 9 | Despliegue y comandos del anexo | B18–B20 |
| 10 | Verificación de las citas contra el `.docx` | — |
| 11 | Textos del prototipo sin referencias a requisitos ni clases de diseño | F9 |
| 12 | Frontend: tecnología, Figuras 20–22, interfaz y modo demostración | C8, C9, F2–F13 |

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

El resto de la Tabla 10 (CN07–CN13) no cambia. Los totales de pruebas y de cobertura están en la sección 6.

---

## 2. RNF03: TLS fuera del alcance del prototipo y SHA-256 real (C1)

**Motivo:** el prototipo sirve HTTP en el puerto 8080 y no implementa TLS. La verificación SHA-256 sí es real ahora:
`DocumentoAdjunto` calcula el hash con `MessageDigest` sobre el contenido del adjunto y lo compara en tiempo constante
(CB08 usa el vector de prueba `SHA-256("abc")`; el detalle del expediente informa `integridadVerificada`).

### 2.1 Tabla 2 (requisitos), fila RNF03

El requisito describe el sistema completo y puede mantenerse. Si se prefiere dejar explícito el alcance:

- Texto actual: `| RNF03 | Cifrar comunicaciones en tránsito (TLS 1.3) y verificar integridad de adjuntos (SHA-256). | Seguridad (integridad) | Must Have |`
- Texto propuesto: `| RNF03 | Cifrar comunicaciones en tránsito (TLS 1.3, en el despliegue) y verificar integridad de adjuntos (SHA-256). | Seguridad (integridad) | Must Have |`

### 2.2 Tabla 6 (tácticas por RNF, sección 4.1), fila RNF03

- Texto actual: `| RNF03 Integridad | Cifrar datos en tránsito | Canal HTTPS TLS 1.3 (puerto 443) y hash SHA-256 en adjuntos. | Física |`
- Texto propuesto: `| RNF03 Integridad | Cifrar datos en tránsito y verificar integridad | Diseñado para desplegarse tras un proxy inverso con TLS 1.3 (puerto 443); el cifrado en tránsito queda fuera del alcance del prototipo, que sirve HTTP en 8080. Hash SHA-256 de adjuntos calculado y verificado con MessageDigest. | Física / Lógica |`

### 2.3 Sección 5.2 (prototipo), oración nueva al final del primer párrafo

- Texto propuesto (agregar):
  > El prototipo no implementa TLS: está diseñado para desplegarse detrás de un proxy inverso que termine TLS 1.3, lo que queda fuera de su alcance. La integridad de los adjuntos sí se verifica: cada adjunto guarda su hash SHA-256 y el sistema lo recalcula sobre el contenido al consultarlo.

---

## 3. RNF06 y RNF08 con evidencia medida (C2, T1)

**Evidencia:** `02-prototipo-sgd-otigd/evidencias/rendimiento_rnf06.txt` (RendimientoDerivacionTest, 4 corridas) y
`evidencias/defecto3_concurrencia.txt` / ConcurrenciaDerivacionTest. La medición es de punta a punta: desde el
`POST /derivar` hasta que la notificación figura `ENTREGADA`.

| Escenario | Peor caso en 4 corridas | Promedio por corrida | Criterio RNF06 |
|---|---|---|---|
| Sin carga (5 derivaciones seguidas) | 285 ms | 61–111 ms | ≤ 3000 ms: cumple |
| 50 usuarios simultáneos | 1472 ms | 1017–1417 ms | ≤ 3000 ms: cumple |

**Lo que no queda demostrado:** la parte de RNF08 "sin degradación mayor al 20 %". El promedio con 50 simultáneos es
unas 10 a 20 veces el promedio sin carga, porque el contador de proveídos serializa las derivaciones (a propósito, para
que los números sean únicos), el pool de conexiones es de 10 y los 50 clientes de la prueba corren en la misma máquina
que el servidor. Medir la degradación exige una prueba de carga de red (JMeter o Gatling) contra el servidor
desplegado, que no forma parte del prototipo. La redacción propuesta lo dice así.

### 3.1 Tabla 6 (tácticas por RNF, sección 4.1), fila RNF06–08

- Texto actual: `| RNF06–08 Desempeño | Asincronía y Thread Pool | Publicación de evento hacia ThreadPoolExecutor (10–50 hilos) + cola de reintentos. | Procesos / Lógica |`
- Texto propuesto: `| RNF06–08 Desempeño | Asincronía, Thread Pool y control de concurrencia | Notificación despachada después del commit hacia ThreadPoolExecutor (10–50 hilos, CallerRunsPolicy) con reintentos y backoff; número de proveído con contador bloqueado (PESSIMISTIC_WRITE) y bloqueo optimista (@Version, HTTP 409). | Procesos / Lógica |`

### 3.2 Sección 5.1 (arquitectura web), párrafo de la Figura 19

- Texto actual (fragmento): `RNF06 (despacho asíncrono < 3 s), RNF08 (pool de hasta 50 hilos concurrentes)`
- Texto propuesto (fragmento): `RNF06 (despacho asíncrono; medido en ≤ 1,5 s de punta a punta con 50 usuarios simultáneos), RNF08 (pool de hasta 50 hilos y control de concurrencia que garantiza números de proveído únicos y responde 409 ante escrituras simultáneas)`

### 3.3 Sección 6.4 (resultados), párrafo nuevo

- Texto propuesto (agregar después del párrafo del defecto 3, sección 7):
  > Para RNF06 se midió el tiempo de punta a punta de la derivación, desde la solicitud hasta que la notificación figura como entregada (RendimientoDerivacionTest, con Awaitility). Sin carga, el peor caso fue 285 ms; con 50 usuarios simultáneos, 1472 ms, en ambos casos por debajo de 3 s. Las 50 derivaciones simultáneas terminaron sin errores y con números de proveído únicos (RNF08). La condición de RNF08 de no superar 20 % de degradación no se pudo verificar en un entorno de pruebas en proceso: el tiempo promedio aumenta porque la numeración atómica serializa las derivaciones, y su medición requiere una prueba de carga sobre el servidor desplegado.

---

## 4. Días hábiles con feriados (C5, B11)

**Motivo:** antes solo se saltaban sábados y domingos. Ahora `CalendarioLaboral` excluye también los feriados
nacionales configurados en `sgd.calendario.feriados` (16 por año para 2026 y 2027, según el D. Leg. 713 y sus
modificatorias; incluye Jueves y Viernes Santo, 7 de junio, 23 de julio, 6 de agosto y 9 de diciembre). Los días no
laborables que el Ejecutivo decrete para el sector público no se incluyen: se agregan en la configuración.

### 4.1 Tabla 11, fila CB03

- Texto actual: `| CB03 | ReglaPorPrioridad / ReglaPorTipo | Selección, tope Seguridad TI y días hábiles sin sáb/dom | Pasó |`
- Texto propuesto: `| CB03 | ReglaPorPrioridad / ReglaPorTipo | Selección, tope Seguridad TI y días hábiles sin sáb/dom (feriados en CAL01–CAL05) | Pasó |`

### 4.2 Sección 6.3, párrafo que comienza "Los casos CB01–CB13 cubren…"

- Texto actual (fragmento): `las estrategias ReglaPorPrioridad/ReglaPorTipo (incluyendo salto de fin de semana)`
- Texto propuesto (fragmento): `las estrategias ReglaPorPrioridad/ReglaPorTipo (incluyendo salto de fin de semana; el salto de feriados nacionales se verifica en CAL01–CAL05)`

### 4.3 Sección 5.2, oración nueva

- Texto propuesto (agregar):
  > Los plazos se cuentan en días hábiles: el calendario laboral excluye sábados, domingos y los feriados nacionales configurados para 2026 y 2027. Por ejemplo, un proveído URGENTE emitido el lunes 7 de diciembre de 2026 vence el jueves 10, porque el 8 y el 9 de diciembre son feriados.

---

## 5. Total de diagramas (C7)

**Motivo:** `01-diagramas/INDICE_FIGURAS.md` lista 18 figuras. Hay 17 en SVG y PNG, y la 18 (grafo de flujo de
`procesarConReintentos`) existe solo en PNG.

- **Sección 5.3, primer párrafo**
  - Texto actual (fragmento): `El código fuente completo, los scripts Docker y los 17 diagramas se encuentran publicados`
  - Texto propuesto (fragmento): `El código fuente completo, los scripts Docker y los 18 diagramas (17 en SVG y PNG, y el grafo de flujo de la Figura 18 en PNG) se encuentran publicados`

---

## 6. Totales de pruebas y cobertura (T1–T3)

**Medición:** `mvn -B clean verify` con Temurin 17 (`evidencias/cobertura_frontend.txt`, medición final de la rama del frontend). 85 pruebas, 0 fallos.

| Contador | Antes | Ahora |
|---|---|---|
| Pruebas | 27 (14 CN + 13 CB) | 85 (14 CN + 13 CB + 58 complementarias) |
| Instrucciones | 84.76 % (4187/4940) | 95.72 % (7763/8110) |
| Líneas | 87.84 % (1069/1217) | 96.17 % (1658/1724) |
| Ramas | 65.94 % (151/229) | 72.97 % (324/444) |

### 6.1 Resumen (párrafo 3)

- Texto actual (fragmento): `La suite de verificación (14 pruebas de Caja Negra y 13 de Caja Blanca medidas con JaCoCo 0.8.13) alcanzó 27/27 casos aprobados y 84.76 % de cobertura total de instrucciones tras corregir dos defectos reales en la bitácora de auditoría (rollback transaccional y pérdida del registro cuando la bandeja fallaba en todos los reintentos).`
- Texto propuesto (fragmento): `La suite de verificación (14 pruebas de Caja Negra, 13 de Caja Blanca y 58 complementarias de seguridad, concurrencia, rendimiento y contrato REST, medidas con JaCoCo 0.8.13) alcanzó 85/85 casos aprobados y 95.72 % de cobertura total de instrucciones tras corregir tres defectos reales: el rollback transaccional de la bitácora, la pérdida del registro cuando la bandeja fallaba en todos los reintentos y el agotamiento del pool de conexiones con derivaciones simultáneas.`

### 6.2 Figura de JaCoCo (sección 6.3), nota

- Texto actual: `Nota. Elaboración propia. Cobertura total: 84.76 % instrucciones (4187/4940), 87.84 % líneas (1069/1217) y 65.94 % ramas (151/229).`
- Texto propuesto: `Nota. Elaboración propia. Cobertura total: 95.72 % instrucciones (7763/8110), 96.17 % líneas (1658/1724) y 72.97 % ramas (324/444), con 85 pruebas.`
- La captura `01-diagramas/capturas-prototipo/04_reporte_jacoco_cobertura.png` debe reemplazarse por una del reporte nuevo (`target/site/jacoco/index.html`).

### 6.3 Tabla nueva después de la Tabla 11: pruebas complementarias

- Texto propuesto (Tabla 12, "Pruebas complementarias de seguridad, concurrencia, rendimiento y contrato REST"):

| Suite | Pruebas | Qué verifica |
|---|---|---|
| SeguridadApiV2Test (SEG01–SEG16) | 16 | 401 sin sesión, bloqueo 423 tras 5 intentos, RBAC de bitácora, 409 por versión, DTOs, cabeceras de seguridad, errores ProblemDetail, actuator |
| ConcurrenciaDerivacionTest | 2 | 50 derivaciones simultáneas con proveídos únicos; dos usuarios sobre el mismo expediente: uno gana y otro recibe 409 |
| RendimientoDerivacionTest (REN01–REN02) | 2 | RNF06 ≤ 3 s sin carga y con 50 usuarios simultáneos |
| DerivacionContratoTest (DER01–DER06) | 6 | 201 + Location + trazabilidad, polling de la notificación, validación del proveído |
| ExpedientesConsultaTest (EXP01–EXP07) | 7 | Lista paginada, filtros, indicador de vencimiento, derivable, sin N+1 |
| NotificacionesMiasTest (MIA01–MIA03) | 3 | Bandeja del usuario y del equipo, marcado de leída, 403 a notificaciones ajenas |
| NotificacionesResilienciaTest (NOT01–NOT06) | 6 | Backoff exponencial, reproceso acotado de la cola, pool con CallerRunsPolicy |
| ResilienciaDerivacionTest (RES01–RES03) | 3 | Aislamiento de fallos entre observadores y auditoría de fallos |
| CalendarioLaboralTest (CAL01–CAL05) | 5 | Días hábiles con feriados |
| DocumentacionApiTest (DOC01–DOC02) | 2 | OpenAPI solo en el perfil dev |
| MensajesUsuarioTest (MSG01–MSG03) | 3 | Mensajes de error, historial y bitácora sin referencias a requisitos ni clases de diseño |
| FrontendEstaticoTest (FE01–FE03) | 3 | El cliente web se sirve completo, sin recursos externos ni HTML, scripts o estilos en línea |

### 6.4 Sección 6.4, última oración del párrafo del segundo defecto

- Texto actual (fragmento): `y la suite completa (14 casos de Caja Negra y 13 de Caja Blanca) alcanzó 27/27 casos aprobados, sin fallos ni omisiones.`
- Texto propuesto (fragmento): `y la suite de ese momento (14 casos de Caja Negra y 13 de Caja Blanca) alcanzó 27/27 casos aprobados, sin fallos ni omisiones.`

### 6.5 Conclusiones, OE4

- Texto actual: `Sobre OE4 (Pruebas): La verificación automatizada de 27 casos (14 de Caja Negra y 13 de Caja Blanca) con JaCoCo alcanzó 84.76 % de cobertura de instrucciones, permitió detectar y corregir dos defectos reales en la auditoría (el rollback transaccional en BitacoraAuditoria y la pérdida del registro cuando la bandeja fallaba en todos los reintentos) y validó la resiliencia ante fallos del canal de notificaciones (flujo 7a).`
- Texto propuesto: `Sobre OE4 (Pruebas): La verificación automatizada de 85 casos (14 de Caja Negra, 13 de Caja Blanca y 58 complementarias) con JaCoCo alcanzó 95.72 % de cobertura de instrucciones, permitió detectar y corregir tres defectos reales (el rollback transaccional en BitacoraAuditoria, la pérdida del registro cuando la bandeja fallaba en todos los reintentos y el agotamiento del pool de conexiones con derivaciones simultáneas), validó la resiliencia ante fallos del canal de notificaciones (flujo 7a) y midió RNF06 por debajo de 3 s con 50 usuarios simultáneos.`

---

## 7. Defecto 3: concurrencia en la derivación (B3, B4)

**Evidencia:** `02-prototipo-sgd-otigd/evidencias/defecto3_concurrencia.txt`, generado con ConcurrenciaDerivacionTest
contra el código original (commit `d7c14` de `main`). En el commit de evidencia la prueba se reproduce con
`mvn test -Dtest=ConcurrenciaDerivacionTest -Dsgd.reproducir.defecto3=true`.

### 7.1 Sección 6.4, párrafo nuevo después del segundo defecto

- Texto propuesto (agregar):
  > Un tercer defecto apareció al escribir la prueba de concurrencia exigida por RNF08 (ConcurrenciaDerivacionTest), que se ejecutó primero contra el código original. Con 50 derivaciones simultáneas, ninguna terminó: cada derivación mantenía abierta su conexión mientras la bitácora pedía una segunda conexión (REQUIRES_NEW) y el pool de HikariCP, de 10 conexiones, quedó bloqueado hasta agotar el tiempo de espera de 30 s. Además, dos usuarios que derivaban el mismo expediente a la vez obtenían un error HTTP 500 en lugar de un conflicto controlado, y el número de proveído se calculaba como el total de derivaciones más uno, sin restricción de unicidad. Se corrigió notificando a los observadores después del commit, numerando con un contador anual bloqueado (PESSIMISTIC_WRITE) y restricción UNIQUE, y agregando bloqueo optimista (@Version) con respuesta 409. Con la corrección, las 50 derivaciones simultáneas terminan con números únicos y el caso de los dos usuarios responde exactamente un éxito y un 409, de forma estable en 5 de 5 ejecuciones.

---

## 8. Tabla 9: trazabilidad con las clases nuevas

Las filas existentes se mantienen. Se agregan:

| Elemento de diseño | Archivo fuente en 02-prototipo-sgd-otigd | Responsabilidad |
|---|---|---|
| InterceptorSesion | presentacion/InterceptorSesion.java | Sesión obligatoria en /api/** (CU11, RNF01) |
| GlobalExceptionHandler, DerivacionResponseDTO | presentacion/GlobalExceptionHandler.java, DerivacionResponseDTO.java | Errores ProblemDetail (RFC 9457) y respuesta 201 con trazabilidad |
| UsuarioBloqueadoException, ExpedienteModificadoException | aplicacion/UsuarioBloqueadoException.java, ExpedienteModificadoException.java | Bloqueo por intentos (423) y conflicto de versión (409) |
| CalendarioLaboral | dominio/reglas/CalendarioLaboral.java | Días hábiles con feriados (RF06) |
| IndicadorVencimiento | dominio/modelo/IndicadorVencimiento.java | Semáforo de plazo de la bandeja |
| Pagina, ResumenExpediente | dominio/puertos/Pagina.java, ResumenExpediente.java | Consultas paginadas y proyección de la lista (RNF07) |
| ContadorProveidoEntity, ContadorProveidoJpaRepository | infraestructura/persistencia/ContadorProveido*.java | Numeración atómica del proveído (RNF08) |

Cambios en filas existentes: `IEstadoExpediente` agrega el parámetro `momento` y `motivoNoDerivable()`;
`IReglaDerivacion` agrega `getCalendarioLaboral()`; `IExpedienteRepository`, `IBitacora` e `INotificador` agregan
métodos de consulta. El detalle completo, para actualizar los diagramas 05, 07, 09, 15, 16 y 17, está en
`02-prototipo-sgd-otigd/CAMBIOS_TRAZABILIDAD.md`.

---

## 9. Despliegue y comandos del anexo (B18–B20)

### 9.1 Anexo A (comandos de reproducción), despliegue en contenedores

- Texto actual (fragmento): `# 3. Despliegue en contenedores con PostgreSQL 15:mvn clean package -DskipTests && docker compose up --build`
- Texto propuesto (fragmento): `# 3. Despliegue en contenedores con PostgreSQL 15 (la imagen se compila sola; las claves van en .env):cp .env.example .env && docker compose up --build`

### 9.2 Sección 5.2, oración nueva

- Texto propuesto (agregar):
  > La imagen Docker se construye en dos etapas (compilación con Maven y ejecución con JRE 17 sin privilegios de administrador), expone solo /actuator/health para la verificación de salud y lee las credenciales de PostgreSQL desde variables de entorno. Un flujo de integración continua en GitHub Actions ejecuta mvn verify con Java 17 en cada pull request y publica el reporte de JaCoCo.

---

## 10. Verificación de las citas contra el `.docx`

Cada "texto actual" de este archivo se buscó en el texto del `.docx` correspondiente. El resultado de esa comprobación
se registra a continuación.

Resultado: 17 citas verificadas, 17 encontradas, 0 no encontradas. La comparación se hizo sobre el texto de los párrafos y las celdas del `.docx` (entidades XML decodificadas y espacios normalizados) y, para el guion, sobre el `.md`.

| Resultado | Documento donde aparece | Cita (inicio) |
|---|---|---|
| Encontrada | Informe .docx | \| CN01 \| EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 \| … |
| Encontrada | Entregable S15 .docx | \| CN01 \| EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 (lí… |
| Encontrada | Informe .docx | \| RNF03 \| Cifrar comunicaciones en tránsito (TLS 1.3) y verificar integridad d… |
| Encontrada | Informe .docx | \| RNF03 Integridad \| Cifrar datos en tránsito \| Canal HTTPS TLS 1.3 (puerto 4… |
| Encontrada | Informe .docx | \| RNF06–08 Desempeño \| Asincronía y Thread Pool \| Publicación de evento hacia… |
| Encontrada | Informe .docx | RNF06 (despacho asíncrono < 3 s), RNF08 (pool de hasta 50 hilos concurrentes)… |
| Encontrada | Informe .docx | \| CB03 \| ReglaPorPrioridad / ReglaPorTipo \| Selección, tope Seguridad TI y dí… |
| Encontrada | Informe .docx | las estrategias ReglaPorPrioridad/ReglaPorTipo (incluyendo salto de fin de seman… |
| Encontrada | Informe .docx | El código fuente completo, los scripts Docker y los 17 diagramas se encuentran p… |
| Encontrada | Informe .docx | La suite de verificación (14 pruebas de Caja Negra y 13 de Caja Blanca medidas c… |
| Encontrada | Informe .docx | Nota. Elaboración propia. Cobertura total: 84.76 % instrucciones (4187/4940), 87… |
| Encontrada | Informe .docx, Entregable S15 .docx | y la suite completa (14 casos de Caja Negra y 13 de Caja Blanca) alcanzó 27/27 c… |
| Encontrada | Informe .docx | Sobre OE4 (Pruebas): La verificación automatizada de 27 casos (14 de Caja Negra … |
| Encontrada | Informe .docx | # 3. Despliegue en contenedores con PostgreSQL 15:mvn clean package -DskipTests … |
| Encontrada | Guion S15 .md | Mostrar resultado: Estado cambia a En trámite (State), aparece la notificación E… |
| Encontrada | Informe .docx | \| CN01 \| EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 \| … |
| Encontrada | Entregable S15 .docx | \| CN01 \| EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 (lí… |

---

## 11. Textos del prototipo sin referencias a requisitos ni clases de diseño (F9)

**Motivo (hallazgo F9):** algunos textos que ve el usuario citaban artefactos de diseño o códigos internos. Un operador de
Mesa de Partes no debe leer "RNF01" ni "ReglaPorTipo"; esas referencias quedan solo en el modo demostración, que es la
vista técnica para la exposición.

### 11.1 Backend (commit `29025`, cambio de texto, sin cambios de lógica)

| Archivo | Texto anterior | Texto nuevo | Dónde lo ve el usuario |
|---|---|---|---|
| `AuthService.java` (validación de sesión) | `Sesión cerrada por inactividad >= 15 min (RNF01)` | `Sesión cerrada por inactividad de 15 minutos` | Detalle de la bitácora |
| `AuthService.java` (purga programada) | `Sesión purgada por inactividad >= 15 min (RNF01)` | `Sesión purgada por inactividad de 15 minutos` | Detalle de la bitácora |
| `DatosSemillaInicializador.java` (EXP-2026-0003) | `Expediente registrado para evaluación de seguridad (ReglaPorTipo)` | `Expediente registrado para evaluación de seguridad de la información` | Hoja de ruta del expediente |
| `ReglaPorTipo.java` (error 400 `REGLA_DERIVACION`) | `…deben derivarse al equipo INFRA_SEG o a Jefatura OTIGD.` | `…deben derivarse al equipo de Infraestructura y Seguridad de la Información, a uno de sus integrantes o a Jefatura OTIGD.` | Mensaje de error al derivar |
| `NotificadorAsincrono.java` (2 excepciones internas) | `(simulación flujo 7a)` | `(fallo simulado)` | Registro del servidor |

- Se actualizó el ejemplo de `docs/API_V2.md` (sección 4.2) con el texto nuevo del historial.
- **Pruebas:** ninguna prueba existente verificaba esos textos, así que no se modificó ninguna. Se agregó
  `MensajesUsuarioTest` (MSG01–MSG03): el detalle exacto de la bitácora al cerrar y al purgar sesiones por inactividad,
  el historial sembrado de EXP-2026-0003 y el mensaje del rechazo por la regla de Seguridad de la Información. Suite:
  82 pruebas, 0 fallos.
- Los nombres `ReglaPorPrioridad`/`ReglaPorTipo` se siguen devolviendo en `trazabilidad.estrategiaAplicada`: ese campo
  alimenta el modo demostración, donde sí corresponde mostrar el patrón.

### 11.2 Frontend (commit `4059c`)

- Las prioridades se muestran con las etiquetas del catálogo (`GET /api/catalogos`): "Muy urgente (en el día)",
  "Urgente (hasta 1 día hábil)", "Normal (hasta 2 días hábiles)".
- En los textos que redacta el servidor (actuaciones de la hoja de ruta, detalle de la bitácora y mensaje de las
  notificaciones), los códigos `MUY_URGENTE`/`URGENTE`/`NORMAL` se reemplazan por esas etiquetas y las fechas ISO
  (`2026-12-02`) por el formato `es-PE` en hora de Lima (`2 dic. 2026`). El texto se sigue insertando como texto plano.
  Ejemplo de la hoja de ruta: `Derivado (PROV-2026-0002) hacia … con prioridad muy urgente (en el día) y plazo máximo 30 nov. 2026`.

### 11.3 Informe y exposición

- No hay texto del informe ni del guion que cite estos mensajes, así que no requieren cambios por este punto. Las
  referencias a RNF01 del informe son trazabilidad de diseño y se mantienen.
- Los totales de pruebas de la sección 6 se actualizan en la sección 12 (cambios del frontend), con la medición final.

---

## 12. Frontend: tecnología, Figuras 20–22, interfaz y modo demostración (C8, C9, F2–F13)

**Motivo:** el cliente web se rediseñó (rama `bastian/mejoras-frontend`). Ya no carga Tailwind desde el CDN, tiene
pantalla de inicio de sesión, usa lenguaje de negocio y la jerga técnica quedó en un modo demostración. La guía técnica
del cliente está en `02-prototipo-sgd-otigd/docs/FRONTEND.md`. Las citas de "texto actual" de esta sección se
verificaron contra el `.docx` (8 de 8 encontradas).

### 12.1 Tecnología del cliente (sección 5.1)

- **Ubicación:** sección 5.1, primer párrafo.
- **Texto actual (fragmento):** `Se adoptó una arquitectura web de cliente ligero (HTML5, JavaScript y Tailwind CSS) sobre servidor MVC/API REST en Spring Boot 3.4 con servicios asíncronos internos (Figura 19).`
- **Texto propuesto (fragmento):** `Se adoptó una arquitectura web de cliente ligero (HTML5, módulos JavaScript ES sin frameworks y Tailwind CSS compilado y servido por la propia aplicación, sin CDN ni recursos externos) sobre servidor MVC/API REST en Spring Boot 3.4 con servicios asíncronos internos (Figura 19). El cliente solo consume la API REST v2 y no contiene reglas de negocio: valida en tiempo real para guiar al usuario (RNF09), pero la autoridad sobre plazos, permisos y estados permanece en el servidor.`
- **Resumen (párrafo 3):** el fragmento `cliente web ligero HTML5/JS/Tailwind` sigue siendo correcto; si se quiere precisar, cambiarlo por `cliente web ligero HTML5/JS con Tailwind CSS compilado`.

### 12.2 Reemplazo de las Figuras 20, 21 y 22 (sección 5.3)

Las capturas nuevas están en `01-diagramas/capturas-prototipo/v2/` (1440 × 900 px; las de móvil, 720 × 1480 px).

| Figura | Título actual | Archivo nuevo | Título propuesto | Nota propuesta |
|---|---|---|---|---|
| 20 | `Prototipo vertical en ejecución: bandeja inicial de expedientes ficticios OTIGD` | `03_bandeja_y_detalle.png` | `Prototipo vertical en ejecución: bandeja de expedientes ficticios con búsqueda, filtros y detalle de EXP-2026-0001` | `Nota. Elaboración propia. Captura real en http://localhost:8080 con la sesión de Mesa de Partes.` |
| 21 | `Derivación exitosa de EXP-2026-0001 con notificación entregada y bitácora` | `07_proveido_emitido_entregado.png` | `Derivación exitosa de EXP-2026-0003: proveído PROV-2026-0002 emitido y notificación entregada` | `Nota. Elaboración propia. Captura real tras ejecutar CU03; el sello del proveído refleja el estado de la notificación (CU04).` |
| 22 | `Simulación del flujo de excepción 7a hacia Equipo INFRA_SEG con cola de 3 reintentos` | `14_flujo_7a_en_cola.png` | `Simulación del flujo de excepción 7a: derivación al equipo de Infraestructura y Seguridad con la notificación en cola tras 3 intentos` | `Nota. Elaboración propia. Captura real con fallo simulado del notificador; la derivación se conserva.` |

- Las notas actuales de la Figura 21 (`Nota. Elaboración propia. Captura real tras ejecutar CU03.`) y de la Figura 22
  (`Nota. Elaboración propia. Captura real con fallo simulado del notificador.`) se reemplazan por las de la tabla.
- Las capturas antiguas (`01-diagramas/capturas-prototipo/01_*.png` a `03_*.png`) quedan como histórico.

### 12.3 Descripción de la interfaz (sección 5.3, párrafo nuevo después de las Figuras 20–22)

- **Texto actual:** `Las Figuras 20, 21 y 22 muestran la interfaz operativa al inicio, tras una derivación exitosa y durante la simulación del flujo de excepción 7a.` (se mantiene).
- **Texto propuesto (párrafo nuevo):** `La interfaz parte de una pantalla de inicio de sesión (CU11) con bloqueo temporal tras cinco intentos fallidos y un contador de inactividad de 15 minutos que avisa dos minutos antes del cierre. La bandeja permite buscar por número o asunto y filtrar por estado, prioridad y vencimiento; cada expediente muestra su estado y su plazo con icono y texto, y el detalle reúne la hoja de ruta, los proveídos emitidos y los adjuntos con su integridad verificada. La derivación (CU03) se realiza en un panel de dos pasos: el formulario solo ofrece destinatarios y plazos permitidos por las reglas de prioridad y de tipo, y el segundo paso presenta el proveído tal como se emitirá. Tras emitirlo, el sello de recepción del proveído pasa de "Enviando…" a "Entregada" o "En cola de reintento" según el estado real de la notificación (CU04), que el destinatario consulta en "Mis notificaciones". La bitácora de auditoría solo está disponible para Jefatura OTIGD. El cliente cumple WCAG 2.2 AA (contraste, foco visible, navegación por teclado y estados no comunicados solo por color), funciona desde 360 px de ancho y nunca inserta datos del servidor como HTML, lo que impide la ejecución de código inyectado.`

### 12.4 Modo demostración (sección 5.3, párrafo nuevo y figura opcional)

- **Texto propuesto (párrafo nuevo):** `Para la sustentación, un modo demostración que se activa desde el pie de página abre un panel lateral de trazabilidad técnica, separado de la interfaz del operador. El panel muestra, con datos de la última derivación, la estrategia aplicada (Strategy), la transición de estado (State), los observadores ejecutados (Observer), el tiempo medido frente al límite de 3 s de RNF06, el estado de la notificación asíncrona y el de los stubs de las plataformas del Estado (RNF10). Para Jefatura OTIGD incluye además el interruptor que simula el fallo del notificador (flujo de excepción 7a). Así, la terminología de patrones y requisitos queda disponible para la evaluación sin aparecer en la interfaz de los usuarios.`
- **Figura nueva opcional (después de la Figura 22):** `13_modo_demostracion.png`, título `Modo demostración: trazabilidad de patrones, RNF06 y notificación de la última derivación`, nota `Nota. Elaboración propia. Captura real con la sesión de Jefatura OTIGD.` Si se agrega, hay que renumerar las figuras posteriores y el índice de figuras.

### 12.5 Capturas disponibles para el informe o un anexo

| Archivo | Pantalla o estado |
|---|---|
| `01_login.png` | Inicio de sesión con la lista de usuarios de demostración |
| `02_login_bloqueo.png` | Usuario bloqueado tras 5 intentos, con cuenta regresiva |
| `03_bandeja_y_detalle.png` | Bandeja con filtros y detalle de un expediente (Figura 20) |
| `04_derivar_validacion.png` | Panel de derivación con errores por campo |
| `05_derivar_datos.png` | Paso 1: datos del proveído; destinatarios restringidos para Seguridad de la Información |
| `06_proveido_revision.png` | Paso 2: revisión del proveído antes de emitirlo |
| `07_proveido_emitido_entregado.png` | Proveído emitido con el sello "Entregada" (Figura 21) |
| `08_hoja_de_ruta.png` | Hoja de ruta actualizada tras la derivación |
| `09_expediente_observado.png` | Expediente observado con la derivación bloqueada y su motivo |
| `10_bitacora_sin_permiso.png` | Bitácora solicitada por un rol sin permiso |
| `11_mis_notificaciones.png` | Notificación recibida por el destinatario (CU04) |
| `12_bitacora.png` | Bitácora de auditoría (Jefatura OTIGD) |
| `13_modo_demostracion.png` | Modo demostración con la trazabilidad de la última derivación |
| `14_flujo_7a_en_cola.png` | Flujo de excepción 7a: notificación en cola de reintento (Figura 22) |
| `15_sesion_por_expirar.png` | Aviso de inactividad a 2 minutos del cierre |
| `16_inyeccion_como_texto.png` | Un trámite con `<img src=x onerror=alert(1)>` se muestra como texto |
| `17_movil_login.png` a `20_movil_derivar.png` | Login, bandeja, detalle y derivación en 360 px |
