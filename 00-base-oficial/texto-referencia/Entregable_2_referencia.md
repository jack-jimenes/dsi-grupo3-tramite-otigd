# Entregable 2 — PE1: Diseño Lógico del Sistema (Referencia Extraída)

> Texto extraído automáticamente del archivo `.docx` original en `00-base-oficial/` para facilitar lectura rápida y revisión por agentes.

Universidad Nacional Mayor de San Marcos

Facultad de Ingeniería de Sistemas e Informática

> *[Imagen embebida]* [IMG style=Normal] ['media/image9.png'] | text=

“ENTREGABLE 2: PE1 - Diseño lógico del sistema”

Curso:

Diseño de Sistemas de Información

Docente:

Andrade Mogollon, Teodoro 

Grupo 3:

Carrasco Farroñan Wilson Oswaldo

Arias Mandarachi Bastian

Peña Torres Adan Imanol

Yucra Tintaya, Anthony Josue

Jimenes Trujillo, Jack Bryan

Quispe Mejía, Ricardo Antonio 

Ciclo:

VI ciclo

Lima 2026 - II

Diseño Lógico del Sistema de Gestión de Trámite Documentario: Oficina de Tecnologías de la Información y Gobierno Digital de la Junta Nacional de Justicia

1. Introducción

Este documento presenta el diseño lógico del Sistema de Gestión de Trámite Documentario para la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia (JNJ). El sistema busca que cada solicitud tecnológica dirigida a la OTIGD se tramite como un expediente con un estado definido, un responsable asignado, un plazo de atención controlado y un historial de derivaciones, y que el destinatario reciba un aviso automático cuando se le deriva un expediente.

El diseño parte del problema, de los requisitos funcionales (RF01 a RF11) y no funcionales (RNF01 a RNF11) y del alcance definidos en el informe de la organización, y se desarrolla en la fase de Elaboración del Agile Unified Process (Ambler, 2005). Se mantienen las condiciones de ese informe: el escenario de solicitudes tecnológicas es simulado, el caso de uso crítico es derivar un expediente a un área responsable y notificar automáticamente al destinatario, y las plataformas del Estado se representan con componentes simulados.

Después de esta introducción, la sección 2 completa el análisis con el modelo de casos de uso, que identifica quiénes usan el sistema y qué hacen con él, y con el modelo de dominio, que representa los conceptos del negocio. La sección 3 describe el diseño: la arquitectura de software en vistas 4+1 (Kruchten, 1995), documentada según la norma ISO/IEC/IEEE 42010 (International Organization for Standardization [ISO] et al., 2011), el diagrama de clases de diseño, el diagrama de secuencia del caso de uso crítico y el diagrama de estados del expediente. Los diagramas siguen UML 2.5.1 (Object Management Group [OMG], 2017). 

2. Análisis (Fase de Inicio)

2.1 Modelo de Casos de Uso

Actores y Casos de Uso Identificados

Los actores se tomaron de los carriles del proceso actual descrito en la sección 2.2 del informe de la organización (unidad solicitante, Mesa de Partes, Jefatura de la OTIGD y equipo de la OTIGD) y se entienden como roles, no como personas. Los casos de uso se derivaron de los requisitos funcionales y se nombran con un verbo en infinitivo seguido de un objeto. La Tabla 1 presenta la propuesta inicial y la Figura 1 las relaciones entre ellos.

Tabla 1

Casos de uso del sistema de gestión de trámite documentario


| Código | Caso de uso | Actor principal | Relación | Requisitos |
| --- | --- | --- | --- | --- |
| CU01 | Registrar expediente | Operador de Mesa de Partes | Incluye CU02 y CU11 | RF01 |
| CU02 | Clasificar expediente | Operador de Mesa de Partes | «include» desde CU01 | RF02 |
| CU03 | Derivar expediente (crítico) | Operador de Mesa de Partes; Jefatura de la OTIGD; Equipo de la OTIGD | Incluye CU04 y CU11 | RF03, RF05, RF06 |
| CU04 | Notificar al destinatario | Servicio de notificaciones | «include» desde CU03 | RF09, RNF06 |
| CU05 | Actualizar estado de atención | Equipo de la OTIGD | Incluye CU11; la especializan CU06 y CU07 | RF05, RF08 |
| CU06 | Observar expediente | Operador de Mesa de Partes; Equipo de la OTIGD | Especializa CU05 | RF10 |
| CU07 | Resolver expediente | Equipo de la OTIGD | Especializa CU05 | RF11 |
| CU08 | Consultar estado de expediente | Unidad solicitante; usuarios internos | Incluye CU11 | RF04 |
| CU09 | Consultar historial de actuaciones | Usuarios internos | «extend» sobre CU08 | RF05 |
| CU10 | Controlar plazos y generar alertas | Temporizador del sistema | Iniciado por el tiempo | RF06, RF07 |
| CU11 | Autenticar usuario | Todos los usuarios | «include» desde los demás | RNF01 |

Nota. Elaboración propia a partir del proceso actual y de los requisitos del informe de la organización. Propuesta inicial sujeta a validación del equipo.

Figura 1

Diagrama de casos de uso del sistema

> *[Imagen embebida]* [IMG style=Normal] ['media/image1.png'] | text=

Nota. Elaboración propia con StarUML. Notación UML 2.5.1 (OMG, 2017) 

El diagrama muestra once casos de uso y siete actores. Los roles internos (Operador de Mesa de Partes, Jefatura de la OTIGD y Equipo de la OTIGD) especializan al actor Usuario interno, porque comparten la derivación y las consultas de expedientes. La unidad solicitante es un actor aparte, porque solo consulta el estado de los expedientes que presentó. El Servicio de notificaciones y el Temporizador del sistema son actores de apoyo: representan un sistema y el paso del tiempo.

Se usó «include» para el comportamiento obligatorio y repetido. Los casos de uso que requieren sesión incluyen Autenticar usuario (CU11); Registrar expediente incluye Clasificar expediente (CU02), porque ningún expediente se registra sin tipo y prioridad; y Derivar expediente incluye Notificar al destinatario (CU04), porque el aviso se genera siempre (RF09). Se usó «extend» en Consultar historial de actuaciones (CU09), que amplía a Consultar estado de expediente (CU08) solo cuando el usuario decide ver el historial. Por último, Observar expediente (CU06) y Resolver expediente (CU07) especializan a Actualizar estado de atención (CU05), porque son dos formas concretas de cambiar el estado (RF10 y RF11) dentro de las transiciones permitidas que exige el RF08.

Selección del Caso de Uso Crítico

Se propone como caso de uso crítico Derivar expediente (CU03), por su cobertura arquitectónica, su riesgo técnico y su criticidad para el negocio. En el proceso actual es la actividad que enlaza los carriles de Mesa de Partes, la Jefatura y el equipo de la OTIGD (asignar prioridad y derivar; revisar y asignar equipo). Involucra el control de acceso por rol (RNF01), deja registro en la bitácora de auditoría (RNF02), establece el plazo de atención (RF06), actualiza el historial (RF05) y dispara la notificación al destinatario. Además coincide con el caso de uso que el alcance del proyecto define para el prototipo vertical: derivar un expediente a un área responsable y notificar automáticamente al destinatario.

Especificación del Caso de Uso Crítico

La Tabla 2 especifica el caso de uso crítico, con los interesados y las garantías mínima y de éxito además del flujo. El paso 3 del flujo básico recoge los datos que la Directiva para la Gestión Documental exige en un proveído: destino, trámite, prioridad, indicaciones y plazo máximo de atención (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026, p. 11). Los plazos máximos según la prioridad son los adoptados como supuesto en la sección 1.4 del informe de la organización.

Tabla 2

Especificación del caso de uso CU03: Derivar expediente


| Elemento | Descripción |
| --- | --- |
| Nombre del CU | CU03 Derivar expediente |
| Actores | Principal: usuario con permiso de derivación (Operador de Mesa de Partes, Jefatura de la OTIGD o Equipo de la OTIGD). De apoyo: Servicio de notificaciones. |
| Interesados e intereses | Destinatario (Jefatura o equipo): recibir el expediente con indicaciones y plazo claros. Unidad solicitante: conocer el estado y el plazo de su solicitud. OTIGD: mantener la trazabilidad, cumplir los plazos y contar con un registro de auditoría completo. |
| Precondición | El usuario está autenticado con un rol que permite derivar (CU11). El expediente está registrado y clasificado con tipo y prioridad (CU01, CU02) y se encuentra en estado «Registrado» o «En trámite». |
| Reglas de Negocio | Plazo máximo de atención según la prioridad: muy urgente, en el día; urgente, 1 día hábil; normal, 2 días hábiles (sección 1.4 del informe de la organización, supuesto 2). El plazo propuesto puede reducirse, pero no superar el máximo de la prioridad. Un expediente observado o resuelto no se deriva. La conformidad del proveído se simula, sin firma digital. |
| Flujo básico | 1. El usuario busca el expediente y el sistema muestra sus datos y su estado actual. 2. El usuario elige la opción de derivar. 3. El sistema solicita los datos del proveído: destino, trámite, prioridad, indicaciones y plazo máximo de atención, que propone según la prioridad. 4. El usuario ingresa los datos y confirma el proveído (la conformidad se simula, sin firma digital). 5. El sistema valida los datos y calcula la fecha de vencimiento. 6. El sistema registra la derivación, asigna al destinatario, cambia el estado a «En trámite» y guarda la actuación en el historial. 7. El sistema genera la notificación interna al destinatario (CU04), con identificador, origen, destino, prioridad y plazo, y registra la operación en la bitácora de auditoría. 8. El sistema muestra la confirmación al usuario. |
| Flujos alternos | 3a. El destino es un equipo y no una persona: el sistema asigna el expediente a la bandeja del equipo y continúa en el paso 4. 3b. El equipo que atiende requiere el apoyo de otro equipo: el destino es la Jefatura de la OTIGD, que reasigna el expediente, y el flujo continúa en el paso 4. 3c. El usuario cambia la prioridad del expediente: el sistema recalcula el plazo máximo, registra el cambio en el historial y continúa en el paso 4. 4a. El usuario fija un plazo menor al propuesto: el sistema lo acepta y continúa en el paso 5. 4b. El usuario cancela: el sistema descarta los datos, el expediente no cambia y el caso de uso termina. |
| Flujos de excepción | 1a. El identificador no existe: el sistema informa el error y vuelve al paso 1. 1b. El expediente está «Observado» o «Resuelto»: el sistema informa que no puede derivarse y el caso de uso termina. 2a. El usuario no tiene permiso para derivar: el sistema niega la acción, registra el intento en la bitácora y el caso de uso termina. 4c. Faltan datos obligatorios o son inconsistentes: el sistema marca los campos en tiempo real (RNF09) y no permite confirmar. 5a. El destino es el responsable actual o el plazo supera el máximo de la prioridad: el sistema rechaza el dato, indica el motivo y vuelve al paso 4. 6a. Falla el guardado: el sistema revierte la operación, informa el error y no notifica; el caso de uso termina. 7a. El Servicio de notificaciones no responde: la derivación se mantiene, la notificación queda en cola para reintento, el incidente se registra y el flujo continúa en el paso 8. En cualquier paso: si la sesión supera 15 minutos de inactividad (RNF01), el sistema la cierra y descarta lo no confirmado. . |
| Garantía mínima | Nunca queda una derivación a medias: si el caso de uso falla, el expediente conserva su destinatario, su plazo y su estado anteriores, y el intento queda en la bitácora. |
| Postcondición (garantía de éxito) | El expediente queda asignado al destinatario con plazo vigente y estado «En trámite»; la derivación consta en el historial y en la bitácora, y se emitió la notificación al destinatario |
| Requisitos especiales | Funcionales: RF03, RF05, RF06 y RF09. Especiales: RNF01 (autenticación, acceso por rol y sesión de 15 minutos), RNF02 (bitácora del 100 % de las operaciones), RNF06 (derivación y notificación en máximo 3 s) y RNF09 (validaciones en tiempo real). |

Nota. Elaboración propia a partir de los requisitos y del alcance del informe de la organización y de la Resolución de Dirección General N.° 166-2026-DG-JNJ (2026). 

Trazabilidad con los Requisitos

La Tabla 3 relaciona cada requisito funcional con los casos de uso que lo cubren, para comprobar que ninguno quedó sin atender.

Tabla 3

Trazabilidad entre requisitos funcionales y casos de uso


| Código | Requisito (síntesis) | Casos de uso |
| --- | --- | --- |
| RF01 | Registrar expedientes con identificador único | CU01 |
| RF02 | Clasificar por tipo de solicitud y prioridad | CU02 (incluido en CU01) |
| RF03 | Derivar a usuarios o equipos responsables | CU03 |
| RF04 | Consultar el estado mediante el identificador | CU08 |
| RF05 | Historial de derivaciones y actuaciones | CU03, CU05, CU09 |
| RF06 | Establecer y controlar plazos de atención | CU03 (establece), CU10 (controla) |
| RF07 | Alertas por vencimiento próximo o vencido | CU10 |
| RF08 | Actualizar el estado respetando las transiciones permitidas | CU05 |
| RF09 | Notificación interna automática al derivar | CU04 (desde CU03) |
| RF10 | Observar un expediente registrando el motivo | CU06 |
| RF11 | Resolver un expediente registrando el resultado | CU07 |

Nota. Elaboración propia a partir de los requisitos del informe de la organización.

Especificación Resumida de Otros Casos de Uso

Además del caso de uso crítico, se especifican en formato resumido Registrar expediente (CU01), donde se origina todo expediente, y Consultar estado de expediente (CU08), que usa la unidad solicitante.

CU01 Registrar expediente. Actor: Operador de Mesa de Partes. Objetivo: registrar un expediente tecnológico presentado por una unidad solicitante, con identificador único, tipo y prioridad, para dejarlo listo para su derivación (RF01 y RF02). Precondición: el operador está autenticado (CU11).

Flujo principal: (1) el operador elige registrar un expediente; (2) el sistema solicita la unidad solicitante, el asunto y los documentos adjuntos; (3) el operador ingresa los datos y adjunta los archivos, y el sistema valida los campos en tiempo real; (4) el sistema pide el tipo de solicitud y la prioridad —muy urgente, urgente o normal— (CU02); (5) el sistema genera el identificador único, calcula el código de integridad de los adjuntos y guarda el expediente en estado «Registrado»; (6) el sistema anota la operación en el historial y en la bitácora, y muestra el identificador al operador.

Alternos y excepciones: (6a) si al revisar la documentación el operador detecta que está incompleta, observa el expediente (CU06) y este pasa a «Observado»; (3a) si faltan datos obligatorios, el sistema marca los campos y no registra; (3b) si un adjunto no es válido, el sistema lo rechaza e indica el motivo; (5a) si falla el guardado, el sistema revierte la operación y no genera el identificador. Postcondición: el expediente queda registrado, clasificado y en estado «Registrado».

CU08 Consultar estado de expediente. Actores: unidad solicitante y usuarios internos. Objetivo: conocer el estado actual de un expediente a partir de su identificador (RF04). Precondición: el usuario está autenticado (CU11). Regla: la unidad solicitante solo puede consultar los expedientes que presentó (RNF01).

Flujo principal: (1) el usuario elige consultar el estado; (2) el sistema solicita el identificador del expediente; (3) el usuario lo ingresa; (4) el sistema comprueba que el usuario tenga permiso sobre ese expediente y lo busca; (5) el sistema muestra el estado, el destinatario actual, la prioridad, el plazo con su fecha de vencimiento y la fecha del último movimiento; (6) opcionalmente, el usuario pide ver el historial de actuaciones (CU09).

Alternos y excepciones: (3a) si el identificador no existe o es inválido, el sistema informa el error y vuelve al paso 2; (4a) si el usuario no tiene permiso sobre el expediente, el sistema niega la consulta y registra el intento en la bitácora (RNF02). Requisito especial: respuesta en máximo 2 s (RNF07). Postcondición: se muestra el estado sin modificar el expediente.

2.2 Modelo de Dominio

El modelo de dominio muestra los conceptos del problema y sus relaciones, sin métodos ni detalles de implementación (Larman, 2004). Se obtuvo de los sustantivos del proceso actual y de los requisitos RF01 a RF11. La Tabla 4 reúne las clases conceptuales candidatas y la Figura 2 el diagrama resultante.

Tabla 4

Clases conceptuales candidatas del dominio


| Clase | Descripción | Origen |
| --- | --- | --- |
| Expediente | Solicitud tecnológica registrada y tramitada; tiene identificador único, fecha de registro, asunto y estado | RF01, RF04 |
| Unidad solicitante | Área de la JNJ que presenta la solicitud tecnológica | RF01 |
| Tipo de solicitud | Categoría del trámite, por ejemplo cambio de software, de infraestructura, de seguridad o soporte técnico | RF02 |
| Prioridad | Nivel de urgencia del expediente: muy urgente, urgente o normal (sección 1.4, supuesto 2) | RF02 |
| Derivación | Acto de asignar el expediente a un destino con trámite, prioridad, indicaciones y plazo (proveído) | RF03, RF05 |
| Actuación | Registro de lo realizado sobre el expediente; conforma el historial | RF05 |
| Observación | Motivo por el cual se observa un expediente | RF10 |
| Resultado de atención | Resultado registrado al resolver el expediente | RF11 |
| Plazo de atención | Fecha límite de atención, fijada según la prioridad | RF06 |
| Alerta | Aviso por plazo próximo a vencer o vencido | RF07 |
| Notificación | Aviso interno al destinatario cuando se le deriva un expediente, con identificador, origen, destino, prioridad y plazo | RF09, RNF06 |
| Usuario y Rol | Persona con cuenta y perfil de permisos | RNF01 |
| Equipo | Equipo de la OTIGD: Sistemas, Infraestructura y Seguridad de la Información, o Soporte Técnico | RF03 |
| Documento adjunto | Archivo PDF anexo al expediente, con su código de integridad | RNF03 |
| Registro de auditoría | Entrada de la bitácora con usuario, fecha, hora, dirección de red y acción | RNF02 |

Nota. Elaboración propia a partir de los requisitos y de la estructura de la OTIGD descritos en el informe de la organización.

Figura 2

Modelo de dominio del sistema de gestión de trámite documentario

> *[Imagen embebida]* [IMG style=Normal] ['media/image3.png'] | text=

Asociaciones y justificación de multiplicidades:

Cada Expediente pertenece a una única (1) UnidadSolicitante, la cual puede haber iniciado cero o múltiples (0..*) solicitudes, y se clasifica bajo un único (1) TipoSolicitud que admite varias (0..*) instancias asociadas. Para respaldar el requerimiento tecnológico, el expediente incorpora obligatoriamente al menos un (1..*) DocumentoAdjunto en PDF (donde cada archivo es exclusivo de ese trámite, 1), suma al menos una (1..*) Actuacion que registra cronológicamente su historial institucional, y origina una o más (1..*) derivaciones formales (Derivacion) hacia un Usuario responsable (1), quien a su vez puede acumular varias asignaciones (0..*) y pertenece a un único (1) Equipo de la OTIGD. En cuanto a las reglas del caso crítico (CU03) y el control temporal, cada Derivacion dispara de forma obligatoria y directa una única (1) Notificacion a la bandeja del destinatario, mientras que el expediente se vincula de cero a muchas (0..*) alertas (Alerta), generadas por el sistema únicamente si el trámite entra en riesgo de vencer o supera su plazo normativo.

3. Diseño (Fase de Elaboración)

3.1 Arquitectura de Software: Vista 4+1

La arquitectura se documenta con el modelo de vistas 4+1 de Kruchten (1995) y se organiza según la norma ISO/IEC/IEEE 42010 (ISO et al., 2011), que pide asociar cada vista con los interesados y las preocupaciones a los que responde. La Tabla 5 resume esa asociación. 

Tabla 5

Vistas de la arquitectura, preocupaciones e interesados


| Vista | Preocupación que atiende | Interesados | Diagrama principal |
| --- | --- | --- | --- |
| Lógica | Funcionalidad que ofrece el sistema; organización en capas y clases | Operadores de Mesa de Partes, unidades solicitantes y equipo de Sistemas de la OTIGD | Paquetes y clases |
| Procesos | Concurrencia, comunicación en ejecución y desempeño | Equipos de Sistemas e Infraestructura de la OTIGD | Actividades o secuencia |
| Desarrollo | Organización de módulos y capas para el equipo de desarrollo | Equipo de Sistemas y Jefatura de la OTIGD | Paquetes y componentes |
| Física | Nodos, redes y despliegue; disponibilidad, seguridad y capacidad | Equipos de Infraestructura y Seguridad de la OTIGD | Despliegue |
| Escenarios (+1) | Comprobar que las cuatro vistas colaboran en un caso de uso | Jefatura de la OTIGD, Mesa de Partes, unidades solicitantes y equipos de la OTIGD | Caso de uso y secuencia |

Nota. Elaboración propia a partir de Kruchten (1995) y de ISO et al. (2011). 

Requisitos de Calidad y Decisiones Arquitectónicas

Las vistas deben ser coherentes con los requisitos no funcionales del informe de la organización, que se identifican con su código y su característica de calidad según la norma ISO/IEC 25010 (ISO & International Electrotechnical Commission [IEC], 2011). La Tabla 6 vincula cada requisito con una decisión o táctica arquitectónica, en el sentido de Bass et al. (2012), y con la vista donde se refleja. 

Tabla 6

Requisitos no funcionales y decisiones arquitectónicas propuestas


| Requisito | Decisión o táctica propuesta | Vistas |
| --- | --- | --- |
| RNF01 Seguridad: autenticación, acceso por rol y sesión de 15 min | Autenticar y autorizar actores; limitar el acceso por rol; cerrar sesiones inactivas | Lógica y desarrollo |
| RNF02 Seguridad: bitácora inalterable | Mantener una pista de auditoría que registre todas las operaciones y no pueda modificarse (bitácora de auditoría protegida en la base de datos) | Lógica y física |
| RNF03 Seguridad: cifrado e integridad | Cifrar los datos en tránsito y verificar la integridad de los adjuntos con un código hash | Física |
| RNF04 Fiabilidad: disponibilidad | Separar el servidor de aplicaciones y la base de datos en nodos independientes; la redundancia queda como diseño futuro | Física |
| RNF05 Fiabilidad: recuperación | Respaldos periódicos y restauración ante fallas | Física |
| RNF06 Eficiencia de desempeño: derivación y notificación en 3 s | Desacoplar la notificación de la derivación con un aviso asíncrono a la bandeja del destinatario | Procesos, lógica y física |
| RNF07 Eficiencia de desempeño: consultas en 2 s | Atender las consultas por identificador con un conjunto de hilos (concurrencia) | Procesos |
| RNF08 Eficiencia de desempeño: 50 usuarios | Introducir concurrencia con un conjunto de hilos que atienda solicitudes en paralelo | Procesos y física |
| RNF09 Usabilidad: protección contra errores | Separar la interfaz de la lógica de negocio y validar los formularios en tiempo real | Lógica |
| RNF10 Compatibilidad: interoperabilidad | Exponer servicios web con estándares abiertos como interfaz estable; representar las plataformas del Estado con componentes simulados | Desarrollo y física |
| RNF11 Mantenibilidad: modularidad | Capas y módulos con dependencias hacia interfaces; dependencias del dominio hacia abstracciones, no hacia detalles de infraestructura | Lógica y desarrollo |

Nota. Elaboración propia a partir de los requisitos y objetivos del informe de la organización y del catálogo de tácticas de Bass et al. (2012).

Vista Lógica

La vista lógica organiza el sistema en capas de presentación, aplicación, dominio e infraestructura, junto con un servicio de notificaciones, y hace que las dependencias apunten hacia interfaces, como exigen el RNF11 y el objetivo específico 2 del informe de la organización. Muestra los subsistemas y las clases principales que soportan los requisitos funcionales.

Figura 3

Vista lógica: capas y paquetes del sistema

> *[Imagen embebida]* [IMG style=Normal] ['media/image5.png'] | text=

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017) 

El sistema se organiza en cuatro capas y un servicio de notificaciones. La capa de presentación contiene la interfaz web. La capa de aplicación tiene los servicios de los casos de uso (ExpedienteService, DerivacionService, EstadoService, ConsultaService, PlazoService y AuthService). La capa de dominio reúne las entidades y las interfaces IExpedienteRepository, IBitacora e INotificador. La capa de infraestructura implementa esas interfaces e incluye los componentes simulados de las plataformas del Estado.

Las dependencias van hacia interfaces para que los servicios no dependan de detalles como la base de datos o el envío de avisos, y estos se puedan cambiar sin tocar la lógica del negocio (RNF11). Cada RF01 a RF11 tiene un servicio que lo soporta, y los nombres coinciden con el diagrama de clases de diseño (3.2).

Vista de Procesos

La vista de procesos describe lo que ocurre en ejecución: la atención simultánea de solicitudes (RNF08), el envío asíncrono de la notificación al destinatario (RNF06), las consultas de estado (RNF07) y la revisión periódica de plazos que genera las alertas (RF07).

Figura 4

Vista de procesos: concurrencia y comunicación en ejecución

> *[Imagen embebida]* [IMG style=Normal] ['media/image4.png'] | text=

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Mecanismos de concurrencia y decisiones arquitectónicas:

La arquitectura en tiempo de ejecución articula tres componentes coordinados:

Pool de Hilos Web (RNF08 / RNF07): El servidor trabaja con un conjunto de hilos de trabajo (Thread Pool), para gestionar asincrónicamente las peticiones HTTP. Esto permite soportar hasta 50 usuarios concurrentes simultáneos. Por otro lado, garantiza que las consultas por identificador sean inferiores a 2 segundos (en condiciones normales de red).

Desacoplamiento Asíncrono de Notificaciones (RNF06): Al ejecutar el caso de uso crítico Derivar expediente (CU03), el hilo transaccional persiste el proveído en la base de datos, publica el evento ligero ExpedienteDerivado en un bus de eventos en memoria y devuelve inmediatamente la confirmación HTTP 200 al cliente en menos de 3 segundos. Un hilo consumidor secundario (Notification Worker) toma el mensaje de la cola en segundo plano y actualiza la bandeja receptora, aislando la lógica de negocio ante eventuales demoras en la mensajería.

Control Temporizado de Plazos (RF07 / CU10): Un servicio temporizado en segundo plano (Cron Job / Timer Scheduler) se ejecuta de forma periódica al iniciar la jornada administrativa (08:00 h). Escanea los expedientes activos en estado «En trámite», computa los días restantes contra la fecha límite y genera de forma automática registros de Alerta en las bandejas institucionales para aquellos expedientes próximos a vencer o caducados.

Vista de Desarrollo

La vista de desarrollo muestra cómo se organizan los módulos y las capas desde la perspectiva del equipo que programa: qué paquetes existen, qué dependencias se permiten y cómo se estructura el repositorio, de modo que el prototipo vertical cruce las capas de presentación, lógica de negocio y persistencia y que un cambio quede acotado a un módulo (RNF11).

Figura 5

Vista de desarrollo: módulos, capas y dependencias permitidas

> *[Imagen embebida]* [IMG style=Normal] ['media/image7.png'] | text=

Nota. Elaboración propia. Notación UML con estereotipos de perfil de arquitectura («layer», «simulado»).

El repositorio se divide en cinco módulos: presentacion, aplicacion, dominio, infraestructura y configuracion. La capa superior usa a la inferior y nunca al revés. Infraestructura depende del dominio porque implementa sus interfaces, pero el dominio no depende de infraestructura.

Para agregar una nueva regla de derivación solo se crea una clase que implemente IReglaDerivacion en dominio/reglas y se registra en configuracion. DerivacionService no cambia (RNF11).

Vista Física

La vista física muestra los nodos donde se despliega el sistema y cómo se comunican: el cliente web, el servidor de aplicaciones (que integra internamente el worker asíncrono de notificaciones) y el servidor de base de datos, con comunicación cifrada (RNF03) y servicios web (RNF10). Las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y SGD PERÚ) se representan con componentes simulados, como establece el alcance del proyecto.

Figura 6

Vista física: nodos, artefactos y protocolos de comunicación

> *[Imagen embebida]* [IMG style=Normal] ['media/image6.png'] | text=

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017) con estereotipos de perfil de arquitectura («device», «execution environment», «simulado»).

Fundamentación de la Topología de Nodos y Decisiones sobre el Despliegue

1. Cifrado e Integridad de la Información Transmitida (RNF03): El intercambio de datos entre la Estación del Usuario (Navegador Web) y la Capa de Servicios de Aplicación se gestiona mediante el protocolo seguro HTTPS con TLS 1.3 (Puerto 443). Se asegura la confidencialidad de la documentación interna y la inalterabilidad de los expedientes adjuntos en PDF mediante la verificación automática de sumas de comprobación SHA-256 durante su recepción.

2. Continua Disponibilidad y Aislamiento de Contingencias (RNF04): El Servidor de Aplicaciones se implementa sobre contenedores aislados mediante Docker, desacoplado del motor de la base de datos relacional. Esta distribución física elimina puntos únicos de fallo y facilita el escalado horizontal mediante la incorporación de un balanceador de carga Nginx.

3. Plan de Resguardo y Restauración Institucional (RNF05): El Servidor de Base de Datos PostgreSQL 15 permanece vinculado a una unidad de almacenamiento de seguridad. Una rutina automatizada en horario nocturno ejecuta respaldos completos (.pgdump) que se conservan por 30 días, asegurando la continuidad operativa frente a incidentes en la infraestructura física.

4. Concurrencia Simulada y Rendimiento Asíncrono (RNF08, RNF06): El Servidor de Aplicaciones gestiona un conjunto de hilos de atención (ThreadPoolExecutor) dimensionado para administrar las consultas de hasta 50 usuarios simultáneos. Para no superar los 3 segundos en el proceso de derivación (CU03), los avisos internos se emiten de manera asíncrona mediante un componente suscriptor en segundo plano (BusEventosMemoria).

5. Módulos Simulados y Estándares de Interoperabilidad (RNF10): De acuerdo con las condiciones establecidas para el alcance del sistema y la normativa marco (D.S. N.° 098-2025-PCM), las conexiones con la PIDE, Mesa Digital Perú, Casilla Única Perú y SGD Perú se integran como componentes simulados (Stubs / Mocks) que proporcionan servicios web REST/JSON y SOAP equivalentes.

Alcance del Prototipo Ejecutable frente a la Arquitectura Propuesta

Despliegue del Prototipo Funcional (Prototipo Vertical - Semanas 13–15): Se implementará en un entorno controlado un contenedor que integre el Servidor de Aplicaciones Java con Spring Boot, el motor de base de datos PostgreSQL local y la mensajería interna, ejecutando de extremo a extremo la funcionalidad central de derivar un expediente a un área responsable y notificar automáticamente al destinatario (CU03).

Alcance Teórico del Diseño Arquitectónico Formal: La infraestructura redundante de alta disponibilidad, los servidores de respaldo distribuidos y las conexiones de red dedicadas con las plataformas del Estado forman parte de la especificación arquitectónica del sistema, representándose mediante servicios simulados dentro de la versión de evaluación.

Tabla 7

Sustentación de decisiones y tácticas arquitectónicas según el enfoque SEI y ADD


| Requisito | Táctica SEI / ADD | Decisión adoptada | Alternativa descartada y fundamento |
| --- | --- | --- | --- |
| RNF01 Seguridad | Autenticar y autorizar actores (Bass et al., 2012) | Mecanismo de acceso por roles (RBAC) complementado con caducidad por inactividad a los 15 min. | Descartado: Validación genérica desprovista de roles. Motivo: Infringiría la restricción de limitar las derivaciones a personal autorizado. |
| RNF02 Auditoría | Mantener pista de auditoría (Bass et al., 2012) | Registro inmutable gestionado exclusivamente mediante los componentes de aplicación e infraestructura. | Descartado: Disparadores directos en la base de datos expuestos a modificación. Motivo: Vulnerabilidad de manipulación sobre la bitácora histórica. |
| RNF03 Seguridad | Cifrar datos en tránsito e integridad | Uso de canal seguro HTTPS bajo TLS 1.3 y generación de código Hash SHA-256 para archivos adjuntos. | Descartado: Transmisión sin cifrar mediante HTTP. Motivo: Compromiso de la confidencialidad en los documentos internos de la entidad. |
| RNF04 Disponibilidad | Detectar fallas y redundancia | Arquitectura modular sustentada en contenedores aislados respecto al motor de persistencia. | Descartado: Despliegue en un único servidor monolítico. Motivo: Riesgo de punto único de falla al caer la base de datos. |
| RNF05 Recuperación | Respaldos periódicos y restauración | Rutina programada diaria para la creación automatizada de respaldos del sistema. | Descartado: Generación manual de copias con periodicidad semanal. Motivo: Pérdida crítica de información frente a fallos de hardware. |
| RNF06 Desempeño | Utilizar Asincronía / Mensajería Intermediaria | Desacoplar el envío con un worker en segundo plano | Descartado: Envío síncrono de alertas y avisos. Motivo: Latencias externas bloquearían la respuesta sobrepasando los 3 s. |
| RNF07 Desempeño | Usar copias intermedias / caché | Indexación B-Tree por clave primaria y retención temporal de consultas de alta demanda. | Descartado: Búsqueda secuencial completa en las tablas. Motivo: Tiempos de búsqueda que podrían exceder el límite normativo de 2 s. |
| RNF08 Concurrencia | Introducir concurrencia (Thread Pool) | Conjunto de hilos de trabajo configurado para atender peticiones simultáneas hasta 50 usuarios. | Descartado: Procesamiento secuencial mediante hilo único. Motivo: Saturación del servidor ante la concurrencia de accesos. |
| RNF09 Usabilidad | Validar Entradas / Prevenir Errores de Usuario | Verificación inmediata de entradas en la capa de presentación aislada de la lógica de negocio. | Descartado: Validación exclusiva a nivel de base de datos. Motivo: Deficiente experiencia de usuario y tráfico innecesario hacia el servidor. |
| RNF10 Compatibilidad | Usar Interfaz Estable / Abstracción de API | Uso de componentes simulados para representar las plataformas de la entidad y del Estado. | Descartado: Integración directa con servicios web de producción. Motivo: Fuera del alcance del prototipo y por restricciones de la normativa marco. |
| RNF11 Mantenibilidad | Restringir Dependencias / Usar Abstracciones | Organización en capas cuyas dependencias se dirigen de forma estricta hacia interfaces. | Descartado: Acoplamiento directo entre lógica de aplicación y clases de persistencia. Motivo: Alto nivel de acoplamiento que impedía la ejecución de pruebas unitarias. |

Nota. Elaboración propia a partir de los requisitos y de las tácticas arquitectónicas de Bass et al. (2012).

Escenarios

El escenario que conecta las vistas es el caso de uso crítico Derivar expediente (CU03). La Tabla 8 muestra cómo participa cada vista en él. 

Tabla 8

Recorrido del escenario CU03 por las cuatro vistas


| Vista | Participación en CU03 Derivar expediente |
| --- | --- |
| Lógica | Intervienen la interfaz web (capa de presentación), el DerivacionService (capa de aplicación), las entidades Expediente y Derivacion (capa de dominio) y, mediante la interfaz INotificador, el NotificadorAsincrono (capa de infraestructura). Las dependencias apuntan hacia interfaces (RNF11). |
| Procesos | La petición la atiende un hilo del conjunto de hilos del servidor de aplicaciones, dimensionado para 50 usuarios (RNF08). La notificación se envía de forma asíncrona y la procesa un hilo consumidor (RNF06), y el proceso temporizado revisa los plazos del expediente derivado para generar las alertas (CU10, RF07). |
| Desarrollo | Se tocan los módulos presentacion (controladores), aplicacion (DerivacionService), dominio (entidades Expediente y Derivacion, y los puertos) e infraestructura (persistencia y notificaciones). Infraestructura implementa los puertos del dominio y configuracion los enlaza, así que una nueva regla de derivación se agrega con IReglaDerivacion sin modificar DerivacionService (RNF11). |
| Física | La petición viaja del navegador al servidor de aplicaciones por HTTPS (RNF03). Ese servidor guarda la derivación en el servidor de base de datos PostgreSQL y publica el aviso en el componente BusEventosMemoria, que lo entrega de forma asíncrona sin salir del servidor (RNF06). |

Nota. Elaboración propia.

3.2 Diagrama de Clases de Diseño

A diferencia del modelo de dominio, el diagrama de clases de diseño incluye atributos con su tipo, métodos y visibilidad, y distingue la agregación de la composición. Las clases se organizan según las capas de la vista lógica y cada una puede rastrearse hasta una clase del dominio. El diagrama sigue UML 2.5.1 (OMG, 2017).

Figura 7

Diagrama de clases de diseño

> *[Imagen embebida]* [IMG style=Normal] ['media/image8.png'] | text=

3.3 Diagramas de Secuencia

El diagrama de secuencia muestra cómo colaboran los objetos del diseño para realizar el caso de uso crítico CU03. En esta versión se presenta el flujo básico; los flujos alternos y de excepción, con fragmentos combinados, se incorporarán en la siguiente versión del diseño.

Figura 8

Diagrama de secuencia del caso de uso CU03: Derivar expediente

> *[Imagen embebida]* [IMG style=Normal] ['media/image10.png'] | text=

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

La Figura 8 muestra el flujo básico de CU03 de la Tabla 2 con los nombres del diagrama de clases de diseño (Figura 7). El usuario deriva el expediente desde la interfaz web, que envía los datos al DerivacionService. Este busca el expediente en el IExpedienteRepository y le pide que registre la derivación con el destino, el trámite, las indicaciones y el plazo. Luego guarda el expediente, registra la operación en la IBitacora y envía la notificación al INotificador con un mensaje asíncrono sin esperar respuesta (RNF06), de modo que la confirmación llega al usuario sin depender del aviso.

Los mensajes siguen la notación de interacciones de UML 2.5.1 (OMG, 2017), con punta rellena en las llamadas síncronas, línea discontinua en los retornos y punta abierta en el mensaje asíncrono. En la siguiente versión se agregarán los fragmentos alt para la falla de la notificación (flujo 7a), opt para la asignación a la bandeja cuando el destino es un equipo (flujo 3a) y loop para el reintento de la notificación que queda en cola, también definidos en UML 2.5.1 (OMG, 2017).  

3.4 Diagrama de Estados

El expediente tiene un ciclo de vida relevante, por lo que se modela con un diagrama de estados. El informe de la organización describe los estados registrado, en trámite, observado y resuelto, y el proceso actual muestra que una documentación incompleta devuelve la solicitud para subsanar. La Tabla 9 los toma como punto de partida y la Figura 9 los representa con sus eventos y guardas. Los requisitos RF08, RF10 y RF11 fijan los cambios de estado, y RF08 exige respetar las transiciones permitidas, que el diagrama debe definir. 

Tabla 9

Estados propuestos del expediente


| Estado | Significado | Evento de entrada |
| --- | --- | --- |
| Registrado | El expediente ingresó y fue clasificado, sin destinatario asignado | registrar(); subsanar() |
| Observado | Documentación incompleta; se devuelve a la unidad solicitante para subsanar | observar() [motivo registrado] |
| En trámite | Tiene destinatario y plazo vigente | derivar() [usuario autorizado] |
| Resuelto | La solicitud fue atendida y se comunicó el resultado | resolver() [resultado registrado] |

Nota. Elaboración propia a partir de los estados de la sección 1.2 y del proceso actual de la sección 2.2 del informe de la organización. El vencimiento del plazo se modela como evento de tiempo sobre «En trámite» y no como estado.

Figura 9

Diagrama de estados del expediente

> *[Imagen embebida]* [IMG style=Normal] ['media/image2.png'] | text=


| Estado origen | Evento | Estado destino | Regla de negocio |
| --- | --- | --- | --- |
| Inicial | registrar() | Registrado | El expediente se crea con identificador, tipo y prioridad. |
| Registrado | derivar() | En trámite | Solo un usuario autorizado puede derivar un expediente válido. |
| Registrado | observar() | Observado | Se detectan deficiencias documentales y se registra el motivo. |
| En trámite | observar() | Observado | El responsable registra una observación que requiere subsanación. |
| Observado | subsanar() | Registrado | La documentación se corrige y queda lista para una nueva derivación. |
| En trámite | derivar() | En trámite | Se reasigna el expediente a otro responsable autorizado. |
| En trámite | resolver() | Resuelto | Se registra el resultado de la atención. |
| En trámite | revisarPlazo() | En trámite | Se genera una alerta sin modificar el estado. |
| Resuelto | Finalización | Final | El expediente concluyó su atención. |

Referencias

Ambler, S. W. (2005). The Agile Unified Process (AUP) home page. Ambysoft. https://people.computing.clemson.edu/~johnmc/courses/cpsc372/resources/The%20Agile%20Unified%20Process%20(AUP)%20Home%20Page.htm

Bass, L., Clements, P., & Kazman, R. (2012). Software architecture in practice (3.ª ed.). Addison-Wesley.

International Organization for Standardization & International Electrotechnical Commission. (2011). Systems and software engineering — Systems and software quality requirements and evaluation (SQuaRE) — System and software quality models (ISO/IEC 25010:2011).

International Organization for Standardization, International Electrotechnical Commission & Institute of Electrical and Electronics Engineers. (2011). Systems and software engineering — Architecture description (ISO/IEC/IEEE 42010:2011).

Kruchten, P. B. (1995). The 4+1 view model of architecture. IEEE Software, 12(6), 42-50. https://doi.org/10.1109/52.469759

Larman, C. (2004). Applying UML and patterns: An introduction to object-oriented analysis and design and iterative development (3.ª ed.). Prentice Hall.

Object Management Group. (2017). Unified Modeling Language (Versión 2.5.1; formal/17-12-05). https://www.omg.org/spec/UML/2.5.1

Resolución de Dirección General N.° 166-2026-DG-JNJ: Aprobar la Directiva para la Gestión Documental en la Junta Nacional de Justicia. (2026, 23 de septiembre). Junta Nacional de Justicia. https://www.gob.pe/institucion/jnj/normas-legales/8645231-166-2026-dg-jnj
