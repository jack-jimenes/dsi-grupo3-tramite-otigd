# Entregable 1 — Informe de la Organización (Referencia Extraída)

> Texto extraído automáticamente del archivo `.docx` original en `00-base-oficial/` para facilitar lectura rápida y revisión por agentes.

 Universidad Nacional Mayor de San Marcos

Facultad de Ingeniería de Sistemas e Informática

> *[Imagen embebida]* [IMG style=Normal] ['media/image2.png'] | text=

“ENTREGABLE 1: Informe de la organización”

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

Informe de la Organización: Oficina de Tecnologías de la Información y Gobierno Digital de la Junta Nacional de Justicia

1. Introducción

El presente documento corresponde al primer entregable del proyecto integrador del curso Diseño de Sistemas de Información (Plan 2018, semestre 2026-2) y se ubica en la fase de Inicio del Agile Unified Process (AUP), propuesto por Ambler (2005) como una simplificación disciplinada del Rational Unified Process (RUP). Su propósito es describir la organización de estudio, el proceso actual de tramitación de expedientes, el problema que justifica un sistema de información, y dejar acordados los objetivos, los requisitos iniciales y el alcance del proyecto.

El Grupo 3 desarrolla el Caso A, Sistema de Gestión de Trámite Documentario, cuyo problema de negocio es el seguimiento, la derivación y la notificación del estado de los expedientes entre áreas, dentro de plazos normativos que vencen. El caso se contextualiza en una oficina de gobierno digital de tipo OTIGD, es decir, una Oficina de Tecnologías de la Información y Gobierno Digital.

Como organización de referencia se seleccionó la OTIGD de la Junta Nacional de Justicia (JNJ). La selección se sustenta en tres criterios: la coincidencia exacta entre la denominación de la oficina y la asignación recibida, la disponibilidad de documentos institucionales públicos que permiten fundamentar el contexto, entre ellos el Plan de Gobierno y Transformación Digital 2025-2027 (Junta Nacional de Justicia [JNJ], 2025b), y la posibilidad de acotar el sistema a expedientes administrativos de carácter tecnológico.

El análisis se basa en fuentes documentales oficiales; a la fecha de elaboración no se han realizado entrevistas ni mediciones operativas en la entidad. En consecuencia, la operación interna del trámite de solicitudes tecnológicas (usuarios, volúmenes, tiempos y reglas de derivación específicas) se modela como un escenario académico simulado, apoyado en las cifras y reglas publicadas por la entidad cuando existen, y esa condición se declara de forma expresa en las secciones correspondientes. Este documento no pretende reproducir los sistemas institucionales de la JNJ.

El informe se organiza en dos secciones. La sección 1 comprende el contexto organizacional (1.1), el problema y su justificación (1.2), los objetivos (1.3) y el alcance, los supuestos y las restricciones (1.4). La sección 2 presenta el análisis inicial, con los requisitos funcionales y no funcionales (2.1) y el proceso actual de negocio (2.2).

1.1 Contexto Organizacional

Identificación de la Entidad

La Junta Nacional de Justicia es la entidad cuya misión es «nombrar, evaluar, ratificar y sancionar a jueces, fiscales, autoridades nacionales de control del Ministerio Público y Poder Judicial y a los jefes de la ONPE y el RENIEC; contribuyendo al fortalecimiento de la administración de justicia y a la institucionalidad democrática» (JNJ, 2025b, p. 19). Sus competencias se rigen por su ley orgánica (Ley N.° 30916, 2019). Para el cumplimiento de esta misión, la entidad opera procesos misionales (nombramiento, ratificación, procesos disciplinarios y registro de información) y procesos de apoyo, entre los cuales se encuentran la administración de los sistemas y las tecnologías de la información y la gestión documental (JNJ, 2025b).

Posición y Funciones de la OTIGD

La Oficina de Tecnologías de la Información y Gobierno Digital es descrita en el Plan de Gobierno y Transformación Digital 2025-2027 como «el órgano de apoyo institucional, dependiente de la Dirección General», cuyas funciones consisten en «conducir, ejecutar, supervisar y promover los procesos técnicos relacionados con la implementación y automatización de los sistemas de información, así como al soporte informático con el propósito de facilitar y agilizar el flujo de información entre las unidades de organización de la Junta» (JNJ, 2025b, p. 32). La denominación se confirma, además, en la convocatoria N.° 004-2026-CP-JNJ del 20 de abril de 2026, que identifica a la unidad de organización como Oficina de Tecnologías de la Información y Gobierno Digital, con código J-OTIGD (JNJ, 2026).

Transición Organizacional Prevista en el ROF 2026

Mediante la Resolución N.° 011-2026-P-JNJ (2026) se aprobó un nuevo Reglamento de Organización y Funciones (ROF) que reorganiza la gestión de tecnologías de la información de la entidad en una Oficina General de Tecnologías de la Información, dependiente de la Gerencia General (arts. 58-66).

La implementación del ROF sigue en curso y la directiva de gestión documental de septiembre de 2026 aún designa a la unidad como OTIGD (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026, p. 6). Por ello, durante el semestre 2026-2 el proyecto mantiene la denominación y la estructura OTIGD descritas en el plan 2025-2027, y declara la reorganización como una limitación del informe.

La Tabla 1 resume la ficha de la organización.

Tabla 1

Ficha de la organización de estudio


| Aspecto | Descripción |
| --- | --- |
| Entidad | Junta Nacional de Justicia (JNJ), organismo constitucionalmente autónomo e independiente que ejerce sus competencias a nivel nacional, con sede en Lima (Resolución N.° 011-2026-P-JNJ, 2026, arts. 1-2; Ley N.° 30916, 2019). |
| Oficina de estudio | Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD). |
| Misión de la OTIGD | Conducir, ejecutar, supervisar y promover los procesos técnicos de implementación y automatización de los sistemas de información y del soporte informático, para facilitar y agilizar el flujo de información entre las unidades de la entidad (JNJ, 2025b, p. 32). |
| Dependencia jerárquica | Dirección General, como órgano de apoyo institucional (JNJ, 2025b, p. 32). El ROF 2026 prevé su paso a la Gerencia General al concluir su implementación. |
| Estructura interna | Tres equipos de trabajo: Sistemas; Infraestructura y Seguridad de la Información; y Soporte Técnico (JNJ, 2025b, p. 33). |
| Personal a cargo | El Presupuesto Analítico de Personal 2026 consigna 3 plazas presupuestadas para la OTIGD: jefe de oficina, profesional A y técnico A (Resolución N.° 092-2026-DG-JNJ, 2026). No se encontró publicada la dotación total del área.. |
| Sistemas relacionados | Mesa de Partes Virtual, Trámite documentario y Registro de envío de documentos externos, entre otros sistemas institucionales (JNJ, 2025b, pp. 43-44). |
| Áreas que intervienen en los expedientes | Área de Atención al Usuario, Trámite Documentario y Archivo; órganos y unidades orgánicas solicitantes; Dirección General; y OTIGD (JNJ, 2025b, pp. 43-44). |
| Gobernanza digital | Comité de Gobierno y Transformación Digital y Líder de Gobierno Digital, designados mediante resoluciones institucionales (JNJ, 2025b). |
| Fuentes consultadas | Plan de Gobierno y Transformación Digital 2025-2027 (JNJ, 2025b); Ley Orgánica de la JNJ (Ley N.° 30916, 2019); Reglamento de Organización y Funciones (Resolución N.° 011-2026-P-JNJ, 2026); Presupuesto Analítico de Personal 2026 (Resolución N.° 092-2026-DG-JNJ, 2026); convocatoria N.° 004-2026-CP-JNJ (JNJ, 2026). |

Nota. Elaboración propia a partir de los documentos institucionales citados. No se encontró información pública sobre el volumen de expedientes dirigidos a la OTIGD ni sobre la dotación total de personal del área.

Funciones de la OTIGD Relevantes para el Sistema

La Tabla 2 sintetiza las funciones de la OTIGD que guardan relación directa con el sistema de gestión de trámite documentario y su vínculo con el caso (JNJ, 2025b, pp. 32-33).

Tabla 2

Funciones de la OTIGD con relación directa al Caso A


| Literal | Función (síntesis) | Relación con el sistema propuesto |
| --- | --- | --- |
| b | Formular e implementar estrategias para gestionar el riesgo y la seguridad de la información. | Sustenta los requisitos de seguridad, integridad y confidencialidad de los expedientes. |
| c | Conducir, desarrollar y supervisar la implementación de los sistemas de información y asesorar técnicamente a los órganos que requieran nuevas soluciones. | La OTIGD actúa como patrocinadora y supervisora del sistema de trámite documentario. |
| e | Formular procedimientos, metodologías, modelos y directivas para la transformación digital. | Marco para la metodología AUP y los estándares de documentación del proyecto. |
| f | Asumir la secretaría técnica de la implementación del gobierno digital. | Vincula el sistema con las obligaciones de gobierno digital de la entidad. |
| g | Promover la innovación e integración de los sistemas de información, la plataforma tecnológica y la plataforma de datos. | Justifica el diseño orientado a servicios y la integración con la mesa de partes y la gestión documental. |
| h | Desarrollar, conducir y supervisar la gestión de los servicios de tecnologías de la información. | Contexto de recepción, clasificación y atención de solicitudes dirigidas a la oficina. |
| k | Administrar la infraestructura tecnológica garantizando su operatividad, disponibilidad y seguridad. | Sustenta los requisitos de disponibilidad y recuperación del servicio. |

Nota. Elaboración propia a partir de las funciones b), c), e), f), g), h) y k) del Plan de Gobierno y Transformación Digital 2025-2027 (JNJ, 2025b, pp. 32-33). Los literales respetan la numeración del documento fuente.

Estructura Interna

Para el desarrollo de sus funciones, la OTIGD se organiza en tres equipos de trabajo: Sistemas, Infraestructura y Seguridad de la Información, y Soporte Técnico (JNJ, 2025b, p. 33), como se muestra en la Figura 1. El equipo de Sistemas tiene la finalidad de planear, organizar, dirigir, ejecutar, desarrollar y mantener los sistemas informáticos de la entidad, y entre sus funciones se encuentra coordinar y determinar las necesidades de digitalización de los órganos y unidades orgánicas (JNJ, 2025b, pp. 33-34). El equipo de Infraestructura y Seguridad de la Información se ocupa de los servicios de redes y comunicaciones, del soporte técnico informático y de la implementación de normas y procedimientos para los niveles de seguridad de la información (JNJ, 2025b, p. 34).

Figura 1

Estructura interna de la Oficina de Tecnologías de la Información y Gobierno Digital

> *[Imagen embebida]* [IMG style=Normal] ['media/image1.png'] | text=

Nota. Elaboración propia a partir del organigrama de la OTIGD del Plan de Gobierno y Transformación Digital 2025-2027 (JNJ, 2025b, p. 33). Corresponde a la estructura en aplicación durante el semestre; el ROF 2026 la reorganizará al concluir su implementación (Resolución N.° 011-2026-P-JNJ, 2026).

Gobernanza Digital y Madurez

La entidad cuenta con un Líder de Gobierno Digital y con un Comité de Gobierno y Transformación Digital, que formuló el Plan de Gobierno y Transformación Digital 2025-2027 aprobado mediante la Resolución N.° 087-2025-P-JNJ del 15 de agosto de 2025 (JNJ, 2025b). La constitución de dicho comité responde a la disposición de crear un Comité de Gobierno Digital en cada entidad de la administración pública (Resolución Ministerial N.° 119-2018-PCM, 2018).

El diagnóstico del plan, elaborado con el marco COBIT 2019, establece un nivel actual de madurez digital de 1,0 (Inicial) y un nivel objetivo de 3,0 (Definido) (JNJ, 2025b, p. 29). Estos valores corresponden al diagnóstico del plan y no constituyen mediciones de 2026. Entre las brechas de gobernanza digital, el plan identifica la falta de interoperabilidad entre sistemas digitales y con otras entidades (JNJ, 2025b, p. 48). Asimismo, la entidad reporta como cumplidos los compromisos de mesa de partes digital y de implementación de una herramienta informática de gestión documental o trámite documentario, y como en proceso el inicio de la implementación del Sistema de Gestión de Seguridad de la Información (JNJ, 2025b, p. 38).

Proceso Afectado y Plataformas Relacionadas

El proceso afectado es la tramitación de documentos y expedientes entre las unidades de la entidad y con los administrados, es decir, su recepción, derivación, atención y despacho. El inventario de sistemas de información del plan incluye varias plataformas vinculadas con la recepción, el despacho y el registro de documentos, las cuales se resumen en la Tabla 3. Estas plataformas constituyen el entorno institucional en el que se insertaría el sistema propuesto.

Tabla 3

Sistemas institucionales vinculados con el trámite documentario de la JNJ


| Sistema | Función descrita | Usuarios o áreas |
| --- | --- | --- |
| Mesa de Partes Virtual | Recepción de documentación en línea de los usuarios para el trámite interno respectivo. | Ciudadanía; Área de Atención al Usuario, Trámite Documentario y Archivo. |
| Trámite documentario | Recepción y despacho de la documentación entre los órganos y unidades orgánicas de la entidad. | Área de Atención al Usuario, Trámite Documentario y Archivo. |

Nota. Elaboración propia a partir del inventario de sistemas de información del Plan de Gobierno y Transformación Digital 2025-2027 (JNJ, 2025b, pp. 43-44). Se excluyen los sistemas de los procesos misionales, como la Casilla de Notificaciones para magistrados, por estar fuera del alcance del proyecto.

En cuanto al contexto tecnológico del área de Atención al Usuario, Trámite Documentario y Archivo, el plan señala que la institución maneja varias plataformas digitales, entre ellas la mesa de partes virtual, pero enfrenta desafíos como la falta de integración de sistemas, y que el sistema de gestión documental se encuentra en desarrollo (JNJ, 2025b, p. 78). Las necesidades digitales identificadas incluyen la integración entre la mesa de partes y el sistema de gestión documental, y entre los desafíos clave se menciona la dependencia de herramientas como Excel en lugar de bases de datos más eficientes (JNJ, 2025b, p. 78). El portafolio de proyectos contempla la implementación del Sistema de Gestión Documental y Mesa de Partes Unificada (JNJ, 2025b, p. 46) y el mejoramiento de la seguridad del sistema de gestión documental (JNJ, 2025b, p. 82). Estos antecedentes son la base documental de la necesidad que el proyecto aborda.

El Informe Anual 2024 de la entidad aporta cifras del servicio: durante 2024 (al 20 de diciembre) la Mesa de Partes realizó 6 783 atenciones presenciales y 14 312 virtuales, y digitalizó 499 428 folios (JNJ, 2025a, pp. 47-48). El mismo informe señala que el SGD no está interconectado con la plataforma virtual de Mesa de Partes, por lo que la información recibida se registra manualmente en el SGD con sus archivos PDF anexos, y que los archivos deben dividirse porque la plataforma acepta un tamaño mayor que el SGD (JNJ, 2025a, p. 47). Respecto del soporte técnico, el Informe Anual 2024 registra 11 352 atenciones hasta noviembre de 2024 y señala que no se cuenta con un sistema de tickets para controlarlas (JNJ, 2025a, p. 63). 

La Directiva para la Gestión Documental, aprobada el 23 de septiembre de 2026, regula el uso del SGD (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026). Define «transferir» como derivar electrónicamente y asignar la responsabilidad de un expediente a otra área o usuario, y «trazabilidad» como el flujo de un expediente dentro de las áreas de la entidad (p. 4). Dispone que la Mesa de Partes reciba, registre, digitalice y derive los documentos el día de su ingreso, y los clasifica por prioridad: muy urgente (derivación en el día), urgente (hasta un día hábil), normal (hasta dos días hábiles) y de TUPA (según los plazos máximos del procedimiento) (p. 15). El «proveído» es el documento que deriva un expediente y requiere definir destino, trámite, prioridad, indicaciones y plazo máximo de atención (p. 11). A la OTIGD le corresponde la administración técnica y el soporte del SGD, así como habilitar cuentas en un día hábil y bandejas en dos días hábiles (pp. 7-8). La directiva aún designa a la unidad como OTIGD (p. 6).

Carácter del Escenario Académico

El proyecto no sustituye ni replica los sistemas institucionales descritos. Se modela un módulo académico para expedientes administrativos de carácter tecnológico dirigidos a la OTIGD, por ejemplo solicitudes de evaluación de cambios de software, de infraestructura o de seguridad de un servicio. Quedan fuera de este escenario los procesos misionales de la entidad, como concursos de nombramiento, ratificaciones, procesos disciplinarios y expedientes de magistrados. El Texto Único de Procedimientos Administrativos (TUPA) modificado en julio de 2026 incorpora procedimientos de postulación a concursos y de tacha, que se presentan ante el Área de Atención al Usuario, Trámite Documentario y Archivo (Resolución N.° 045-2026-P-JNJ, 2026). Los plazos de derivación interna de la mesa de partes proceden de la directiva de gestión documental, pero no se ubicó un procedimiento del TUPA equivalente a las solicitudes tecnológicas internas del escenario. Por ello, los usuarios, los expedientes de prueba, los tipos de solicitud y las reglas de derivación específicas se definen para fines del curso y se identifican como supuestos; el detalle del alcance se establece en la sección 1.4.

Marco Normativo que Condiciona el Sistema

El sistema de trámite documentario debe responder a normas que regulan los plazos del procedimiento administrativo, el uso de medios electrónicos, la gestión documental y el gobierno digital. La Tabla 4 resume las normas de mayor influencia en el diseño y su implicancia para el sistema.

Tabla 4

Marco normativo con influencia en el diseño del sistema


| Norma | Qué establece | Implicancia para el sistema |
| --- | --- | --- |
| Texto Único Ordenado de la Ley N.° 27444, Ley del Procedimiento Administrativo General (Decreto Supremo N.° 006-2026-JUS, 2026) | Los procedimientos de evaluación previa no pueden exceder de 30 días hábiles, salvo que una ley o decreto legislativo establezca un plazo mayor (art. 35). Regula el silencio administrativo positivo y negativo (arts. 33 y 34) y sus efectos (art. 188). La notificación al correo electrónico requiere autorización expresa del administrado (art. 20.4). | Calcular y controlar plazos por tipo de trámite, alertar vencimientos y registrar cada actuación. Un aviso interno simulado no equivale a una notificación válida. |
| Ley de Gobierno Digital (Decreto Legislativo N.° 1412, 2018) | Establece el marco de gobernanza del gobierno digital para la gestión de la identidad digital, los servicios digitales, la arquitectura digital, la interoperabilidad, la seguridad digital y los datos. | Orienta el diseño hacia servicios, seguridad e interoperabilidad. |
| Reglamento de la Ley de Gobierno Digital (Decreto Supremo N.° 029-2021-PCM, 2021) | Desarrolla el decreto legislativo y las condiciones, requisitos y uso de las tecnologías y medios electrónicos en el procedimiento administrativo. | Sustenta el expediente electrónico y la notificación con constancia verificable. |
| Modificación del Reglamento (Decreto Supremo N.° 098-2025-PCM, 2025) | Crea el Sistema Integral de Gestión Documental del Estado Peruano (SGD PERÚ, art. 45-A) y dispone que las entidades usen de manera obligatoria los bloques básicos de interoperabilidad, entre ellos la Plataforma de Interoperabilidad del Estado (PIDE), MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y FIRMA PERÚ (art. 87). | El diseño debe quedar preparado para una futura integración con dichas plataformas; la integración real queda fuera del alcance del prototipo. |
| Ley de Protección de Datos Personales (Ley N.° 29733, 2011) | Regula la recopilación, el almacenamiento, el uso y el tratamiento de los datos personales. | El prototipo utiliza únicamente datos ficticios; el diseño contempla control de acceso y trazabilidad. |

Nota. Elaboración propia a partir de las normas citadas y del Plan de Gobierno y Transformación Digital 2025-2027 (JNJ, 2025b). El texto único ordenado fue publicado el 30 de abril de 2026 y es citado como base legal en el TUPA de la JNJ modificado en julio de 2026 (Resolución N.° 045-2026-P-JNJ, 2026).

Estos antecedentes normativos sustentan las decisiones de interoperabilidad, integridad, seguridad y trazabilidad del diseño, pero no acreditan que el prototipo cumpla la totalidad de las obligaciones legales de la entidad. Los plazos que se utilicen en la demostración del sistema son de carácter académico y no sustituyen los plazos establecidos en el texto único ordenado ni en el Texto Único de Procedimientos Administrativos (TUPA) de la entidad.

1.2 Problema y Justificación

La OTIGD de la JNJ recibe solicitudes tecnológicas de las demás áreas de la entidad, como cambios de software, de infraestructura o de seguridad de un servicio. En el Informe Anual 2024 se registran 11 352 atenciones de soporte técnico hasta noviembre de 2024, y se indica que no se cuenta con un sistema de tickets para controlarlas (JNJ, 2025a, p. 63). Algo similar ocurre con los documentos que llegan por la mesa de partes virtual: el SGD no está interconectado con ella, por lo que la información se registra manualmente en el SGD junto con sus archivos PDF (JNJ, 2025a, p. 47). El Plan de Gobierno y Transformación Digital 2025-2027 reconoce la falta de integración entre los sistemas y el uso de herramientas como Excel en lugar de bases de datos más eficientes (JNJ, 2025b, p. 78).

El estado deseado es que cada solicitud tecnológica se tramite como un expediente con un estado definido (registrado, en trámite, observado o resuelto), un responsable asignado, un plazo máximo de atención y un historial completo de sus derivaciones. Además, el destinatario debe ser notificado de forma automática cuando se le deriva un expediente. Este estado deseado es coherente con la Directiva para la Gestión Documental, que define la transferencia como la derivación que asigna la responsabilidad de un expediente, entiende la trazabilidad como el flujo del expediente entre las áreas y exige que el proveído indique el plazo máximo de atención (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026, pp. 4, 11).

La brecha entre ambos estados consiste en que las solicitudes dirigidas a la OTIGD no cuentan con un mecanismo propio de seguimiento. Sin él resulta difícil conocer en qué estado se encuentra una solicitud, quién la atiende y cuánto plazo le queda, y los avisos entre áreas dependen de comunicaciones manuales. Esto es una inferencia a partir de las fuentes citadas, pues no existen datos públicos sobre el volumen de solicitudes que recibe la OTIGD ni sobre sus tiempos de atención. Por ello, el escenario se trabaja como un caso académico simulado, tal como se declaró en la sección 1.1.

El proyecto se justifica por tres razones. Primero, el procedimiento administrativo exige controlar los plazos (Decreto Supremo N.° 006-2026-JUS, 2026), y un sistema puede calcularlos y alertar antes de su vencimiento. Segundo, el plan de la JNJ parte de un nivel de madurez digital de 1,0 con la meta de llegar a 3,0, e identifica la falta de interoperabilidad como una brecha por cerrar (JNJ, 2025b, pp. 29, 48). Tercero, el caso permite diseñar el sistema completo y comprobar, mediante un prototipo vertical, que el diseño funciona.

1.3 Objetivos

Objetivo general. Diseñar, bajo la metodología AUP, un sistema de gestión de trámite documentario para la OTIGD de la JNJ, en un escenario académico de expedientes tecnológicos, que permita seguir, derivar y notificar automáticamente el estado de los expedientes entre áreas dentro de plazos de atención definidos.

Objetivos específicos:

Analizar el proceso actual de tramitación de expedientes y definir los requisitos funcionales y no funcionales del sistema según ISO/IEC 25010.

Diseñar los modelos de casos de uso y de dominio y la arquitectura de software (vistas 4+1), en capas y con un servicio de notificaciones, aplicando los patrones State, Observer y Strategy.

Implementar un prototipo vertical del caso de uso crítico (derivar un expediente y notificar al destinatario), con al menos dos de esos patrones.

Probar el prototipo con casos de caja negra y de caja blanca, para verificar que cumple el diseño y los requisitos.

1.4 Alcance, Supuestos y Restricciones

El desarrollo del sistema para la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia (JNJ) se delimita técnicamente considerando los objetivos académicos del curso, las normas de gobierno digital y la naturaleza del prototipo funcional.

Alcance del Sistema y del Prototipo

a) Dentro del Alcance (In-Scope)

Módulo de Trámite Documentario Tecnológico: Comprende el análisis y diseño del software orientado a la recepción, registro, clasificación, derivación, seguimiento, monitoreo de plazos y alertas para expedientes administrativos tecnológicos dirigidos a la OTIGD (como solicitudes de evaluación de cambios de software, infraestructura, seguridad o soporte técnico).

Gestión de Derivación y Trazabilidad: Modelado del flujo de transferencia electrónica de expedientes entre los tres equipos de trabajo de la OTIGD: Sistemas, Infraestructura y Seguridad de la Información, y Soporte Técnico.

Prototipo Vertical (Vertical Slice): Para la fase de Construcción, una implementación ejecutable completa (capa de presentación, lógica de negocio y persistencia) enfocada exclusivamente en el caso de uso crítico: «Derivar expediente a un área responsable y notificar automáticamente al destinatario».

b) Fuera del Alcance (Out-of-Scope / Qué NO incluye el prototipo)

Procesos Misionales de la JNJ: Quedan excluidos los expedientes sobre concursos de nombramiento, ratificaciones, evaluaciones, procesos disciplinarios de magistrados, casilla de notificaciones e instancias del TUPA (postulaciones o tachas).

Integración Real con Plataformas del Estado: Conforme al Decreto Supremo N.° 098-2025-PCM, el prototipo no se conectará en producción con la PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ ni SGD PERÚ; estas plataformas se representarán mediante componentes simulados (stubs) en el diseño.

Firma Digital con Token Físico Real: Se simulará la conformidad del proveído de derivación, prescindiendo de la integración con la PKI nacional o certificados digitales acreditados.

Reemplazo de Sistemas Institucionales: El trabajo no sustituye la Mesa de Partes Virtual ni el Sistema de Gestión Documental de la entidad.

Supuestos del Proyecto

Escenario Académico Simulado: Ante la ausencia de datos operativos públicos sobre la carga interna de la OTIGD, los usuarios de prueba, tipos de solicitud, volúmenes y reglas de derivación se definen bajo un entorno académico simulado.

Plazos de Derivación y Atención: Los plazos máximos (muy urgente en el día, urgente en 1 día hábil, normal en 2 días hábiles) se adoptan de la Directiva para la Gestión Documental (Resolución de Dirección General N.° 166-2026-DG-JNJ, 2026), dado que las solicitudes internas de TI no forman parte del TUPA.

Uso de Datos Ficticios: En cumplimiento de la Ley de Protección de Datos Personales (Ley N.° 29733, 2011), la información sobre administrados, funcionarios y expedientes empleada en el prototipo es íntegramente ficticia.

Coherencia Normativa: Se asume que la normativa e instrumentos emitidos por la JNJ en los periodos 2025 y 2026 constituyen las reglas de negocio válidas para el semestre 2026-2.

Restricciones del Proyecto

Transición Organizacional del ROF 2026: El modelo toma como referencia la estructura y denominación de la OTIGD durante el ciclo 2026-2. Se declara como limitación que, al concluir la implementación del nuevo ROF (Resoluciones N.° 011, 030 y 052-2026-P-JNJ), las competencias se transferirán a la Oficina General de Tecnologías de la Información.

Restricción Temporal y Académica: El margen temporal para la elaboración del proyecto se restringe a las 16 semanas del periodo lectivo.

Restricción de Ponderación y Enfoque: La evaluación se circunscribe a los porcentajes definidos para la asignatura: 20% Análisis, 50% Diseño (vistas 4+1, UML 2.5.1 y patrones GRASP/SOLID) y 30% Programación del prototipo ejecutable. No se valorará el volumen extenso de código ni módulos adicionales fuera del caso crítico.

Metodología de Desarrollo: Agile Unified Process (AUP) y Plan de Fases

El trabajo adopta la metodología Agile Unified Process (AUP) (Ambler, 2005), ordenando las actividades en cuatro fases ejecutadas mediante iteraciones ágiles y adaptadas al calendario del curso:

Figura 2

Fases del ciclo de vida del desarrollo de software bajo la metodología AUP

> *[Imagen embebida]* [IMG style=Normal] ['media/image3.png'] | text=

Nota. Elaboración propia a partir del marco metodológico del Agile Unified Process (Ambler, 2005) adaptado para el curso Diseño de Sistemas de Información (semestre 2026-2). El diagrama detalla la programación temporal entre las semanas 2 y 16, los hitos de evaluación, los productos entregables (PL1, PE1, PL2, PE2 e Informe Final) y las actividades técnicas orientadas a la OTIGD de la Junta Nacional de Justicia.

2. Análisis (Fase de Inicio)

2.1 Requisitos Funcionales y No Funcionales

Los requisitos funcionales describen las funcionalidades que deberá proporcionar el Sistema de Gestión de Trámite Documentario para facilitar el registro, clasificación, derivación y seguimiento de los expedientes administrativos de carácter tecnológico dirigidos a la Oficina de Tecnologías de la Información y Gobierno Digital (OTIGD) de la Junta Nacional de Justicia.

Tabla 5

Requisitos funcionales del sistema de gestión de trámite documentario


| Código | Descripción del requisito funcional | Característica ISO/IEC 25010 | Prioridad MoSCoW |
| --- | --- | --- | --- |
| RF01 | El sistema deberá permitir registrar expedientes administrativos de carácter tecnológico, asignándoles un identificador único. | Adecuación Funcional | Must Have |
| RF02 | El sistema deberá permitir clasificar los expedientes según su tipo de solicitud y nivel de prioridad. | Adecuación Funcional | Must Have |
| RF03 | El sistema deberá permitir derivar expedientes a los usuarios o equipos responsables de su atención. | Adecuación Funcional | Must Have |
| RF04 | El sistema deberá permitir consultar el estado actual de un expediente mediante su identificador. | Adecuación Funcional | Must Have |
| RF05 | El sistema deberá registrar el historial de derivaciones y actuaciones realizadas sobre cada expediente. | Adecuación Funcional | Must Have |
| RF06 | El sistema deberá permitir establecer y controlar los plazos de atención de los expedientes. | Adecuación Funcional | Must Have |
| RF07 | El sistema deberá generar alertas internas cuando un expediente se encuentre próximo a vencer o haya superado su plazo de atención. | Adecuación Funcional | Should Have |
| RF08 | El sistema deberá permitir a los usuarios autorizados actualizar el estado de atención de los expedientes, respetando las transiciones permitidas. | Adecuación Funcional | Must Have |
| RF09 | El sistema deberá generar automáticamente una notificación interna dirigida al usuario responsable cuando se derive un expediente, indicando su identificador, origen, destino, prioridad y plazo de atención. | Adecuación Funcional | Must Have |
| RF10 | El sistema deberá permitir a los usuarios autorizados observar un expediente, registrando el motivo de la observación y actualizando su estado a «Observado». | Adecuación Funcional | Must Have |
| RF11 | El sistema deberá permitir a los usuarios autorizados resolver un expediente, registrando el resultado de la atención y actualizando su estado a «Resuelto» | Adecuación Funcional | Must Have |

Los requisitos no funcionales describen los atributos de calidad, restricciones técnicas y niveles de servicio que deberá satisfacer el módulo académico de trámite documentario para garantizar una operación segura, confiable y oportuna en la atención de solicitudes tecnológicas dirigidas a la OTIGD de la Junta Nacional de Justicia.

Debido a que la entidad no dispone de métricas públicas de infraestructura ni de volumetría para este tipo específico de expedientes, los umbrales cuantitativos presentados (tiempos de respuesta, concurrencia, disponibilidad y capacidades de archivo) se establecen como supuestos técnicos razonables para la simulación académica del sistema.

Tabla 6

Requisitos no funcionales del sistema de gestión de trámite documentario


| Código | Descripción del requisito no funcional | Característica ISO/IEC 25010 | Prioridad MoSCoW |
| --- | --- | --- | --- |
| RNF01 | El sistema deberá autenticar a los usuarios y restringir el acceso a las funciones y expedientes según su perfil y rol, finalizando automáticamente las sesiones inactivas tras 15 minutos. | Seguridad (autenticidad y confidencialidad) | Must Have |
| RNF02 | El sistema deberá registrar de forma inalterable en una bitácora de auditoría el 100% de las transacciones y derivaciones realizadas (usuario, fecha, hora, dirección de red y acción). | Seguridad (responsabilidad) | Must Have |
| RNF03 | El sistema deberá cifrar las comunicaciones en tránsito durante el intercambio de datos y verificar la integridad de los expedientes digitales adjuntos para prevenir alteraciones. | Seguridad (integridad) | Must Have |
| RNF04 | El sistema deberá garantizar una disponibilidad operativa mínima del 99.5% durante el horario de atención administrativa de la entidad (lunes a viernes de 08:00 a 17:00). | Fiabilidad (disponibilidad) | Must Have |
| RNF05 | El sistema deberá permitir restablecer su operatividad en un plazo máximo de 2 horas ante incidentes imprevistos, con una pérdida de datos no mayor a 24 horas mediante respaldos periódicos. | Fiabilidad (recuperabilidad) | Should Have |
| RNF06 | El sistema deberá completar el proceso de derivación de un expediente y su notificación a la bandeja del destinatario en un tiempo no mayor a 3 segundos. | Eficiencia de desempeño (comportamiento temporal) | Should Have |
| RNF07 | El sistema deberá responder a las consultas de búsqueda y estado de expedientes en un tiempo no mayor a 2 segundos bajo condiciones normales de red. | Eficiencia de desempeño (comportamiento temporal) | Should Have |
| RNF08 | El sistema deberá soportar al menos 50 usuarios concurrentes realizando operaciones simultáneas sin experimentar degradaciones mayores al 20% en los tiempos de respuesta. | Eficiencia de desempeño (capacidad) | Should Have |
| RNF09 | La interfaz de usuario deberá incorporar validaciones en tiempo real para impedir el registro o derivación de expedientes con campos vacíos o inconsistentes. | Usabilidad (protección contra errores de usuario) | Should Have |
| RNF10 | El sistema deberá disponer de interfaces de servicios web basadas en estándares abiertos para facilitar la interoperabilidad con plataformas institucionales y gubernamentales. | Compatibilidad (interoperabilidad) | Should Have |
| RNF11 | El sistema deberá organizarse en módulos independientes por capas (presentación, lógica de negocio y persistencia), de modo que el cambio de las reglas de derivación, de los estados del expediente o del canal de notificación se limite a un solo módulo, sin modificar los demás. | Mantenibilidad (modularidad) | Should Have |

> *[Imagen embebida]* [IMG style=Normal] ['media/image4.png'] | text=2.2 Modelo de Procesos de Negocio

Referencias

Ambler, S. W. (2005). The Agile Unified Process (AUP) home page. Ambysoft. https://people.computing.clemson.edu/~johnmc/courses/cpsc372/resources/The%20Agile%20Unified%20Process%20(AUP)%20Home%20Page.htm

Decreto Legislativo N.° 1412: Decreto Legislativo que aprueba la Ley de Gobierno Digital. (2018, 13 de septiembre). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/1691026-1

Decreto Supremo N.° 006-2026-JUS: Decreto Supremo que aprueba el Texto Único Ordenado de la Ley N.° 27444, Ley del Procedimiento Administrativo General. (2026, 30 de abril). El Peruano.  https://www.gob.pe/institucion/minjus/normas-legales/8169463-006-2026-jus

Decreto Supremo N.° 029-2021-PCM: Decreto Supremo que aprueba el Reglamento del Decreto Legislativo N.° 1412, Ley de Gobierno Digital. (2021, 19 de febrero). El Peruano. https://www.gob.pe/institucion/pcm/normas-legales/1705101-029-2021-pcm

Decreto Supremo N.° 098-2025-PCM: Decreto Supremo que modifica el Reglamento del Decreto Legislativo N.° 1412, Ley de Gobierno Digital. (2025, 31 de julio). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/2423580-2

Junta Nacional de Justicia. (2025a). Informe anual JNJ 2024. https://www.gob.pe/institucion/jnj/informes-publicaciones/6356067-informe-anual-jnj-2024

Junta Nacional de Justicia. (2025b). Plan de Gobierno y Transformación Digital 2025-2027 (Resolución N.° 087-2025-P-JNJ). https://www.jnj.gob.pe/transparencia/Resolucion0872025PJNJ.pdf

Junta Nacional de Justicia. (2026, 20 de abril). Concurso Público de Méritos N.° 004-2026-CP-JNJ. Gob.pe. https://www.gob.pe/institucion/jnj/informes-publicaciones/8034835-concurso-publico-de-meritos-n-004-2026-cp-jnj

Ley N.° 29733: Ley de Protección de Datos Personales. (2011, 3 de julio). El Peruano. https://www.gob.pe/institucion/congreso-de-la-republica/normas-legales/243470-29733

Ley N.° 30916: Ley Orgánica de la Junta Nacional de Justicia. (2019, 19 de febrero). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/1742317-1

Resolución de Dirección General N.° 166-2026-DG-JNJ: Aprobar la Directiva para la Gestión Documental en la Junta Nacional de Justicia. (2026, 23 de septiembre). Junta Nacional de Justicia. https://www.gob.pe/institucion/jnj/normas-legales/8645231-166-2026-dg-jnj

Resolución Ministerial N.° 119-2018-PCM: Disponen la creación de un Comité de Gobierno Digital en cada entidad de la Administración Pública. (2018, 10 de mayo). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/1645688-1

Resolución N.° 011-2026-P-JNJ: Aprueban el Reglamento de Organización y Funciones de la Junta Nacional de Justicia. (2026, 4 de febrero). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/2482857-1

Resolución N.° 030-2026-P-JNJ: Amplían plazo para efectuar acciones conducentes a la implementación del Reglamento de Organización y Funciones de la Junta Nacional de Justicia. (2026, 4 de junio). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/2521717-1

Resolución N.° 045-2026-P-JNJ: Modifican el Texto Único de Procedimientos Administrativos (TUPA) de la Junta Nacional de Justicia. (2026, 19 de julio). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/2536341-1

Resolución N.° 052-2026-P-JNJ: Amplían plazo a fin de continuar con las acciones conducentes a la implementación del Reglamento de Organización y Funciones de la Junta Nacional de Justicia. (2026, 5 de septiembre). El Peruano. https://busquedas.elperuano.pe/dispositivo/NL/2551265-1

Resolución N.° 092-2026-DG-JNJ: Aprobar el Presupuesto Analítico de Personal de la Junta Nacional de Justicia para el año fiscal 2026. (2026, 1 de junio). Junta Nacional de Justicia. https://www.jnj.gob.pe/transparencia/Resolucion0922026DGJNJ.pdf
