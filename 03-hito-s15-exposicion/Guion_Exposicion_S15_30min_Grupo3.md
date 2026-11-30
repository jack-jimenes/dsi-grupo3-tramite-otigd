# Guion de Exposición — Semana 15 (PE2: Avance Integrado hasta Semana 14)

**Curso:** Diseño de Sistemas de Información (UNMSM – FISI, Plan 2018, Ciclo VI, Semestre 2026-2)  
**Docente:** Andrade Mogollón, Teodoro  
**Grupo 3 — Caso A:** Sistema de Gestión de Trámite Documentario (**OTIGD – Junta Nacional de Justicia**)  
**Duración máxima obligatoria:** **30 minutos totales** (25 minutos de exposición + 5 minutos de preguntas del docente).

---

## 1. Distribución Exacta de Tiempos por Bloque e Integrante (6 Integrantes)

| Bloque | Minutos | Diapositivas | Responsable (Grupo 3) | Foco técnico clave en la sustentación |
|---|---|---|---|---|
| **1. Contexto, Análisis y BPMN (U-I)** | `00:00 – 04:00` (4 min) | Slides 1–5 | **Arias Mandarachi, Bastian** | Carácter simulado OTIGD–JNJ, brecha (Excel / sin tickets, 11 352 atenciones), RF01–RF11 y RNF01–RNF11 (ISO/IEC 25010), BPMN AS-IS vs. TO-BE. |
| **2. Casos de Uso, Dominio y Arquitectura 4+1 (U-II)** | `04:00 – 08:00` (4 min) | Slides 6–11 | **Carrasco Farroñan, Wilson Oswaldo** | Casos de Uso (`CU03` crítico + `CU04`/`CU11`), Modelo de Dominio depurado, Vistas 4+1 (ISO 42010) y tácticas SEI/ADD (Bass et al., 2021). |
| **3. Patrones de Diseño y Refactoring (U-III)** | `08:00 – 12:30` (4.5 min) | Slides 12–16 | **Peña Torres, Adan Imanol** | Problemas reales de PE1, **State**, **Strategy** y **Observer** con justificación GRASP/SOLID vs. alternativa sin patrón, y **Refactoring Antes/Después**. |
| **4. Arquitectura Web, Secuencia y Componentes (U-IV)** | `12:30 – 16:30` (4 min) | Slides 17–20 | **Quispe Mejía, Ricardo Antonio** | Cliente ligero + MVC/REST + servicios asíncronos trazados a RNF, Diagrama de Componentes UML 2.5.1 (lollipop/socket) y Secuencia `CU03` (`alt`/`opt`/`loop`). |
| **5. Prototipo Vertical y Demo en Vivo (U-IV)** | `16:30 – 21:00` (4.5 min) | Slides 21–23 + App | **Jimenes Trujillo, Jack Bryan** | Trazabilidad 1:1 Diseño ↔ Java (Spring Boot 3), **demostración en vivo de `CU03`** (flujo feliz, rechazo State, flujo 7a con cola, bitácora y stubs). |
| **6. Pruebas Caja Negra / Blanca y Cierre (U-IV)** | `21:00 – 25:00` (4 min) | Slides 24–28 | **Yucra Tintaya, Anthony Josue** | Partición de equivalencia y valores límite (`CN01–CN14`), Caja Blanca (`CB01–CB13`) con grafo de flujo, V(G) = 6 y caminos base, reporte **JaCoCo** real y los 2 defectos hallados y corregidos. |
| **7. Preguntas del Docente** | `25:00 – 30:00` (5 min) | Banco Q&A | **Todo el equipo** | Respuestas directas (máx. 45 s por pregunta) citando evidencia del código y diseño. |

---

## 2. Libreto de la Demostración en Vivo (Bloque 5 — 4 min 30 s)

### Preparación previa (antes de empezar la exposición)
1. Abrir terminal en `02-prototipo-sgd-otigd/` y ejecutar:
   ```bash
   mvn spring-boot:run
   ```
2. Verificar `http://localhost:8080` abierto en el navegador (con datos semilla cargados automáticamente en H2: `EXP-2026-0001` a `EXP-2026-0005`).
3. Tener también abierta en otra pestaña `02-prototipo-sgd-otigd/target/site/jacoco/index.html` para que el Bloque 6 muestre la cobertura en vivo si el docente lo solicita.

### Secuencia exacta de clics en vivo (3 minutos efectivos de demo)
1. **Escenario 1 — Validación en tiempo real (RNF09) y Strategy (`EXP-2026-0001`, `Registrado`):**
   - Seleccionar `EXP-2026-0001` (`CAMBIO_SOFTWARE`, `NORMAL`).
   - Mostrar que el sistema indica `ReglaPorPrioridad: máximo 2 días hábiles`.
   - Ingresar `plazoDias = 3` → la UI bloquea el botón y muestra error inmediato en rojo (RNF09).
   - Corregir a `plazoDias = 2`, destino `Valeria Torres (esp.sistemas)` y pulsar **Derivar Expediente y Notificar**.
   - **Mostrar resultado:** Estado cambia a `En trámite` (`State`), aparece la notificación `ENTREGADA` en la bandeja (`Observer` + `CU04`) y la entrada `DERIVAR_EXPEDIENTE` en la bitácora inalterable (`RNF02`).
2. **Escenario 2 — Regla especializada `ReglaPorTipo` + destino Equipo (`EXP-2026-0003`, `SEGURIDAD_INFO`):**
   - Seleccionar `EXP-2026-0003`. Señalar que `Strategy` cambia automáticamente a `ReglaPorTipo` (tope 1 día hábil aunque se elija `NORMAL`).
   - Cambiar **Tipo de Destino** a `Equipo OTIGD` → `INFRA_SEG` (flujo alterno `3a`).
   - Activar el switch **"Simular fallo Notificador (Flujo 7a)"** y derivar.
   - **Mostrar resultado:** La derivación **se conserva** (`En trámite`), el `NotificadorAsincrono` ejecuta el `loop` de 3 reintentos (`FALLIDA_EN_COLA`) y la bitácora registra `NOTIFICACION_EN_COLA` sin perder trazabilidad.
   - *(Desactivar el switch al terminar.)*
3. **Escenario 3 — Bloqueo por patrón State (`EXP-2026-0004`, `Observado`) y RBAC (`RNF01`):**
   - Seleccionar `EXP-2026-0004` (`Observado`) y explicar que `EstadoObservado.derivar()` bloquea la derivación (HTTP 409).
   - Cambiar rol arriba a **Unidad Solicitante (Sin permiso)** y mostrar el rechazo HTTP 403 con registro `ACCESO_DENEGADO` en bitácora.
4. **Cierre rápido de alcance (Guía Sec. 6):**
   - Señalar abajo el bloque **"Plataformas del Estado Simuladas (RNF10)"** (`PIDE`, `MESA DIGITAL PERÚ`, `CASILLA ÚNICA PERÚ`, `SGD PERÚ`) confirmando que no hay sobre-alcance.

---

## 3. Banco de Preguntas Técnicas Probables del Docente y Respuestas Clave

1. **¿Por qué eligieron Arquitectura en Capas + Orientación a Servicios y no microservicios completos?**  
   *Respuesta:* Para un vertical slice de ciclo VI y 50 usuarios concurrentes (RNF08), una arquitectura en capas con puertos en el dominio (`IExpedienteRepository`, `IBitacora`, `INotificador`, `IPlataformaEstadoStub`) evita la sobrecarga operacional de múltiples bases de datos y redes distribuidas, mientras el módulo de notificaciones desacoplado (`PublicadorEventosDerivacion` + `NotificadorAsincrono`) satisface RNF06 (< 3 s) y RNF10 (interoperabilidad SOA).

2. **¿Qué táctica arquitectónica SEI/ADD (Bass et al., 2021) sustenta que `CU03` responda en menos de 3 segundos (RNF06)?**  
   *Respuesta:* *Introduce Concurrency / Use Intermediary (Asynchronous Messaging)*. `DerivacionService` persiste de forma síncrona la derivación y delega la entrega de `Notificacion` al `ThreadPoolExecutor` (10–50 hilos) a través de `PublicadorEventosDerivacion`, aislando el tiempo de respuesta HTTP de fallos o latencias del canal de mensajería.

3. **¿Cómo garantizan el principio de Inversión de Dependencias (DIP) entre Dominio e Infraestructura?**  
   *Respuesta:* En la Vista Lógica y de Desarrollo (`dominio/puertos/`), el dominio define las interfaces `IExpedienteRepository`, `IBitacora`, `INotificador` e `IPlataformaEstadoStub`. La capa `infraestructura/` depende del dominio para implementarlas (`ExpedienteRepositoryImpl`, `BitacoraAuditoria`, `NotificadorAsincrono`, `PlataformasEstadoStub`), y `ConfiguracionArquitectura` las enlaza mediante inyección de dependencias.

4. **¿Por qué usar el patrón `State` si solo tienen cuatro estados?**  
   *Respuesta:* Porque RF08 exige validar transiciones permitidas en múltiples operaciones (`derivar`, `observar`, `resolver`, `subsanar`). Sin `State`, `Expediente` tendría `if/switch` repetidos en cada método; con `IEstadoExpediente`, cada estado (`EstadoRegistrado`, `EstadoEnTramite`, `EstadoObservado`, `EstadoResuelto`) encapsula sus propias reglas (principios *Polymorphism*, *SRP* y *OCP*).

5. **¿Qué diferencia hay entre el diseño de PE1 y el diseño actual respecto a `Strategy` y `Observer`?**  
   *Respuesta:* En PE1 `IReglaDerivacion` solo devolvía `boolean cumple()` y `DerivacionService` acoplaba directamente `IBitacora`, `INotificador` y el cálculo de vencimientos (`-calcularVencimiento()`). Tras el refactoring de Unidad III, `Strategy` encapsula validación y cálculo de días hábiles (`ReglaPorPrioridad` y `ReglaPorTipo` vía `SelectorEstrategiaDerivacion`), y `Observer` (`ISujetoDerivacion` + `IObservadorDerivacion`) desacopla `BitacoraAuditoriaObserver` y `NotificadorBandejaObserver`.

6. **¿Por qué su prototipo no incluye registro masivo de expedientes, CRUD de usuarios ni integración real con PIDE?**  
   *Respuesta:* Por cumplimiento estricto de la Sección 6 de la Guía del Proyecto Integrador: el prototipo debe implementar únicamente el vertical slice de `CU03` (+ `CU04` y `CU11` necesarios para ejecutarlo de punta a punta) y dejar las plataformas del Estado como stubs, ya que programar módulos fuera de alcance penaliza por incoherencia arquitectónica.

7. **En su diagrama de secuencia, ¿cómo se refleja el flujo de excepción 7a de la especificación de `CU03`?**  
   *Respuesta:* Dentro del fragmento combinado `alt` de guardado exitoso, el mensaje asíncrono `notificarObservadores` dispara un fragmento `loop [intento = 1..3 (7a)]` en `NotificadorAsincrono`. Si los 3 reintentos fallan, la notificación queda en estado `FALLIDA_EN_COLA` y se registra el incidente en `BitacoraAuditoria`, sin revertir la derivación ya confirmada.

8. **¿Cómo verificaron las particiones de equivalencia y valores límite en Caja Negra?**  
   *Respuesta:* Con 14 pruebas automatizadas (`CN01–CN14`) sobre `MockMvc`: se probaron los límites válidos (`0` días para `MUY_URGENTE`, `1` para `URGENTE`, `2` para `NORMAL` y `1` acortado en flujo `4a`), los límites inválidos inmediatos (`-1` días, `1` en `MUY_URGENTE`, `3` en `NORMAL`), destino repetido (`5a`), estados bloqueados (`Observado`/`Resuelto`), rol no autorizado (`403`), expediente inexistente (`404`) y fallo de notificador (`7a`).

9. **¿Qué defecto real encontraron al ejecutar sus pruebas y cómo lo resolvieron?**  
   *Respuesta:* Al ejecutar `CN11` (intento de derivación sin permiso por `UNIDAD_SOLICITANTE`), `AuthService.autorizar()` registraba el evento `ACCESO_DENEGADO` en `BitacoraAuditoria` pero luego lanzaba `AccesoDenegadoException`, lo que provocaba que `@Transactional` en `DerivacionService` hiciera *rollback* también del registro de auditoría. Se resolvió anotando `BitacoraAuditoria.registrar()` con `@Transactional(propagation = Propagation.REQUIRES_NEW)`, garantizando la inmutabilidad exigida por `RNF02`. Luego, `CB13` encontró un segundo defecto: con la bandeja caída en los 3 intentos, el último reintento volvía a llamarla dentro del `catch`, la excepción escapaba y no se auditaba `NOTIFICACION_EN_COLA`. Se protegió esa llamada con `try/catch`.

10. **¿Qué cobertura real obtuvieron en Caja Blanca y qué herramienta la midió?**  
    *Respuesta:* Se ejecutaron 13 pruebas de Caja Blanca (`CB01–CB13`) más las 14 de Caja Negra medidas con **JaCoCo 0.8.13**, alcanzando **84.76% de cobertura total de instrucciones** (87.84% de líneas, 65.94% de ramas, 100% en `dominio.eventos` y `configuracion`, 94.7% en `dominio.estado`, 85.1% en `dominio.reglas`, 99.0% en `infraestructura.notificaciones`). La cobertura de ramas más baja está en los controladores REST, que se validan por Caja Negra con `MockMvc`.

11. **¿Por qué corrigieron la Vista Física de PE1 (`SilfApiApplication.jar` e `InterfazWebTratamiento.war`)?**  
    *Respuesta:* Porque contenía nombres residuales ajenos al dominio OTIGD–JNJ y ubicaba un archivo `.war` dentro del navegador web del usuario. Se reemplazó por `sgd-otigd-api.jar` en el servidor de aplicaciones Docker y `Cliente Web Ligero (HTML5 / JS / Tailwind)` en el navegador, logrando trazabilidad 1:1 con el código real.

12. **¿Cómo se asegura la protección de datos personales (Ley 29733) en el proyecto?**  
    *Respuesta:* Todos los expedientes, administrados y usuarios del prototipo (`DatosSemillaInicializador`) utilizan identidades y correos ficticios (`@jnj-simulado.gob.pe`), además de control RBAC por rol y expiración automática de sesión tras 15 minutos de inactividad (`RNF01`).
