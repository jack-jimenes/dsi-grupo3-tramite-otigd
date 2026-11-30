# Cambios pendientes en la presentación y el guion de la exposición

Cambios de texto para que `Presentacion_S15_Grupo3_CasoA.pptx` y `Guion_Exposicion_S15_30min_Grupo3.md` coincidan con
el prototipo actual. **Ninguno de esos archivos se editó.** Las cifras salen de ejecuciones reales registradas en
`02-prototipo-sgd-otigd/evidencias/` (cobertura en `cobertura_frontend.txt`, medición final, tiempos en `rendimiento_rnf06.txt`,
concurrencia en `defecto3_concurrencia.txt`). Los cambios del informe están en
`04-hito-s16-informe-final/CAMBIOS_PENDIENTES_INFORME.md`; los del frontend (pantalla de login, capturas) los agrega
el trabajo del frontend.

---

## 1. Presentación (`Presentacion_S15_Grupo3_CasoA.pptx`)

### Diapositiva 5 — RNF del TO-BE

| Elemento | Texto actual | Texto propuesto |
|---|---|---|
| RNF06 | Derivación y aviso asíncrono en menos de 3 s. | Derivación y aviso asíncrono en menos de 3 s (medido: ≤ 1,5 s con 50 usuarios simultáneos). |
| RNF08 | 50 usuarios concurrentes. | 50 usuarios concurrentes, con números de proveído únicos y 409 ante cambios simultáneos. |

### Diapositiva 9 — Tácticas por RNF

| Fila | Columna | Texto actual | Texto propuesto |
|---|---|---|---|
| RNF03 Integridad | Decisión adoptada | HTTPS TLS 1.3 y hash SHA-256 en adjuntos | TLS 1.3 en el proxy de despliegue (fuera del prototipo); SHA-256 de adjuntos calculado y verificado |
| RNF06 · RNF08 | Decisión adoptada | Notificador en ThreadPoolExecutor (10–50 hilos) | Notificador en ThreadPoolExecutor (10–50 hilos) después del commit; proveído con contador bloqueado y @Version (409) |

### Diapositiva 23 — Demo

La captura del flujo feliz muestra `DERIVAR_EXPEDIENTE` en la bitácora y la interfaz anterior (combo "Cambiar Rol").
Reemplazarla por una del frontend nuevo tomada después de una derivación real, donde la bitácora muestra
`DERIVACION_EXITOSA`. Detalle en la sección 1.2 de `CAMBIOS_PENDIENTES_INFORME.md`.

### Diapositiva 25 — Caja negra

| Fila | Texto actual (salida esperada) | Texto propuesto |
|---|---|---|
| CN01–CN02 | 200 · En trámite · aviso entregado | 201 · En trámite · aviso entregado |
| CN03–CN04 | 200 · aceptado por Strategy | 201 · aceptado por Strategy |
| CN05–CN07 | 400 REGLA_DERIVACION | Dividir en dos filas: **CN05–CN06** (NORMAL = 3 d, plazo = −1 d) → `400 VALIDACION_CAMPOS`; **CN07** (MUY_URGENTE = 1 d) → `400 REGLA_DERIVACION` |
| CN14 | 200 · derivación intacta · 3 intentos | 201 · derivación intacta · 3 intentos |

Motivo: `POST /derivar` crea el proveído y responde 201; el formulario valida `plazoDias` entre 0 y 2 antes de llegar a
la estrategia, que sigue rechazando `MUY_URGENTE` con 1 día.

### Diapositiva 27 — Caminos base

Sin cambios. `procesarConReintentos()` conserva sus 5 predicados y su V(G) = 6: la espera entre reintentos y la
limpieza de la cola se agregaron como llamadas secuenciales a métodos auxiliares.

### Diapositiva 28 — Resultados

| Elemento | Texto actual | Texto propuesto |
|---|---|---|
| Título | Resultados: 27 de 27 pruebas y dos defectos corregidos | Resultados: 85 de 85 pruebas y tres defectos corregidos |
| dominio.estado | 94.7 % · 78.9 % | 94.7 % · 79.0 % |
| dominio.reglas | 85.1 % · 63.8 % | 89.9 % · 71.0 % |
| dominio.eventos | 100 % · 100 % | 99.4 % · 83.3 % |
| infraestructura.notificaciones | 99.0 % · 100 % | 96.8 % · 89.3 % |
| infraestructura.persistencia | 96.9 % · 90.0 % | 97.2 % · 86.5 % |
| aplicacion | 77.7 % · 55.3 % | 94.1 % · 69.8 % |
| presentacion | 42.6 % · 0 % | 96.2 % · 61.0 % |
| Total (JaCoCo 0.8.13) | 84.76 % · 65.94 % | 95.72 % · 72.97 % |
| Bloque nuevo | — | **Defecto 3 · hallado con ConcurrenciaDerivacionTest.** Con 50 derivaciones simultáneas se agotaba el pool de conexiones y dos usuarios sobre el mismo expediente recibían 500. Se resolvió con despacho después del commit, contador bloqueado y @Version (409). |
| "Lo que falta" | Las ramas de error de los controladores REST se prueban solo por caja negra; es el siguiente paso. | Los controladores ya tienen pruebas propias (96 % de instrucciones). Queda pendiente una prueba de carga de red para medir la degradación de RNF08. |

Las ramas de `dominio.eventos` e `infraestructura.notificaciones` bajaron porque se agregaron ramas nuevas (aislamiento
de observadores, backoff y reproceso de la cola), no porque se perdieran pruebas.

### Nota del orador de la diapositiva 28

- Texto actual: "Con eso tenemos 27 pruebas y todas pasan. En los paquetes de los patrones la cobertura es alta, y en Observer y notificaciones llega al 100 % de ramas. Lo más bajo son los controladores, que probamos por caja negra, y lo dejamos como siguiente paso. En total encontramos y corregimos dos defectos. Con esto cerramos y quedamos atentos a sus preguntas."
- Texto propuesto: "Con eso tenemos 85 pruebas y todas pasan, con 95,7 % de cobertura de instrucciones. Además de caja negra y caja blanca, probamos seguridad, concurrencia y tiempos: la derivación con su aviso tarda menos de un segundo y medio aun con 50 usuarios a la vez. En total encontramos y corregimos tres defectos; el tercero apareció al probar 50 derivaciones simultáneas. Con esto cerramos y quedamos atentos a sus preguntas."

---

## 2. Guion (`Guion_Exposicion_S15_30min_Grupo3.md`)

### 2.1 Preparación y secuencia de la demo

La demo depende del frontend nuevo, que reemplaza el combo "Cambiar Rol" por una pantalla de login. Hasta que esté,
los pasos que mencionan la interfaz no se pueden seguir tal como están. Lo que ya cambia por el backend:

- **Preparación previa, paso 1:** después de `mvn spring-boot:run`, agregar: "Iniciar sesión con `mesa.partes` /
  `MesaPartes#2026` (claves de demostración en el README del prototipo)."
- **Escenario 1, "Mostrar resultado" (línea 40):** cambiar `DERIVAR_EXPEDIENTE` por `DERIVACION_EXITOSA`. Texto exacto
  en la sección 1.1 de `CAMBIOS_PENDIENTES_INFORME.md`.
- **Escenario 2, "Activar el switch Simular fallo Notificador (Flujo 7a)" (línea 44):** agregar que el interruptor solo está
  disponible para Jefatura OTIGD: "Iniciar sesión como `jefatura.otigd` / `Jefatura#2026` y activar el interruptor de
  simulación del flujo 7a."

### 2.2 Pregunta 2 (táctica para RNF06)

- Texto actual (fragmento): "`DerivacionService` persiste de forma síncrona la derivación y delega la entrega de `Notificacion` al `ThreadPoolExecutor` (10–50 hilos) a través de `PublicadorEventosDerivacion`, aislando el tiempo de respuesta HTTP de fallos o latencias del canal de mensajería."
- Texto propuesto (fragmento): "`DerivacionService` persiste de forma síncrona la derivación y, después del commit, delega la entrega de `Notificacion` al `ThreadPoolExecutor` (10–50 hilos) a través de `PublicadorEventosDerivacion`, aislando el tiempo de respuesta HTTP de fallos o latencias del canal de mensajería. Lo medimos: la derivación con su aviso entregado tarda menos de 1,5 s aun con 50 usuarios simultáneos (`RendimientoDerivacionTest`)."

### 2.3 Pregunta 9 (defectos encontrados)

- Texto actual (última oración): "Se protegió esa llamada con `try/catch`."
- Texto propuesto (agregar después): "Después, la prueba de concurrencia encontró un tercer defecto: con 50 derivaciones simultáneas se agotaba el pool de conexiones, porque cada derivación retenía su conexión mientras la bitácora pedía otra, y dos usuarios que derivaban el mismo expediente recibían un error 500. Se resolvió notificando a los observadores después del commit, numerando con un contador bloqueado y agregando `@Version` para responder 409."

### 2.4 Pregunta 10 (cobertura)

- Texto actual (fragmento): "Se ejecutaron 13 pruebas de Caja Blanca (`CB01–CB13`) más las 14 de Caja Negra medidas con **JaCoCo 0.8.13**, alcanzando **84.76% de cobertura total de instrucciones** (87.84% de líneas, 65.94% de ramas, 100% en `dominio.eventos` y `configuracion`, 94.7% en `dominio.estado`, 85.1% en `dominio.reglas`, 99.0% en `infraestructura.notificaciones`). La cobertura de ramas más baja está en los controladores REST, que se validan por Caja Negra con `MockMvc`."
- Texto propuesto: "Se ejecutan 85 pruebas: 14 de Caja Negra (`CN01–CN14`), 13 de Caja Blanca (`CB01–CB13`) y 58 complementarias de seguridad, concurrencia, rendimiento y contrato REST, medidas con **JaCoCo 0.8.13**: **95.72 % de cobertura de instrucciones** (96.17 % de líneas y 72.97 % de ramas; 94.7 % en `dominio.estado`, 89.9 % en `dominio.reglas`, 99.4 % en `dominio.eventos` y 96.8 % en `infraestructura.notificaciones`). Un flujo de GitHub Actions ejecuta la suite en cada pull request y publica el reporte."

### 2.5 Sin cambios

- La pregunta 1 (arquitectura en capas y 50 usuarios) y la pregunta 8 (particiones y valores límite de `CN01–CN14`) siguen siendo correctas.
- El bloque 6 de la tabla de tiempos puede mantenerse; solo cambian las cifras de las diapositivas 25 y 28.

---

## 3. Frontend nuevo: pantallas y orden de la demo

El frontend ya está terminado (rama `bastian/mejoras-frontend`; guía en `02-prototipo-sgd-otigd/docs/FRONTEND.md`).
Esta sección reemplaza las indicaciones provisionales de la sección 2.1. La demo ya no usa el combo "Cambiar Rol": cada
actor inicia sesión con su usuario (claves en el README del prototipo o en el bloque "Usuarios de demostración" del
login). Las capturas de referencia están en `01-diagramas/capturas-prototipo/v2/`.

### 3.1 Presentación (`Presentacion_S15_Grupo3_CasoA.pptx`)

| Diapositiva | Cambio |
|---|---|
| 21–22 (arquitectura web y trazabilidad) | Donde se mencione "Tailwind", precisar "Tailwind CSS compilado, sin CDN". Agregar, si hay espacio, que la interfaz solo consume la API REST v2 y no contiene reglas de negocio. |
| 23 (demo) | Reemplazar la captura antigua por `07_proveido_emitido_entregado.png` (proveído emitido con el sello "Entregada"). Si se usa una segunda imagen, `13_modo_demostracion.png` muestra en una sola vista State, Strategy, Observer y RNF06. |
| 23, nota del orador | Agregar: "La interfaz del operador usa lenguaje de negocio; los patrones y requisitos se ven en el modo demostración, que activamos solo para esta exposición." |
| Respaldo (opcional) | Una diapositiva con `01_login.png` y `18_movil_bandeja.png` por si el docente pregunta por CU11, accesibilidad o la vista móvil. Si la demo en vivo falla, mostrar en orden 03, 06, 07, 13, 14 y 09. |

### 3.2 Guion, "Preparación previa" (líneas 26–33)

- **Paso 2, texto actual:** `Verificar http://localhost:8080 abierto en el navegador (con datos semilla cargados automáticamente en H2: EXP-2026-0001 a EXP-2026-0005).`
- **Texto propuesto:** `Abrir http://localhost:8080 (datos semilla en H2: EXP-2026-0001 a EXP-2026-0005; reiniciar la aplicación si ya se derivó algún expediente). Iniciar sesión con mesa.partes / MesaPartes#2026 y activar el interruptor "Modo demostración" del pie de página: el panel de trazabilidad queda abierto a la derecha durante toda la demo.`

### 3.3 Guion, "Secuencia exacta de clics en vivo" (líneas 34–51): texto propuesto completo

1. **Escenario 1 — Validación en tiempo real (RNF09) y Strategy (`EXP-2026-0001`, `Registrado`), como Mesa de Partes:**
   - Abrir `EXP-2026-0001` en la bandeja y pulsar **Derivar**.
   - Pulsar **Revisar proveído** sin datos: cada campo muestra su error (RNF09).
   - Elegir prioridad **Muy urgente**: el plazo se ajusta solo a "En el día"; volver a **Normal** (máximo 2 días hábiles, `ReglaPorPrioridad`). El combo de plazo solo ofrece valores permitidos, por lo que un plazo de 3 días ya no se puede ingresar.
   - Destinatario **Valeria Torres Vega (Esp. Sistemas)**, trámite e indicaciones, conformidad y **Revisar proveído**: se ve el proveído tal como se emitirá.
   - **Emitir proveído.** **Mostrar resultado:** el sello pasa a **ENTREGADA** (Observer + CU04) y el panel de trazabilidad muestra `ReglaPorPrioridad`, la transición `Registrado → En trámite` (State), los dos observadores y el tiempo medido frente a 3 s (RNF06).
2. **Escenario 2 — `ReglaPorTipo`, destino Equipo y flujo de excepción 7a (`EXP-2026-0003`, `SEGURIDAD_INFO`), como Jefatura OTIGD:**
   - **Cerrar sesión** e ingresar con `jefatura.otigd` / `Jefatura#2026`. En el panel de trazabilidad, activar **Simular fallo del notificador**.
   - Abrir `EXP-2026-0003` → **Derivar**. Señalar que el combo solo ofrece el equipo de Infraestructura y Seguridad, sus integrantes y Jefatura, y que el plazo queda topado en 1 día hábil aunque se elija Normal (`ReglaPorTipo`).
   - **Derivar a: Un equipo** → Infraestructura y Seguridad de la Información (flujo alterno 3a) → revisar y emitir.
   - **Mostrar resultado:** la derivación **se conserva** (`En trámite`) y el sello pasa a **EN COLA DE REINTENTO** tras 3 intentos; el panel muestra `ReglaPorTipo` y la notificación en cola (flujo 7a).
   - Abrir **Bitácora**: aparecen `Derivación registrada` (`DERIVACION_EXITOSA`) y `Notificación en cola` (`NOTIFICACION_EN_COLA`).
   - *(Desactivar el interruptor al terminar; la cola se reenvía en el siguiente reproceso, cada 30 s.)*
3. **Escenario 3 — Bloqueo por State (`EXP-2026-0004`, `Observado`) y RBAC (RNF01):**
   - Abrir `EXP-2026-0004`: el botón **Derivar** está deshabilitado y muestra el motivo ("El expediente está observado…"), que viene del estado del expediente (`EstadoObservado`). La prueba CN09 verifica el 409 del servidor si se intentara igual.
   - **Cerrar sesión** e ingresar con `unidad.solicitante` / `Solicitante#2026`: "Derivar" aparece deshabilitado con "Su rol no tiene permiso para derivar expedientes" y la opción **Bitácora** no existe; si se escribe `#/bitacora` en la dirección, se muestra el aviso de acceso restringido. El 403 con registro `ACCESO_DENEGADO` lo verifica CN11.
4. **Cierre rápido de alcance (Guía, sección 6):**
   - En el panel de trazabilidad, señalar **Plataformas del Estado (RNF10)**: PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y SGD PERÚ figuran como "Simulada" (stubs), confirmando que no hay sobre-alcance.

**Tiempo estimado:** 3 minutos efectivos, igual que antes; el escenario 2 incluye un cambio de sesión (unos 15 s).

### 3.4 Guion, banco de preguntas

- **Pregunta nueva sugerida — "¿Por qué la interfaz no muestra los patrones?"** Respuesta: "Porque la interfaz es para el operador de Mesa de Partes y los especialistas, que trabajan con expedientes, proveídos y plazos. Los patrones y requisitos se muestran en el modo demostración, que lee el campo `trazabilidad` que devuelve el servidor en cada derivación, así que lo que vemos es lo que realmente se ejecutó."
- **Pregunta nueva sugerida — "¿Cómo evitan el XSS?"** Respuesta: "El cliente nunca inserta datos del servidor como HTML: todo se pinta con `textContent`, y la CSP del servidor prohíbe scripts en línea. Si alguien escribe una etiqueta en el trámite, se ve como texto (captura `16_inyeccion_como_texto.png`)."
