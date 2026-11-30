# Cambios pendientes en la presentación y el guion de la exposición

Cambios de texto para que `Presentacion_S15_Grupo3_CasoA.pptx` y `Guion_Exposicion_S15_30min_Grupo3.md` coincidan con
el prototipo actual. **Ninguno de esos archivos se editó.** Las cifras salen de ejecuciones reales registradas en
`02-prototipo-sgd-otigd/evidencias/` (cobertura en `cobertura_fase3.txt`, tiempos en `rendimiento_rnf06.txt`,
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
| Título | Resultados: 27 de 27 pruebas y dos defectos corregidos | Resultados: 79 de 79 pruebas y tres defectos corregidos |
| dominio.estado | 94.7 % · 78.9 % | 94.7 % · 79.0 % |
| dominio.reglas | 85.1 % · 63.8 % | 87.3 % · 66.1 % |
| dominio.eventos | 100 % · 100 % | 99.4 % · 83.3 % |
| infraestructura.notificaciones | 99.0 % · 100 % | 96.8 % · 89.3 % |
| infraestructura.persistencia | 96.9 % · 90.0 % | 97.2 % · 86.5 % |
| aplicacion | 77.7 % · 55.3 % | 94.1 % · 69.8 % |
| presentacion | 42.6 % · 0 % | 96.2 % · 61.0 % |
| Total (JaCoCo 0.8.13) | 84.76 % · 65.94 % | 95.61 % · 72.30 % |
| Bloque nuevo | — | **Defecto 3 · hallado con ConcurrenciaDerivacionTest.** Con 50 derivaciones simultáneas se agotaba el pool de conexiones y dos usuarios sobre el mismo expediente recibían 500. Se resolvió con despacho después del commit, contador bloqueado y @Version (409). |
| "Lo que falta" | Las ramas de error de los controladores REST se prueban solo por caja negra; es el siguiente paso. | Los controladores ya tienen pruebas propias (96 % de instrucciones). Queda pendiente una prueba de carga de red para medir la degradación de RNF08. |

Las ramas de `dominio.eventos` e `infraestructura.notificaciones` bajaron porque se agregaron ramas nuevas (aislamiento
de observadores, backoff y reproceso de la cola), no porque se perdieran pruebas.

### Nota del orador de la diapositiva 28

- Texto actual: "Con eso tenemos 27 pruebas y todas pasan. En los paquetes de los patrones la cobertura es alta, y en Observer y notificaciones llega al 100 % de ramas. Lo más bajo son los controladores, que probamos por caja negra, y lo dejamos como siguiente paso. En total encontramos y corregimos dos defectos. Con esto cerramos y quedamos atentos a sus preguntas."
- Texto propuesto: "Con eso tenemos 79 pruebas y todas pasan, con 95,6 % de cobertura de instrucciones. Además de caja negra y caja blanca, probamos seguridad, concurrencia y tiempos: la derivación con su aviso tarda menos de un segundo y medio aun con 50 usuarios a la vez. En total encontramos y corregimos tres defectos; el tercero apareció al probar 50 derivaciones simultáneas. Con esto cerramos y quedamos atentos a sus preguntas."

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
- Texto propuesto: "Se ejecutan 79 pruebas: 14 de Caja Negra (`CN01–CN14`), 13 de Caja Blanca (`CB01–CB13`) y 52 complementarias de seguridad, concurrencia, rendimiento y contrato REST, medidas con **JaCoCo 0.8.13**: **95.61 % de cobertura de instrucciones** (96.06 % de líneas y 72.30 % de ramas; 94.7 % en `dominio.estado`, 87.3 % en `dominio.reglas`, 99.4 % en `dominio.eventos` y 96.8 % en `infraestructura.notificaciones`). Un flujo de GitHub Actions ejecuta la suite en cada pull request y publica el reporte."

### 2.5 Sin cambios

- La pregunta 1 (arquitectura en capas y 50 usuarios) y la pregunta 8 (particiones y valores límite de `CN01–CN14`) siguen siendo correctas.
- El bloque 6 de la tabla de tiempos puede mantenerse; solo cambian las cifras de las diapositivas 25 y 28.
