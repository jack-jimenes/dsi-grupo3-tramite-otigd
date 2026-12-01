# Informe_Final_DSI_Grupo3_CasoA

> Espejo Markdown completo generado desde el `.docx` oficial para lectura rápida y control de cambios.

UNIVERSIDAD NACIONAL MAYOR DE SAN MARCOS

Facultad de Ingeniería de Sistemas e Informática

DISEÑO DE SISTEMAS DE INFORMACIÓN

Informe Final — Proyecto Integrador (Plan 2018 · Ciclo VI)

| Elemento | Detalle del Proyecto |
| --- | --- |
| Caso asignado | Caso A — Sistema de Gestión de Trámite Documentario |
| Organización / sistema | Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) — Junta Nacional de Justicia (JNJ) (escenario académico simulado) |
| Integrantes del equipo (Grupo 3) | Arias Mandarachi, Bastian — 24200140Carrasco Farroñan, Wilson Oswaldo — [Código]Jimenes Trujillo, Jack Bryan — 24200109Peña Torres, Adan Imanol — [Código]Quispe Mejía, Ricardo Antonio — 24200033Yucra Tintaya, Anthony Josue — 24200043 |
| Docente | Andrade Mogollón, Teodoro |
| Semestre académico | 2026-2 |
| Versión del documento | v1.0 — Noviembre 2026 |

Tabla de Contenido

(Índice dinámico de Word: haga clic derecho → Actualizar campos al abrir en Microsoft Word)

1. Resumen Ejecutivo

El presente informe consolida el análisis, diseño, construcción y verificación del Sistema de Gestión de Trámite Documentario para la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia (JNJ), desarrollado por el Grupo 3 bajo la metodología Agile Unified Process (AUP) (Ambler, 2005) en un escenario académico simulado de solicitudes tecnológicas internas. El diagnóstico institucional evidenció que, aunque la entidad registró 11 352 atenciones de soporte hasta noviembre de 2024 sin sistema de tickets (JNJ, 2025a, p. 63) y depende de hojas Excel junto con un registro manual desconectado de Mesa de Partes (JNJ, 2025b, p. 78), las solicitudes tecnológicas carecen de trazabilidad formal de estados, control automatizado de plazos y notificación oportuna.

Para resolver esta brecha se especificaron 11 requisitos funcionales (RF01–RF11), 11 requisitos no funcionales clasificados según ISO/IEC 25010:2011 (RNF01–RNF11), 11 casos de uso (CU01–CU11), un modelo de dominio depurado y una arquitectura 4+1 (Kruchten, 1995) documentada conforme a ISO/IEC/IEEE 42010:2011 en capas con orientación a servicios internos. El diseño incorpora tres patrones GoF trazados a principios GRASP y SOLID: State (ciclo de vida del expediente), Strategy (reglas y plazos hábiles por prioridad o tipo) y Observer (notificación asíncrona y bitácora inmutable).

La arquitectura se validó mediante un prototipo vertical ejecutable end-to-end del caso de uso crítico CU03: Derivar expediente (con soporte de CU04 y CU11) implementado en Java 17 / Spring Boot 3.4, JPA (H2/PostgreSQL 15) y cliente web ligero HTML5/JS con Tailwind CSS compilado, manteniendo las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y SGD PERÚ) como stubs simulados. La suite de verificación (14 pruebas de Caja Negra, 13 de Caja Blanca y 58 complementarias de seguridad, concurrencia, rendimiento y contrato REST, medidas con JaCoCo 0.8.13) alcanzó 85/85 casos aprobados y 95.72 % de cobertura total de instrucciones tras corregir tres defectos reales: el rollback transaccional de la bitácora, la pérdida del registro cuando la bandeja fallaba en todos los reintentos y el agotamiento del pool de conexiones con derivaciones simultáneas.

2. Introducción

2.1 Contexto Organizacional

La Junta Nacional de Justicia (JNJ) es un organismo constitucionalmente autónomo cuya misión es nombrar, evaluar, ratificar y sancionar a jueces, fiscales y autoridades de control (Ley N.° 30916, 2019; JNJ, 2025b, p. 19). Dentro de sus órganos de apoyo institucional, la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD), dependiente de la Dirección General, conduce, ejecuta y supervisa la implementación de sistemas de información y el soporte informático entre las unidades orgánicas (JNJ, 2025b, p. 32). Si bien el Reglamento de Organización y Funciones aprobado en febrero de 2026 prevé su transición hacia una Oficina General de Tecnologías de la Información (Resolución N.° 011-2026-P-JNJ, 2026), la directiva documental vigente de septiembre de 2026 mantiene la denominación OTIGD (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026, p. 6), criterio adoptado durante el semestre 2026-2.

Operativamente, la OTIGD se organiza en tres equipos de trabajo: Sistemas, Infraestructura y Seguridad de la Información, y Soporte Técnico (Figura 1). Al no contar con mediciones públicas sobre el volumen específico de solicitudes tecnológicas dirigidas a la OTIGD ni haber realizado entrevistas de campo, el sistema se modela como un escenario académico simulado apoyado en las fuentes oficiales publicadas por la entidad (Tabla 1).

Tabla 1

Ficha de la organización de estudio (OTIGD – JNJ)

| Aspecto | Descripción |
| --- | --- |
| Entidad | Junta Nacional de Justicia (JNJ), organismo constitucionalmente autónomo con sede en Lima (Ley N.° 30916, 2019). |
| Oficina de estudio | Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD), código J-OTIGD (JNJ, 2026). |
| Dependencia jerárquica | Dirección General (JNJ, 2025b, p. 32). Transición prevista en ROF 2026 hacia Gerencia General. |
| Estructura interna | Tres equipos: Sistemas; Infraestructura y Seguridad de la Información; y Soporte Técnico (JNJ, 2025b, p. 33). |
| Madurez digital (COBIT 2019) | Nivel actual 1,0 (Inicial) hacia nivel objetivo 3,0 (Definido) (JNJ, 2025b, p. 29). |
| Cifras institucionales de referencia | 21 095 atenciones de Mesa de Partes y 499 428 folios digitalizados en 2024; 11 352 atenciones de soporte TI sin sistema de tickets (JNJ, 2025a, pp. 47-48, 63). |
| Marco normativo aplicable | TUO Ley 27444 (D.S. 006-2026-JUS), Ley de Gobierno Digital (D.L. 1412), D.S. 098-2025-PCM (SGD PERÚ, PIDE), Ley 29733 y Directiva 166-2026-DG-JNJ. |

Nota. Elaboración propia a partir de fuentes institucionales de la JNJ (2025a, 2025b, 2026).

Figura 1

Estructura interna de la Oficina de Tecnologías de la Información y Gobierno Digital

Nota. Elaboración propia a partir del organigrama de la OTIGD (JNJ, 2025b, p. 33).

2.2 Problema y Justificación

La situación actual presenta tres limitaciones documentadas: la falta de interconexión automática entre la Mesa de Partes Virtual y el Sistema de Gestión Documental (JNJ, 2025a, p. 47), la ausencia de un sistema de tickets para controlar las 11 352 atenciones de soporte registradas (JNJ, 2025a, p. 63) y la dependencia de hojas Excel para el seguimiento interno (JNJ, 2025b, p. 78). En contraste, el estado deseado exige que cada solicitud tecnológica se gestione como un expediente con estado controlado (Registrado, En trámite, Observado o Resuelto), responsable asignado, plazo máximo de atención conforme al proveído (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026, p. 11) y notificación automática al destinatario.

La brecha radica en la inexistencia de un mecanismo propio de derivación trazable que calcule plazos hábiles según prioridad o tipo de solicitud, registre el 100 % de actuaciones en una bitácora inalterable y notifique automáticamente a cada equipo o especialista. El proyecto se justifica normativamente por la obligación de controlar plazos administrativos (D.S. N.° 006-2026-JUS, 2026), estratégicamente por la meta de elevar la madurez digital institucional de 1,0 a 3,0 (JNJ, 2025b, p. 29), y académicamente por la validación arquitectónica mediante un prototipo vertical trazable.

2.3 Objetivos

Objetivo general: Diseñar y validar, bajo la metodología AUP, un sistema de gestión de trámite documentario para la OTIGD de la JNJ en un escenario académico de expedientes tecnológicos, que permita seguir, derivar y notificar automáticamente el estado de los expedientes entre áreas dentro de plazos de atención definidos.

Objetivos específicos:

OE1 (Analizar): Analizar el proceso actual (AS-IS) y propuesto (TO-BE) de tramitación de expedientes y definir los requisitos funcionales y no funcionales del sistema conforme a ISO/IEC 25010:2011.

OE2 (Diseñar): Diseñar los modelos de casos de uso, dominio y arquitectura 4+1 (ISO/IEC/IEEE 42010:2011) en capas con servicio asíncrono de notificaciones, aplicando los patrones State, Strategy y Observer.

OE3 (Implementar): Implementar un prototipo vertical ejecutable end-to-end del caso de uso crítico CU03 (Derivar expediente y notificar al destinatario) con trazabilidad 1:1 respecto al diseño y los tres patrones aplicados.

OE4 (Probar): Verificar el prototipo mediante casos de prueba de caja negra y caja blanca con medición de cobertura de código y resolución de defectos hallados.

2.4 Alcance, Supuestos y Restricciones

El sistema abarca el análisis y diseño lógico del módulo de trámite documentario tecnológico para la OTIGD (registro, clasificación, derivación, trazabilidad, control de plazos y notificación entre los equipos de Sistemas, Infraestructura y Seguridad de la Información, y Soporte Técnico). Conforme a la Sección 6 de la Guía del Proyecto Integrador, la implementación del prototipo vertical se limita estrictamente al caso de uso crítico CU03: Derivar expediente junto con CU04 (Notificar al destinatario) y CU11 (Autenticar usuario).

Quedan explícitamente fuera del alcance: (a) los procesos misionales de la JNJ (nombramientos, ratificaciones, procesos disciplinarios y procedimientos TUPA), (b) el desarrollo de módulos CRUD ajenos al vertical slice, (c) la integración en producción con PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y SGD PERÚ (D.S. N.° 098-2025-PCM, 2025), representadas mediante stubs simulados, y (d) la firma digital real con PKI o token físico. Se asumen plazos académicos de derivación adoptados de la Directiva 166-2026-DG-JNJ (muy urgente: en el día [0 d]; urgente: 1 día hábil; normal: 2 días hábiles) y datos íntegramente ficticios en cumplimiento de la Ley N.° 29733 (2011). El ciclo de vida se organiza en las cuatro fases AUP (Figura 2).

Figura 2

Fases del ciclo de vida del desarrollo de software bajo la metodología AUP

Nota. Elaboración propia a partir del marco Agile Unified Process (Ambler, 2005) adaptado al semestre 2026-2.

3. Análisis (Fase de Inicio)

3.1 Requisitos Funcionales y No Funcionales

La Tabla 2 consolida los 11 requisitos funcionales (RF01–RF11) y los 11 requisitos no funcionales (RNF01–RNF11) elicitados y clasificados según las características de calidad de la norma ISO/IEC 25010:2011 y priorizados bajo la técnica MoSCoW.

Tabla 2

Requisitos funcionales y no funcionales del sistema (ISO/IEC 25010:2011)

| Código | Descripción del requisito | Característica ISO/IEC 25010 | Prioridad |
| --- | --- | --- | --- |
| RF01 | Registrar expedientes administrativos tecnológicos asignándoles un identificador único. | Adecuación funcional | Must Have |
| RF02 | Clasificar expedientes según tipo de solicitud y nivel de prioridad. | Adecuación funcional | Must Have |
| RF03 | Derivar expedientes a los usuarios o equipos responsables de su atención. | Adecuación funcional | Must Have |
| RF04 | Consultar el estado actual de un expediente mediante su identificador. | Adecuación funcional | Must Have |
| RF05 | Registrar el historial cronológico de derivaciones y actuaciones sobre cada expediente. | Adecuación funcional | Must Have |
| RF06 | Establecer y controlar los plazos máximos de atención de los expedientes. | Adecuación funcional | Must Have |
| RF07 | Generar alertas internas cuando un expediente esté próximo a vencer o haya vencido. | Adecuación funcional | Should Have |
| RF08 | Actualizar el estado del expediente respetando estrictamente las transiciones permitidas. | Adecuación funcional | Must Have |
| RF09 | Generar automáticamente notificación interna al derivar (id, origen, destino, prioridad y plazo). | Adecuación funcional | Must Have |
| RF10 | Permitir observar un expediente registrando motivo y cambiando estado a «Observado». | Adecuación funcional | Must Have |
| RF11 | Permitir resolver un expediente registrando resultado y cambiando estado a «Resuelto». | Adecuación funcional | Must Have |
| RNF01 | Autenticar usuarios, aplicar control RBAC y cerrar sesiones inactivas tras 15 minutos. | Seguridad (autenticidad/confidencialidad) | Must Have |
| RNF02 | Registrar de forma inalterable en bitácora el 100 % de transacciones e intentos denegados. | Seguridad (responsabilidad) | Must Have |
| RNF03 | Cifrar comunicaciones en tránsito (TLS 1.3, en el despliegue) y verificar integridad de adjuntos (SHA-256). | Seguridad (integridad) | Must Have |
| RNF04 | Garantizar disponibilidad operativa mínima del 99.5 % en horario administrativo. | Fiabilidad (disponibilidad) | Must Have |
| RNF05 | Restablecer operatividad en máx. 2 h con respaldos periódicos nocturnos. | Fiabilidad (recuperabilidad) | Should Have |
| RNF06 | Completar derivación y despacho de notificación en tiempo ≤ 3 segundos. | Eficiencia de desempeño | Should Have |
| RNF07 | Responder consultas de búsqueda y estado en tiempo ≤ 2 segundos. | Eficiencia de desempeño | Should Have |
| RNF08 | Soportar al menos 50 usuarios concurrentes sin degradación mayor al 20 %. | Eficiencia de desempeño (capacidad) | Should Have |
| RNF09 | Validar en tiempo real los formularios para prevenir campos vacíos o inconsistentes. | Usabilidad (protección contra errores) | Should Have |
| RNF10 | Exponer servicios web abiertos y stubs para interoperabilidad con plataformas del Estado. | Compatibilidad (interoperabilidad) | Should Have |
| RNF11 | Organizar en capas hacia interfaces para aislar cambios de estados, reglas o notificaciones. | Mantenibilidad (modularidad) | Should Have |

Nota. Elaboración propia a partir del análisis organizacional del Grupo 3 (entregable PL1).

3.2 Modelo de Procesos de Negocio (BPMN 2.0)

La Figura 3 presenta el diagrama BPMN 2.0 del proceso actual (AS-IS) depurado, donde el registro manual en el SGD y el seguimiento en hojas Excel generan cuellos de botella y pérdida de control de plazos. La Figura 4 incorpora el modelo propuesto (TO-BE), en el que el sistema SGD-OTIGD automatiza la validación de estados y reglas de plazo, la persistencia auditada y la notificación asíncrona al equipo o especialista responsable.

Figura 3

Modelo de procesos de negocio actual (AS-IS) — Trámite de solicitudes tecnológicas

Nota. Elaboración propia. Notación BPMN 2.0 (OMG, 2013). Versión depurada de Entregable 1.

Figura 4

Modelo de procesos de negocio propuesto (TO-BE) con SGD-OTIGD

Nota. Elaboración propia. Notación BPMN 2.0 (OMG, 2013).

3.3 Modelo de Casos de Uso

El modelo comprende 11 casos de uso y 7 actores (Figura 5 y Tabla 3), corrigiendo la denominación de CU11 («Autenticar usuario»). Se seleccionó CU03: Derivar expediente como caso de uso crítico para el vertical slice por su cobertura transversal sobre RBAC (RNF01), bitácora (RNF02), plazos (RF06), estados (RF08) y notificación asíncrona (CU04/RF09).

Tabla 3

Casos de uso del sistema de gestión de trámite documentario

| Código | Caso de uso | Actor(es) | Relaciones | Requisitos |
| --- | --- | --- | --- | --- |
| CU01 | Registrar expediente | Operador de Mesa de Partes | Incluye CU02 y CU11 | RF01 |
| CU02 | Clasificar expediente | Operador de Mesa de Partes | «include» desde CU01 | RF02 |
| CU03 | Derivar expediente (crítico) | Operador; Jefatura OTIGD; Equipo OTIGD | Incluye CU04 y CU11 | RF03, RF05, RF06 |
| CU04 | Notificar al destinatario | Servicio de notificaciones | «include» desde CU03 | RF09, RNF06 |
| CU05 | Actualizar estado de atención | Equipo de la OTIGD | Incluye CU11; generaliza CU06/CU07 | RF05, RF08 |
| CU06 | Observar expediente | Operador; Equipo de la OTIGD | Especializa CU05 | RF10 |
| CU07 | Resolver expediente | Equipo de la OTIGD | Especializa CU05 | RF11 |
| CU08 | Consultar estado de expediente | Unidad solicitante; Usuario interno | Incluye CU11 | RF04 |
| CU09 | Consultar historial de actuaciones | Usuario interno | «extend» sobre CU08 | RF05 |
| CU10 | Controlar plazos y generar alertas | Temporizador del sistema | Iniciado por evento temporal | RF06, RF07 |
| CU11 | Autenticar usuario | Todos los usuarios | «include» desde casos protegidos | RNF01 |

Nota. Elaboración propia. Trazabilidad 100 % sobre RF01–RF11 y RNF01/RNF06.

Figura 5

Diagrama de casos de uso del sistema (versión corregida CU11)

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Especificación del Caso de Uso Crítico (CU03: Derivar expediente)

Tabla 4

Especificación completa del caso de uso crítico CU03: Derivar expediente

| Elemento | Descripción |
| --- | --- |
| Nombre del CU | CU03: Derivar expediente |
| Actor(es) | Principal: Usuario interno autorizado (Operador Mesa de Partes, Jefatura OTIGD o Equipo OTIGD). Apoyo: Servicio de notificaciones. |
| Precondición | El usuario está autenticado (CU11) con sesión activa (< 15 min) y rol con permiso de derivar. El expediente existe en estado «Registrado» o «En trámite». |
| Flujo básico | 1. El usuario selecciona el expediente y visualiza sus datos actuales.2. El usuario elige derivar e ingresa los datos del proveído (tipo de destino Usuario/Equipo, destinatario, trámite, prioridad, indicaciones, plazo en días hábiles y conformidad simulada).3. El sistema valida en tiempo real (RNF09), selecciona la estrategia aplicable (Strategy) y calcula el plazo máximo.4. El sistema verifica el estado permitido (State), asigna responsable, cambia el estado a «En trámite» y guarda la actuación y derivación.5. El sistema publica el evento (Observer) para registrar la bitácora (RNF02) y despachar la notificación asíncrona al destinatario (CU04).6. El sistema muestra la confirmación en ≤ 3 s (RNF06). |
| Flujos alternos | 3a. El destino es un Equipo de la OTIGD (bandeja de equipo).3b. El equipo actual deriva hacia Jefatura OTIGD para reasignación.3c. El usuario cambia la prioridad recalculando el plazo máximo.4a. El usuario asigna un plazo menor al máximo permitido.4b. El usuario cancela la operación sin modificar el expediente. |
| Flujos de excepción | 1a. Identificador inexistente (HTTP 404).1b. Expediente en estado «Observado» o «Resuelto» (HTTP 409).2a. Usuario sin permiso para derivar (HTTP 403 + registro en bitácora).4c. Campos obligatorios vacíos o inconsistentes (HTTP 400).5a. Destino igual al responsable actual o plazo supera el máximo / es negativo (HTTP 400).6a. Error de persistencia: rollback atómico, no notifica.7a. Fallo en Servicio de notificaciones: la derivación se conserva, la notificación se encola hasta 3 reintentos y se registra incidente en bitácora. |
| Postcondición | El expediente queda asignado al nuevo destinatario con fecha de vencimiento vigente en estado «En trámite», con registro histórico, bitácora y notificación emitida o en cola. |

Nota. Elaboración propia a partir de Entregable 2 y Directiva 166-2026-DG-JNJ (2026).

3.4 Modelo de Dominio

El Modelo de Dominio depurado (Figura 6) representa los conceptos clave del problema sin métodos ni detalles de implementación (Larman, 2004). Se corrigió la multiplicidad Expediente–Derivacion a 0..* (para admitir expedientes recién registrados), se incorporó la asociación directa Derivacion → Equipo (0..1) requerida por el flujo alterno 3a y se incluyeron las clases conceptuales Observacion, ResultadoAtencion, Plazo y RegistroAuditoria.

Figura 6

Modelo conceptual de dominio depurado del sistema OTIGD – JNJ

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017) siguiendo Larman (2004).

4. Diseño (Fase de Elaboración)

4.1 Arquitectura de Software — Vista 4+1 (ISO/IEC/IEEE 42010)

La arquitectura sigue el modelo de vistas 4+1 de Kruchten (1995) organizado bajo ISO/IEC/IEEE 42010:2011 (Tabla 5) y sustentado en tácticas arquitectónicas SEI/ADD de Bass et al. (2021) trazadas a cada RNF (Tabla 6).

Tabla 5

Vistas de la arquitectura 4+1, preocupaciones e interesados (ISO/IEC/IEEE 42010)

| Vista | Preocupación (Concern) | Interesados (Stakeholders) | Diagrama |
| --- | --- | --- | --- |
| Lógica (Fig. 7) | Organización en capas, patrones y puertos hacia abstracciones (RNF11). | Mesa de Partes, solicitantes y equipo de Sistemas. | Paquetes y clases de diseño |
| Procesos (Fig. 8) | Concurrencia (50 usuarios), despacho asíncrono (RNF06) y control temporal. | Equipos de Sistemas e Infraestructura. | Actividades concurrentes |
| Desarrollo (Fig. 9) | Estructura de paquetes del repositorio y regla estricta de dependencias. | Equipo de Sistemas y Jefatura OTIGD. | Paquetes y dependencias |
| Física (Fig. 10) | Nodos de ejecución, artefacto sgd-otigd-api.jar, BD, respaldos y stubs. | Infraestructura y Seguridad OTIGD. | Diagrama de despliegue |
| Escenarios (+1) | Validar la colaboración integral de las cuatro vistas en CU03. | Todos los interesados. | Casos de uso y secuencia |

Nota. Elaboración propia basada en Kruchten (1995) e ISO/IEC/IEEE 42010:2011.

Tabla 6

Sustentación de tácticas arquitectónicas SEI/ADD por requisito no funcional

| RNF | Táctica SEI / ADD | Decisión arquitectónica adoptada | Vistas |
| --- | --- | --- | --- |
| RNF01 Seguridad | Autenticar y autorizar actores | RBAC por rol + expiración por inactividad a los 15 min en AuthService. | Lógica / Desarrollo |
| RNF02 Auditoría | Mantener pista de auditoría | Bitácora append-only con propagación REQUIRES_NEW independiente de rollbacks. | Lógica / Física |
| RNF03 Integridad | Cifrar datos en tránsito y verificar integridad | Diseñado para desplegarse tras un proxy inverso con TLS 1.3 (puerto 443); el cifrado en tránsito queda fuera del alcance del prototipo, que sirve HTTP en 8080. Hash SHA-256 de adjuntos calculado y verificado con MessageDigest. | Física / Lógica |
| RNF04–05 Fiabilidad | Aislamiento y respaldos | Contenedor Docker separado de PostgreSQL 15 + respaldos nocturnos .pgdump. | Física |
| RNF06–08 Desempeño | Asincronía, Thread Pool y control de concurrencia | Notificación despachada después del commit hacia ThreadPoolExecutor (10–50 hilos, CallerRunsPolicy) con reintentos y backoff; número de proveído con contador bloqueado (PESSIMISTIC_WRITE) y bloqueo optimista (@Version, HTTP 409). | Procesos / Lógica |
| RNF09 Usabilidad | Validar entradas temprano | Validación reactiva en cliente web + Bean Validation en controlador REST. | Lógica |
| RNF10 Interop. | Interfaz estable / Stubs | Puerto IPlataformaEstadoStub para PIDE, Mesa Digital, Casilla Única y SGD Perú. | Desarrollo / Física |
| RNF11 Mantenib. | Restringir dependencias (DIP) | Puertos en dominio/puertos/ implementados por infraestructura/. | Lógica / Desarrollo |

Nota. Elaboración propia según el catálogo de tácticas de Bass et al. (2021).

Figura 7

Vista lógica: capas, patrones, servicios y puertos del dominio

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 8

Vista de procesos: pool HTTP, worker asíncrono con reintentos y temporizador

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 9

Vista de desarrollo: módulos Java y regla de inversión de dependencias

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 10

Vista física (despliegue): nodos, sgd-otigd-api.jar, PostgreSQL 15 y stubs

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

4.2 Diagrama de Clases de Diseño

La Figura 11 presenta el diagrama de clases de diseño v2 con visibilidad, tipos de dato, distinción entre composición (rombo relleno) y agregación (rombo hueco), y correspondencia 1:1 exacta con el código fuente del prototipo vertical en Java.

Figura 11

Diagrama de clases de diseño v2 (trazabilidad 1:1 con el prototipo)

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

4.3 Diagramas de Secuencia

La Figura 12 modela el escenario crítico CU03 con fragmentos combinados UML 2.5.1: alt para autorización RBAC (flujo 2a), opt para destino por equipo (flujo 3a), alt para persistencia exitosa frente a errores de estado/regla/BD (flujos 1b, 5a, 6a) y loop [intento = 1..3] para el mecanismo de reintento asíncrono del notificador (flujo 7a).

Figura 12

Diagrama de secuencia de CU03 con fragmentos combinados UML 2.5.1

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

4.4 Diagrama de Estados

La Figura 13 y la Tabla 7 definen formalmente las transiciones válidas del ciclo de vida del expediente implementadas por el patrón State (RF08), aislando la emisión de notificaciones hacia Observer.

Figura 13

Diagrama de estados del expediente (alineado a IEstadoExpediente)

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Tabla 7

Matriz de transiciones permitidas del expediente (RF08)

| Estado origen | Evento | Estado destino | Regla de negocio |
| --- | --- | --- | --- |
| Inicial | registrar() | Registrado | Creación con identificador, tipo y prioridad inicial. |
| Registrado | derivar() | En trámite | Usuario autorizado y estrategia válida (RF03, RF06). |
| Registrado | observar() | Observado | Deficiencias documentales con motivo obligatorio (RF10). |
| En trámite | derivar() | En trámite | Reasignación a nuevo usuario o equipo distinto al actual. |
| En trámite | observar() | Observado | Observación durante la atención con motivo registrado. |
| En trámite | resolver() | Resuelto | Cierre con resultado de atención registrado (RF11). |
| En trámite | revisarPlazo() | En trámite | Emisión de alerta sin modificar estado (CU10, RF07). |
| Observado | subsanar() | Registrado | Documentación subsanada; habilita nueva derivación. |
| Resuelto | Finalización | Final | Estado terminal; rechaza derivaciones adicionales. |

Nota. Elaboración propia. Implementado mediante el patrón State en dominio/estado/.

4.5 Patrones de Diseño Aplicados y Refactoring Evidenciado

Tabla 8

Resumen de patrones de diseño aplicados (Unidad III)

| Patrón | Problema real que resuelve | Principios GRASP / SOLID | Clases participantes |
| --- | --- | --- | --- |
| State | Transiciones permitidas según estado y bloqueo de derivación en Observado/Resuelto. | GRASP: Polymorphism, High Cohesion. SOLID: SRP, OCP. | Expediente, IEstadoExpediente, EstadoRegistrado, EstadoEnTramite, EstadoObservado, EstadoResuelto. |
| Strategy | Reglas configurables y cálculo de plazos hábiles por prioridad o tipo (Seguridad TI). | GRASP: Protected Variations, Polymorphism. SOLID: OCP, SRP. | SelectorEstrategiaDerivacion, IReglaDerivacion, ReglaPorPrioridad, ReglaPorTipo. |
| Observer | Desacople de notificación automática (CU04) y bitácora inmutable (RNF02) al derivar. | GRASP: Low Coupling, Indirection. SOLID: DIP, OCP. | ISujetoDerivacion, PublicadorEventosDerivacion, IObservadorDerivacion, BitacoraAuditoriaObserver, NotificadorBandejaObserver. |

Nota. Elaboración propia basada en Gamma et al. (1994) y Larman (2004).

En comparación con una solución sin patrones (condicionales switch/if en Expediente y DerivacionService e invocaciones directas a bitácora y notificador), la aplicación conjunta de State, Strategy y Observer garantiza extensibilidad ante nuevas directivas normativas y canales de notificación sin modificar el núcleo transaccional (Figuras 14, 15 y 16). Asimismo, la Figura 17 documenta el refactoring aplicado desde el diseño PE1 hacia la arquitectura desacoplada final.

Figura 14

Patrón State instanciado al ciclo de vida del expediente

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 15

Patrón Strategy instanciado a las reglas de derivación y cálculo de plazos

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 16

Patrón Observer instanciado a notificaciones asíncronas y bitácora

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 17

Refactoring Antes / Después sobre DerivacionService, ProveidoDTO y Notificacion

Nota. Elaboración propia. Corrección de smells detectados en PE1 (Rúbrica 5.3).

4.6 Diagrama de Componentes y Despliegue

La Figura 18 detalla los componentes del sistema mediante interfaces provistas (lollipop) y requeridas (socket) en notación UML 2.5.1, en correspondencia directa con el despliegue físico de la Figura 10.

Figura 18

Diagrama de componentes del sistema con interfaces provistas y requeridas

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

5. Arquitectura Web y Prototipo (Fase de Construcción)

5.1 Arquitectura Web Seleccionada

Se adoptó una arquitectura web de cliente ligero (HTML5, módulos JavaScript ES sin frameworks y Tailwind CSS compilado y servido por la propia aplicación, sin CDN ni recursos externos) sobre servidor MVC/API REST en Spring Boot 3.4 con servicios asíncronos internos (Figura 19). Esta elección satisface RNF01/RNF02 (autoridad de seguridad RBAC y bitácora en servidor), RNF06 (despacho asíncrono; medido en ≤ 1,5 s de punta a punta con 50 usuarios simultáneos), RNF08 (pool de hasta 50 hilos y control de concurrencia que garantiza números de proveído únicos y responde 409 ante escrituras simultáneas) y RNF09 (validación reactiva en interfaz). El cliente solo consume la API REST v2 y no contiene reglas de negocio: valida en tiempo real para guiar al usuario (RNF09), pero la autoridad sobre plazos, permisos y estados permanece en el servidor.

Figura 19

Arquitectura web seleccionada trazada a los RNF priorizados del Caso A

Nota. Elaboración propia a partir de ISO/IEC 25010:2011 y Bass et al. (2021).

5.2 Alcance del Prototipo Implementado y Trazabilidad 1:1

El prototipo implementa exclusivamente el vertical slice de CU03: Derivar expediente (junto con CU04 y CU11) utilizando Java 17, Spring Boot 3.4.5, Spring Data JPA (perfil H2 por defecto y Docker Compose con PostgreSQL 15) y pruebas JUnit 5 + JaCoCo 0.8.13. La Tabla 9 acredita la correspondencia 1:1 entre los elementos del diseño y los archivos reales del repositorio. El prototipo no implementa TLS: está diseñado para desplegarse detrás de un proxy inverso que termine TLS 1.3, lo que queda fuera de su alcance. La integridad de los adjuntos sí se verifica: cada adjunto guarda su hash SHA-256 y el sistema lo recalcula sobre el contenido al consultarlo.

Los plazos se cuentan en días hábiles: el calendario laboral excluye sábados, domingos y los feriados nacionales configurados para 2026 y 2027. Por ejemplo, un proveído URGENTE emitido el lunes 7 de diciembre de 2026 vence el jueves 10, porque el 8 y el 9 de diciembre son feriados.

La imagen Docker se construye en dos etapas (compilación con Maven y ejecución con JRE 17 sin privilegios de administrador), expone solo /actuator/health para la verificación de salud y lee las credenciales de PostgreSQL desde variables de entorno. Un flujo de integración continua en GitHub Actions ejecuta mvn verify con Java 17 en cada pull request y publica el reporte de JaCoCo.

Tabla 9

Trazabilidad 1:1 entre clases de diseño y código fuente del prototipo

| Elemento de diseño (Sec. 4.2 / 4.6) | Archivo fuente en 02-prototipo-sgd-otigd | Responsabilidad |
| --- | --- | --- |
| DerivacionController / ProveidoDTO / AuthController | presentacion/DerivacionController.java, ProveidoDTO.java, AuthController.java | Presentación REST + RNF09 |
| DerivacionService / AuthService / ConsultaService | aplicacion/DerivacionService.java, AuthService.java, ConsultaService.java | Aplicación + RBAC 15 min |
| Expediente, Derivacion, Plazo, Notificacion, Usuario, Equipo | dominio/modelo/*.java (14 clases/enums) | Entidades de Dominio |
| IEstadoExpediente + 4 estados concretos | dominio/estado/IEstadoExpediente.java, Estado*.java | Patrón State (RF08) |
| IReglaDerivacion + Selector + ReglaPorPrioridad/Tipo | dominio/reglas/IReglaDerivacion.java, Regla*.java | Patrón Strategy (RF06, RNF11) |
| ISujetoDerivacion + Publicador + IObservadorDerivacion | dominio/eventos/*.java | Patrón Observer (RF09, RNF02) |
| IExpedienteRepository, IBitacora, INotificador, IPlataformaEstadoStub | dominio/puertos/*.java | Puertos DIP (RNF11) |
| ExpedienteRepositoryImpl, BitacoraAuditoria, NotificadorAsincrono, Stubs | infraestructura/**/*.java | Adaptadores JPA, Auditoría, Cola 3x y Stubs |
| InterceptorSesion | presentacion/InterceptorSesion.java | Sesión obligatoria en /api/** (CU11, RNF01) |
| GlobalExceptionHandler, DerivacionResponseDTO | presentacion/GlobalExceptionHandler.java, DerivacionResponseDTO.java | Errores ProblemDetail (RFC 9457) y respuesta 201 con trazabilidad |
| UsuarioBloqueadoException, ExpedienteModificadoException | aplicacion/UsuarioBloqueadoException.java, ExpedienteModificadoException.java | Bloqueo por intentos (423) y conflicto de versión (409) |
| CalendarioLaboral | dominio/reglas/CalendarioLaboral.java | Días hábiles con feriados (RF06) |
| IndicadorVencimiento | dominio/modelo/IndicadorVencimiento.java | Semáforo de plazo de la bandeja |
| Pagina, ResumenExpediente | dominio/puertos/Pagina.java, ResumenExpediente.java | Consultas paginadas y proyección de la lista (RNF07) |
| ContadorProveidoEntity, ContadorProveidoJpaRepository | infraestructura/persistencia/ContadorProveido*.java | Numeración atómica del proveído (RNF08) |

Nota. Elaboración propia. Repositorio: https://github.com/jack-jimenes/dsi-grupo3-tramite-otigd.

5.3 Evidencia de Implementación

El código fuente completo, los scripts Docker y los 18 diagramas (17 en SVG y PNG, y el grafo de flujo de la Figura 18 en PNG) se encuentran publicados en el repositorio público https://github.com/jack-jimenes/dsi-grupo3-tramite-otigd (carpeta 02-prototipo-sgd-otigd/). Las Figuras 20, 21 y 22 muestran la interfaz operativa al inicio, tras una derivación exitosa y durante la simulación del flujo de excepción 7a.

Figura 20

Prototipo vertical en ejecución: bandeja de expedientes ficticios con búsqueda, filtros y detalle de EXP-2026-0001

Nota. Elaboración propia. Captura real en http://localhost:8080 con la sesión de Mesa de Partes.

Figura 21

Derivación exitosa de EXP-2026-0003: proveído PROV-2026-0002 emitido y notificación entregada

Nota. Elaboración propia. Captura real tras ejecutar CU03; el sello del proveído refleja el estado de la notificación (CU04).

Figura 22

Simulación del flujo de excepción 7a: derivación al equipo de Infraestructura y Seguridad con la notificación en cola tras 3 intentos

Nota. Elaboración propia. Captura real con fallo simulado del notificador y modo demostración activo; la derivación se conserva.

La interfaz parte de una pantalla de inicio de sesión (CU11) con bloqueo temporal tras cinco intentos fallidos y un contador de inactividad de 15 minutos que avisa dos minutos antes del cierre. La bandeja permite buscar por número o asunto y filtrar por estado, prioridad y vencimiento; cada expediente muestra su estado y su plazo con icono y texto, y el detalle reúne la hoja de ruta, los proveídos emitidos y los adjuntos con su integridad verificada. La derivación (CU03) se realiza en un panel de dos pasos: el formulario solo ofrece destinatarios y plazos permitidos por las reglas de prioridad y de tipo, y el segundo paso presenta el proveído tal como se emitirá. Tras emitirlo, el sello de recepción del proveído pasa de «Enviando…» a «Entregada» o «En cola de reintento» según el estado real de la notificación (CU04), que el destinatario consulta en «Mis notificaciones». La bitácora de auditoría solo está disponible para Jefatura OTIGD. El cliente cumple WCAG 2.2 AA, funciona desde 360 px de ancho y nunca inserta datos del servidor como HTML, lo que impide la ejecución de código inyectado.

Para la sustentación, un modo demostración activado desde el pie de página abre un panel lateral de trazabilidad técnica, separado de la interfaz del operador. El panel muestra, con datos de la última derivación, la estrategia aplicada (Strategy), la transición de estado (State), los observadores ejecutados (Observer), el tiempo medido frente al límite de 3 s de RNF06, el estado de la notificación asíncrona y el de los stubs de las plataformas del Estado (RNF10), además del interruptor de simulación del flujo 7a para Jefatura OTIGD.

6. Pruebas de Software

6.1 Plan de Pruebas

La estrategia combina pruebas de integración de Caja Negra (partición de equivalencia y análisis de valores límite sobre el endpoint REST de CU03 con MockMvc) y pruebas unitarias de Caja Blanca (cobertura de sentencias, decisiones y caminos con JUnit 5, Mockito y JaCoCo 0.8.13). El criterio de aceptación exige 100 % de los casos aprobados y cobertura de instrucciones ≥ 80 % en el núcleo de dominio y aplicación.

6.2 Casos de Prueba — Caja Negra (CN01–CN14)

Tabla 10

Casos de prueba de Caja Negra (CN01–CN14)

| ID | Entrada / Escenario | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- |
| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 | HTTP 201, En trámite, notif ENTREGADA, bitácora DERIVACION_EXITOSA | HTTP 201, notif ENTREGADA, bitácora DERIVACION_EXITOSA | Pasó |
| CN02 | EXP-2026-0003 (Seguridad), EQUIPO INFRA_SEG (3a), URGENTE, plazo=1 | HTTP 201, ReglaPorTipo, bandeja INFRA_SEG | HTTP 201, bandeja INFRA_SEG (1 notif) | Pasó |
| CN03 | EXP-2026-0001, MUY_URGENTE, plazo=0 (límite inferior) | HTTP 201, plazoAsignadoDias=0 | HTTP 201, plazoAsignadoDias=0 | Pasó |
| CN04 | EXP-2026-0001, NORMAL, plazo=1 (flujo alterno 4a) | HTTP 201, plazoAsignadoDias=1 | HTTP 201, plazoAsignadoDias=1 | Pasó |
| CN05 | EXP-2026-0001, NORMAL, plazo=3 (límite sup. inválido > 2) | HTTP 400 VALIDACION_CAMPOS | HTTP 400 VALIDACION_CAMPOS | Pasó |
| CN06 | EXP-2026-0001, NORMAL, plazo=-1 (límite negativo) | HTTP 400 VALIDACION_CAMPOS | HTTP 400 VALIDACION_CAMPOS | Pasó |
| CN07 | EXP-2026-0001, MUY_URGENTE, plazo=1 (> máx. 0) | HTTP 400 REGLA_DERIVACION | HTTP 400 REGLA_DERIVACION | Pasó |
| CN08 | EXP-2026-0002, destino igual al responsable esp.sistemas (5a) | HTTP 400 REGLA_DERIVACION | HTTP 400 REGLA_DERIVACION | Pasó |
| CN09 | EXP-2026-0004 (Observado, exc. 1b) | HTTP 409 ESTADO_INVALIDO | HTTP 409 ESTADO_INVALIDO | Pasó |
| CN10 | EXP-2026-0005 (Resuelto, exc. 1b) | HTTP 409 ESTADO_INVALIDO | HTTP 409 ESTADO_INVALIDO | Pasó |
| CN11 | Actor unidad.solicitante sin permiso (exc. 2a RNF01) | HTTP 403 + bitácora ACCESO_DENEGADO | HTTP 403 + registro persistido | Pasó |
| CN12 | Expediente inexistente EXP-9999-0000 (exc. 1a) | HTTP 404 EXPEDIENTE_NO_ENCONTRADO | HTTP 404 EXPEDIENTE_NO_ENCONTRADO | Pasó |
| CN13 | Indicaciones vacías "" (exc. 4c RNF09) | HTTP 400 VALIDACION_CAMPOS | HTTP 400 VALIDACION_CAMPOS | Pasó |
| CN14 | Notificador con fallo simulado (exc. 7a) | HTTP 201, derivación conservada, 3 reintentos | HTTP 201, FALLIDA_EN_COLA (3 int.) | Pasó |

Nota. Elaboración propia. Suite CajaNegraDerivacionTest ejecutada sobre Spring Boot Test.

6.3 Casos de Prueba — Caja Blanca

Los casos CB01–CB13 cubren las ramas de decisión en las cuatro clases de State, las estrategias ReglaPorPrioridad/ReglaPorTipo (incluyendo salto de fin de semana; el salto de feriados nacionales se verifica en CAL01–CAL05), la expiración determinística de sesión a los 15 minutos, el rollback ante fallo de persistencia (6a) y el bucle de reintentos de NotificadorAsincrono (Tabla 11 y Figura 23). CB11–CB13 completan los seis caminos base de NotificadorAsincrono.procesarConReintentos(), cuyo grafo de flujo tiene V(G) = 14 − 10 + 2 = 6.

// Fragmento CB05 (DerivacionService.derivarExpediente — garantía mínima 6a):Expediente guardado = repositorio.guardar(expediente);publicadorEventos.notificarObservadores(new EventoExpedienteDerivado(guardado, derivacion, actor, ip, ahora));// Si repositorio.guardar(...) lanza excepción, Spring revierte la BD y notificarObservadores nunca se invoca.

Tabla 11

Casos de prueba de Caja Blanca (CB01–CB13)

| ID | Componente evaluado | Caminos / ramas cubiertas | Estado |
| --- | --- | --- | --- |
| CB01 | EstadoRegistrado / EnTramite / Observado / Resuelto | Transiciones permitidas y excepciones State | Pasó |
| CB02 | Motivos vacíos y FabricaEstadoExpediente | Ramas nulas, vacías y códigos inválidos | Pasó |
| CB03 | ReglaPorPrioridad / ReglaPorTipo | Selección, tope Seguridad TI y días hábiles sin sáb/dom (feriados en CAL01–CAL05) | Pasó |
| CB04 | IReglaDerivacion.validarComun | Proveído nulo, destino vacío, trámite vacío, sin conformidad | Pasó |
| CB05 | DerivacionService (exc. 6a) | Fallo en repositorio.guardar() no invoca Observer | Pasó |
| CB06 | AuthService.validarSesion | Cierre automático al superar 15 min de inactividad | Pasó |
| CB07 | NotificadorAsincrono.procesarConReintentos | Fallo transitorio en intento 1 y entrega en intento 2 | Pasó |
| CB08 | Plazo y DocumentoAdjunto | Ramas próximo a vencer, vencido y hash SHA-256 | Pasó |
| CB09 | PublicadorEventosDerivacion | Suscripción única, nula, notificación y desuscripción | Pasó |
| CB10 | SelectorEstrategiaDerivacion | Lanzamiento de ReglaDerivacionException sin regla aplicable | Pasó |
| CB11 | NotificadorAsincrono.procesarConReintentos | Camino base P2: maxReintentos = 0, no entra al bucle | Pasó |
| CB12 | NotificadorAsincrono.procesarConReintentos | Camino base P3: fallo simulado con un solo intento, queda FALLIDA_EN_COLA y en bitácora | Pasó |
| CB13 | NotificadorAsincrono.procesarConReintentos | Camino base P4: bandeja caída en los 3 intentos (detectó el segundo defecto) | Pasó |

Nota. Elaboración propia. Suites CajaBlancaCoberturaTest (CB01–CB10) y CajaBlancaCaminosBaseTest (CB11–CB13).

Tabla 12

Pruebas complementarias de seguridad, concurrencia, rendimiento y contrato REST

| Suite | Pruebas | Qué verifica |
| --- | --- | --- |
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

Nota. Elaboración propia. 58 pruebas complementarias que, junto con CN01–CN14 y CB01–CB13, suman 85 pruebas ejecutadas con mvn -B clean verify en Java 17.

Figura 23

Evidencia de cobertura real de código medida con JaCoCo 0.8.13

Nota. Elaboración propia. Cobertura total: 95.72 % instrucciones (7763/8110), 96.17 % líneas (1658/1724) y 72.97 % ramas (324/444), con 85 pruebas.

6.4 Resultados y Defectos Encontrados

De los 24 casos ejecutados (14 de Caja Negra y 10 de Caja Blanca), la ejecución inicial registró 23 aprobados y 1 fallo en CN11: el registro ACCESO_DENEGADO de AuthService.autorizar() se revertía por efecto del @Transactional de DerivacionService al lanzarse AccesoDenegadoException. Al anotar BitacoraAuditoria.registrar() con @Transactional(propagation = Propagation.REQUIRES_NEW), se garantizó la persistencia inalterable de la auditoría (RNF02) y la suite completa alcanzó 24/24 casos aprobados sin omisiones.

Posteriormente, al completar los caminos base de NotificadorAsincrono.procesarConReintentos() (V(G) = 14 − 10 + 2 = 6), la prueba CB13 detectó un segundo defecto. Si la bandeja de notificaciones fallaba en todos los intentos, el último reintento volvía a invocar bandeja.recibir() dentro del bloque catch, la excepción escapaba y no se registraba el evento NOTIFICACION_EN_COLA en la bitácora, lo que incumplía el flujo 7a y RNF02. CN14 no lo evidenciaba porque solo activa el fallo simulado. Se protegió esa llamada con un bloque try/catch y la suite de ese momento (14 casos de Caja Negra y 13 de Caja Blanca) alcanzó 27/27 casos aprobados, sin fallos ni omisiones.

Un tercer defecto apareció al escribir la prueba de concurrencia exigida por RNF08 (ConcurrenciaDerivacionTest), que se ejecutó primero contra el código original. Con 50 derivaciones simultáneas, ninguna terminó: cada derivación mantenía abierta su conexión mientras la bitácora pedía una segunda conexión (REQUIRES_NEW) y el pool de HikariCP, de 10 conexiones, quedó bloqueado hasta agotar el tiempo de espera de 30 s. Además, dos usuarios que derivaban el mismo expediente a la vez obtenían un error HTTP 500 en lugar de un conflicto controlado, y el número de proveído se calculaba como el total de derivaciones más uno, sin restricción de unicidad. Se corrigió notificando a los observadores después del commit, numerando con un contador anual bloqueado (PESSIMISTIC_WRITE) y restricción UNIQUE, y agregando bloqueo optimista (@Version) con respuesta 409. Con la corrección, las 50 derivaciones simultáneas terminan con números únicos y el caso de los dos usuarios responde exactamente un éxito y un 409, de forma estable en 5 de 5 ejecuciones.

Para RNF06 se midió el tiempo de punta a punta de la derivación, desde la solicitud hasta que la notificación figura como entregada (RendimientoDerivacionTest, con Awaitility). Sin carga, el peor caso fue 285 ms; con 50 usuarios simultáneos, 1472 ms, en ambos casos por debajo de 3 s. Las 50 derivaciones simultáneas terminaron sin errores y con números de proveído únicos (RNF08). La condición de RNF08 de no superar 20 % de degradación no se pudo verificar en un entorno de pruebas en proceso: el tiempo promedio aumenta porque la numeración atómica serializa las derivaciones, y su medición requiere una prueba de carga sobre el servidor desplegado.

7. Conclusiones y Recomendaciones

Sobre OE1 (Análisis): Se modelaron los procesos AS-IS y TO-BE bajo BPMN 2.0 y se consolidaron 11 requisitos funcionales y 11 no funcionales clasificados según ISO/IEC 25010:2011, cerrando la brecha de trazabilidad documental identificada en los informes de la JNJ.

Sobre OE2 (Diseño): La arquitectura 4+1 (ISO/IEC/IEEE 42010:2011) y el diseño orientado a objetos en UML 2.5.1 integraron de manera coherente los patrones State, Strategy y Observer, corrigiendo inconsistencias previas en multiplicidades, DTOs y artefactos físicos.

Sobre OE3 (Implementación): El prototipo vertical de CU03 en Spring Boot 3.4 / Java 17 acreditó trazabilidad 1:1 clase por clase frente al diagrama de clases y al de componentes, manteniendo las plataformas estatales como stubs sin incurrir en sobre-alcance.

Sobre OE4 (Pruebas): La verificación automatizada de 85 casos (14 de Caja Negra, 13 de Caja Blanca y 58 complementarias) con JaCoCo alcanzó 95.72 % de cobertura de instrucciones, permitió detectar y corregir tres defectos reales (el rollback transaccional en BitacoraAuditoria, la pérdida del registro cuando la bandeja fallaba en todos los reintentos y el agotamiento del pool de conexiones con derivaciones simultáneas), validó la resiliencia ante fallos del canal de notificaciones (flujo 7a) y midió RNF06 por debajo de 3 s con 50 usuarios simultáneos.

Como recomendaciones técnicas para la evolución posterior del proyecto, se sugiere: (a) adaptar las denominaciones del módulo de configuración cuando concluya la implementación del nuevo ROF 2026 hacia la Oficina General de Tecnologías de la Información (Resolución N.° 011-2026-P-JNJ), y (b) reemplazar los adaptadores de PlataformasEstadoStub por clientes HTTPS autenticados con certificados institucionales al habilitar la interoperabilidad real con PIDE y SGD PERÚ (D.S. N.° 098-2025-PCM).

8. Lecciones Aprendidas (Retrospectiva Ágil AUP)

Qué funcionó bien: El enfoque iterativo de AUP permitió reutilizar los artefactos de Inicio y Elaboración sin reescribir desde cero, mientras que la separación estricta de puertos en el dominio facilitó probar State, Strategy y Observer de forma aislada.

Qué se haría distinto: Definir desde la fase de Elaboración un diccionario único de nombres de clases y artefactos habría evitado discordancias tempranas en la Vista Física y en las propiedades de Notificacion y ProveidoDTO.

Ajustes al proceso del equipo: Incorporar pruebas de Caja Negra de borde transaccional (como el rollback de auditoría detectado en CN11) desde las primeras iteraciones de Construcción y mantener un repositorio único con guías claras para revisión colaborativa.

9. Referencias Bibliográficas

Ambler, S. W. (2005). The Agile Unified Process (AUP). Ambysoft.

Bass, L., Clements, P., & Kazman, R. (2021). Software architecture in practice (4.ª ed.). Addison-Wesley.

Beck, K., Beedle, M., van Bennekum, A., Cockburn, A., Cunningham, W., Fowler, M., Grenning, J., Highsmith, J., Hunt, A., Jeffries, R., Kern, J., Marick, B., Martin, R. C., Mellor, S., Schwaber, K., Sutherland, J., & Thomas, D. (2001). Manifesto for Agile Software Development. Agile Alliance.

Decreto Legislativo N.° 1412: Decreto Legislativo que aprueba la Ley de Gobierno Digital. (2018, 13 de septiembre). El Peruano.

Decreto Supremo N.° 006-2026-JUS: Texto Único Ordenado de la Ley N.° 27444, Ley del Procedimiento Administrativo General. (2026, 30 de abril). El Peruano.

Decreto Supremo N.° 029-2021-PCM: Reglamento del Decreto Legislativo N.° 1412, Ley de Gobierno Digital. (2021, 19 de febrero). El Peruano.

Decreto Supremo N.° 098-2025-PCM: Decreto Supremo que modifica el Reglamento de la Ley de Gobierno Digital. (2025, 31 de julio). El Peruano.

Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). Design patterns: Elements of reusable object-oriented software. Addison-Wesley.

International Organization for Standardization & International Electrotechnical Commission. (2011). Systems and software engineering — Systems and software quality requirements and evaluation (SQuaRE) — System and software quality models (ISO/IEC 25010:2011).

International Organization for Standardization, International Electrotechnical Commission & Institute of Electrical and Electronics Engineers. (2011). Systems and software engineering — Architecture description (ISO/IEC/IEEE 42010:2011).

Junta Nacional de Justicia. (2025a). Informe anual JNJ 2024.

Junta Nacional de Justicia. (2025b). Plan de Gobierno y Transformación Digital 2025-2027 (Resolución N.° 087-2025-P-JNJ).

Junta Nacional de Justicia. (2026, 20 de abril). Concurso Público de Méritos N.° 004-2026-CP-JNJ.

Kruchten, P. B. (1995). Architectural blueprints — The "4+1" view model of software architecture. IEEE Software, 12(6), 42–50.

Larman, C. (2004). Applying UML and patterns: An introduction to object-oriented analysis and design and iterative development (3.ª ed.). Prentice Hall.

Ley N.° 29733: Ley de Protección de Datos Personales. (2011, 3 de julio). El Peruano.

Ley N.° 30916: Ley Orgánica de la Junta Nacional de Justicia. (2019, 19 de febrero). El Peruano.

Object Management Group. (2013). Business Process Model and Notation (BPMN), Version 2.0.2.

Object Management Group. (2017). OMG Unified Modeling Language (UML), Version 2.5.1.

Resolución de Dirección General N.° 166-2026-DG-JNJ: Directiva para la Gestión Documental en la Junta Nacional de Justicia. (2026, 23 de septiembre). Junta Nacional de Justicia.

Resolución N.° 011-2026-P-JNJ: Reglamento de Organización y Funciones de la Junta Nacional de Justicia. (2026, 4 de febrero). El Peruano.

Anexos

Anexo A. Repositorio Público y Comandos de Reproducción

Repositorio oficial del Grupo 3: https://github.com/jack-jimenes/dsi-grupo3-tramite-otigd

# 1. Ejecutar pruebas (Caja Negra + Caja Blanca) y reporte JaCoCo:cd 02-prototipo-sgd-otigdmvn clean test jacoco:report# 2. Arrancar prototipo vertical en modo H2 (cero configuración):mvn spring-boot:run   # Abrir http://localhost:8080# 3. Despliegue en contenedores con PostgreSQL 15 (la imagen se compila sola; las claves van en .env):cp .env.example .env && docker compose up --build

Anexo B. Extracto de Implementación de Patrones y Corrección de Auditoría

// BitacoraAuditoria.java — Propagación REQUIRES_NEW para preservar auditoría RNF02@Override@Transactional(propagation = Propagation.REQUIRES_NEW)public RegistroAuditoria registrar(RegistroAuditoria registro) {    return toDomain(jpa.save(new RegistroAuditoriaEntity(...)));}
