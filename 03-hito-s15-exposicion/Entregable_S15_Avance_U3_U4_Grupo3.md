# Entregable_S15_Avance_U3_U4_Grupo3

> Espejo Markdown completo generado desde el `.docx` oficial para lectura rápida y control de cambios.

Universidad Nacional Mayor de San Marcos

Facultad de Ingeniería de Sistemas e Informática

“AVANCE INTEGRADO SEMANA 15: PATRONES DE DISEÑO, REFACTORING, ARQUITECTURA WEB, PROTOTIPO VERTICAL Y PRUEBAS (UNIDADES III Y IV)”

Caso A: Sistema de Gestión de Trámite Documentario — OTIGD de la Junta Nacional de Justicia

Curso:

Diseño de Sistemas de Información

Docente:

Andrade Mogollón, Teodoro

Grupo 3 — Caso A (OTIGD - Junta Nacional de Justicia):

Arias Mandarachi, Bastian

Carrasco Farroñan, Wilson Oswaldo

Jimenes Trujillo, Jack Bryan

Peña Torres, Adan Imanol

Quispe Mejía, Ricardo Antonio

Yucra Tintaya, Anthony Josue

Ciclo:

VI ciclo · Plan 2018

Lima 2026 - II

1. Introducción y Consolidación de Hitos Previos (Semanas 2–9)

El presente documento consolida el avance técnico obligatorio hasta la Semana 14 del proyecto integrador desarrollado por el Grupo 3 bajo la metodología Agile Unified Process (AUP) (Ambler, 2005). Se da continuidad directa al Informe de la Organización (PL, Unidad I) y al Diseño Lógico del Sistema (PE1, Unidad II), incorporando íntegramente la Unidad III (patrones de diseño aplicados y refactoring evidenciado) y la Unidad IV (arquitectura web, diagrama de secuencia con fragmentos combinados, diagrama de componentes y despliegue, prototipo vertical ejecutable end-to-end y plan con evidencia real de pruebas de caja negra y caja blanca).

Previo al desarrollo de las Unidades III y IV se ejecutó una auditoría interna sobre los entregables previos (E1 y E2) para garantizar trazabilidad 1:1 en todo el proyecto. La Tabla 1 resume las correcciones aplicadas sobre los artefactos de análisis y diseño lógico.

Tabla 1

Correcciones aplicadas sobre los entregables de las Unidades I y II

| Artefacto auditado | Observación detectada | Corrección implementada |
| --- | --- | --- |
| BPMN AS-IS (E1 Sec. 2.2) | Diagrama sin numeración de figura ni nota APA 7; ícono de usuario solapado en tarea de registro. | Reconstruido como diagrama 01 con rótulo formal, nota APA 7 y adición del BPMN TO-BE (02). |
| Casos de Uso (E2 Fig. 1) | Errata tipográfica «CU11 Autentificar usuario». | Corregido a «CU11 Autenticar usuario» manteniendo consistencia con la Tabla 1 y especificaciones. |
| Modelo de Dominio (E2 Fig. 2) | Multiplicidad 1..* entre Expediente y Derivacion; omisión de enlace hacia Equipo. | Corregido a 0..*, añadida asociación a Equipo e incorporadas Observacion, ResultadoAtencion, Plazo y RegistroAuditoria. |
| Vista Lógica (E2 Fig. 3) | Etiquetas «realize» superpuestas sobre los paquetes de Infraestructura. | Redistribuido con separación limpia e incorporación explícita de State, Strategy y Observer. |
| Vista Física (E2 Fig. 6) | Artefactos residuales (SilfApiApplication.jar, InterfazWebTratamiento.war en navegador). | Alineado 1:1 al prototipo real: sgd-otigd-api.jar (Docker/Spring Boot) y cliente ligero HTML5/JS/Tailwind. |
| Diagrama de Estados (E2 Fig. 9) | Acciones de notificación acopladas dentro del estado y tabla sin numeración APA 7. | Desacoplada la notificación vía Observer; matriz numerada formalmente en APA 7. |

Nota. Elaboración propia a partir de la auditoría de los entregables previos del Grupo 3.

2. Patrones de Diseño y Refactoring Evidenciado (Unidad III)

2.1 Problemas Reales Identificados en el Diseño PE1

Al contrastar el Diseño Lógico inicial (PE1) con los requisitos RF01–RF11, RNF06, RNF08 y RNF11 para la OTIGD de la Junta Nacional de Justicia, se identificaron tres problemas concretos de diseño en el núcleo de tramitación:

Problema 1 — Reglas de transición dispersas y ciclo de vida rígido (RF08, RF10, RF11): Un expediente solo puede derivarse en «Registrado» o «En trámite», jamás en «Observado» ni «Resuelto». Sin polimorfismo de estados, Expediente o DerivacionService deberían repetir bloques condicionales if/switch en cada operación (derivar, observar, resolver, subsanar), violando SRP y OCP.

Problema 2 — Reglas de derivación y plazos normativos acoplados al servicio (RF03, RF06, RNF11): En PE1, IReglaDerivacion solo devolvía un booleano cumple(), obligando a que DerivacionService mantuviera el método privado calcularVencimiento() y dejaba sin soporte las políticas diferenciadas por tipo de solicitud (p. ej., Seguridad de la Información con tope de 1 día hábil y competencia exclusiva de INFRA_SEG o Jefatura OTIGD).

Problema 3 — Acoplamiento directo de efectos secundarios en DerivacionService (RF09, RNF02, RNF06): En PE1 no existía el patrón Observer; DerivacionService invocaba en línea a IBitacora y a INotificador, generando alto acoplamiento y riesgo de revertir o bloquear la transacción ante fallos del canal de mensajería.

2.2 Catálogo de Patrones Aplicados (GRASP, SOLID y Comparación sin Patrón)

Tabla 2

Catálogo de patrones de diseño aplicados al Caso A (OTIGD – JNJ)

| Patrón (GoF) | Problema real que resuelve | Principios GRASP / SOLID | Clases en el diseño y prototipo |
| --- | --- | --- | --- |
| State | Transiciones permitidas según estado del expediente (RF08) y bloqueo de derivación en Observado/Resuelto. | GRASP: Polymorphism, High Cohesion. SOLID: SRP, OCP. | Expediente, IEstadoExpediente, EstadoRegistrado, EstadoEnTramite, EstadoObservado, EstadoResuelto. |
| Strategy | Validación y cálculo de plazos hábiles configurables por prioridad (Directiva JNJ) o por tipo técnico (RF06, RNF11). | GRASP: Protected Variations, Polymorphism. SOLID: OCP, SRP. | SelectorEstrategiaDerivacion, IReglaDerivacion, ReglaPorPrioridad, ReglaPorTipo. |
| Observer | Notificación automática al destinatario (CU04/RF09) y registro en bitácora inmutable (RNF02) al derivar sin acoplar el servicio. | GRASP: Low Coupling, Indirection. SOLID: DIP, OCP. | ISujetoDerivacion, PublicadorEventosDerivacion, IObservadorDerivacion, BitacoraAuditoriaObserver, NotificadorBandejaObserver. |

Nota. Elaboración propia basada en Gamma et al. (1994) y Larman (2004).

Patrón State (Ciclo de Vida del Expediente)

La entidad Expediente delega las operaciones derivar(), observar(), resolver() y subsanar() en su referencia actual a IEstadoExpediente. Alternativa sin patrón: mantener un atributo enumerado y repetir sentencias switch(estado) dentro de cada método de negocio; esa alternativa produciría una clase monolítica difícil de mantener y propensa a omitir validaciones al incorporar un quinto estado (p. ej., Archivado). Con State, la transición y las guardas de negocio residen únicamente en cada clase concreta (Figura 1).

Figura 1

Instancia del patrón State aplicada al ciclo de vida del expediente (OTIGD – JNJ)

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Patrón Strategy (Reglas Configurables de Derivación y Plazos)

IReglaDerivacion define un contrato completo que unifica aplicabilidad, validación del proveído y cálculo de fecha de vencimiento en días hábiles. SelectorEstrategiaDerivacion recibe la lista de estrategias configuradas e invoca la correspondiente (ReglaPorTipo para expedientes de Seguridad de la Información y ReglaPorPrioridad para el régimen general de la Directiva 166-2026-DG-JNJ). Alternativa sin patrón: codificar cadenas if/else dentro de DerivacionService para cada tipo de trámite, lo que violaría el principio Abierto/Cerrado (OCP) y RNF11 al obligar a editar y recompilar el servicio central ante cualquier nueva directiva administrativa (Figura 2).

Figura 2

Instancia del patrón Strategy aplicada a las reglas de derivación y plazos

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Patrón Observer (Notificación Automática y Bitácora Desacoplada)

Al confirmar la persistencia de una derivación, DerivacionService publica un objeto inmutable EventoExpedienteDerivado en ISujetoDerivacion (PublicadorEventosDerivacion). Dos observadores independientes reaccionan: BitacoraAuditoriaObserver registra la traza inmutable (RNF02) y NotificadorBandejaObserver dispara el envío asíncrono de CU04 hacia el ThreadPoolExecutor (RNF06). Alternativa sin patrón: inyectar directamente ambos componentes en DerivacionService, acoplando la lógica de negocio a cada nuevo canal de salida (p. ej., futura alerta SMS o integración SGD PERÚ) (Figura 3).

Figura 3

Instancia del patrón Observer aplicada a la notificación y auditoría de derivaciones

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

2.3 Refactoring Evidenciado (Antes / Después)

Durante la transición de Elaboración (PE1) a Construcción se detectaron tres smells concretos en DerivacionService y sus DTOs: (a) Feature Envy / Lógica incrustada en calcularVencimiento() dentro del servicio de aplicación, (b) Alto acoplamiento procedimental con IBitacora e INotificador en línea, y (c) Restricción estructural de ProveidoDTO que solo admitía Usuario como destino, impidiendo el flujo alterno 3a (derivación a bandeja de Equipo) y omitiendo los campos origen, destino, prioridad y plazo en Notificacion exigidos por RF09 (Figura 4).

Figura 4

Evidencia de refactoring sobre DerivacionService, ProveidoDTO y Notificacion (Antes / Después)

Nota. Elaboración propia. Comparación estructural entre el diseño lógico PE1 y la arquitectura refactorizada.

El fragmento siguiente evidencia la simplificación de código en DerivacionService tras extraer Strategy, State y Observer:

// ANTES (PE1 — acoplado): validación parcial, cálculo de vencimiento interno y efectos en línea// if (!regla.cumple(exp, dto)) throw ...;// LocalDate vence = calcularVencimiento(dto.getPrioridad(), dto.getPlazoDias());// bitacora.registrar(...); notificador.notificar(...);// DESPUÉS (Refactorizado — Strategy + State + Observer):IReglaDerivacion estrategia = selectorEstrategia.seleccionar(expediente, proveido);estrategia.validar(expediente, proveido);Plazo plazoCalculado = new Plazo(estrategia.calcularFechaVencimiento(hoy, proveido.getPlazoDias()),                                 estrategia.calcularPlazoMaximoDias(expediente, proveido));Derivacion derivacion = expediente.derivar(proveido, plazoCalculado, actor, numeroProveido);Expediente guardado = repositorio.guardar(expediente);publicadorEventos.notificarObservadores(new EventoExpedienteDerivado(guardado, derivacion, actor, ip, ahora));

3. Arquitectura Web, Interacciones y Componentes (Unidad IV)

3.1 Arquitectura Web Seleccionada y Trazabilidad a RNF

Se seleccionó una arquitectura web de cliente ligero (HTML5, JavaScript y Tailwind CSS) comunicada vía HTTPS/JSON sobre un servidor MVC/API REST (Spring Boot 3.4 / Java 17) organizado en capas y con orientación a servicios internos asíncronos mediante un ThreadPoolExecutor (10–50 hilos). Se descartó un esquema de cliente grueso con lógica de negocio en el navegador porque las reglas normativas de plazos, el control de acceso RBAC (RNF01) y la bitácora inalterable (RNF02) requieren autoridad y validación centralizada en el servidor (Figura 5).

Figura 5

Arquitectura web seleccionada (cliente ligero + MVC/REST + servicios asíncronos) trazada a RNF

Nota. Elaboración propia a partir de ISO/IEC 25010:2011 y Bass et al. (2021).

3.2 Diagrama de Secuencia de CU03 con Fragmentos Combinados

La Figura 6 actualiza el diagrama de secuencia de CU03 incorporando los fragmentos combinados UML 2.5.1 exigidos por la rúbrica 5.4: alt para control de permisos RBAC (flujo 2a), opt para la resolución de destino por Equipo (flujo alterno 3a), alt para transacción válida frente a excepciones de estado/reglas/persistencia (flujos 1b, 5a y 6a con rollback atómico sin notificar) y loop [intento = 1..3] para el reintento asíncrono de notificaciones en cola ante fallo del canal (flujo de excepción 7a).

Figura 6

Diagrama de secuencia de CU03: Derivar expediente con fragmentos combinados UML 2.5.1

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017): alt, opt, loop y mensaje asíncrono.

3.3 Diagrama de Componentes y Despliegue Final

La Figura 7 detalla los componentes desplegables del sistema con sus interfaces provistas (lollipop) y requeridas (socket) conforme a UML 2.5.1 (OMG, 2017), mientras que la Figura 8 muestra el diagrama de despliegue físico final alineado al prototipo real (sgd-otigd-api.jar sobre Java 17 / Docker, PostgreSQL 15 / H2 y stubs simulados de interoperabilidad estatal).

Figura 7

Diagrama de componentes del sistema con interfaces provistas y requeridas (UML 2.5.1)

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

Figura 8

Diagrama de despliegue físico final alineado al prototipo vertical

Nota. Elaboración propia. Notación UML 2.5.1 (OMG, 2017).

4. Prototipo Vertical Ejecutable (CU03) y Trazabilidad 1:1

En estricto cumplimiento de la Sección 6 de la Guía del Proyecto Integrador, el prototipo implementa únicamente el vertical slice del caso de uso crítico CU03 (Derivar expediente) más el soporte indispensable de CU04 (Notificar al destinatario) y CU11 (Autenticar usuario). No se implementaron funcionalidades fuera de alcance y las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ y SGD PERÚ) operan mediante stubs simulados.

Tabla 3

Matriz de trazabilidad 1:1 entre el diseño arquitectónico y las clases del prototipo

| Elemento en diseño (UML 4.2 / 4.6) | Archivo en prototipo (pe.gob.jnj.otigd.sgd.*) | Capa / Patrón verificado |
| --- | --- | --- |
| DerivacionController / ProveidoDTO | presentacion/DerivacionController.java, ProveidoDTO.java | Capa Presentación (API REST + validación RNF09) |
| AuthController / ExpedienteConsultaController | presentacion/AuthController.java, ExpedienteConsultaController.java | Capa Presentación (CU11 + consulta bandeja/bitácora) |
| DerivacionService / AuthService / ConsultaService | aplicacion/DerivacionService.java, AuthService.java, ConsultaService.java | Capa Aplicación (orquestación CU03, RBAC 15 min) |
| Expediente, Derivacion, Plazo, Notificacion, Usuario, Equipo | dominio/modelo/*.java (14 clases/enums) | Capa Dominio (entidades y objetos de valor) |
| IEstadoExpediente + 4 estados (State) | dominio/estado/IEstadoExpediente.java, Estado*.java | Patrón State (transiciones RF08) |
| IReglaDerivacion + Selector + ReglaPorPrioridad/Tipo (Strategy) | dominio/reglas/IReglaDerivacion.java, Regla*.java | Patrón Strategy (plazos hábiles y validación) |
| ISujetoDerivacion + Publicador + IObservadorDerivacion (Observer) | dominio/eventos/*.java | Patrón Observer (evento de derivación) |
| IExpedienteRepository, IBitacora, INotificador, IPlataformaEstadoStub | dominio/puertos/*.java | Puertos del dominio (DIP / RNF11) |
| ExpedienteRepositoryImpl + JPA + DatosSemillaInicializador | infraestructura/persistencia/*.java | Capa Infraestructura (H2 / PostgreSQL 15) |
| BitacoraAuditoria + BitacoraAuditoriaObserver | infraestructura/auditoria/*.java | Auditoría inmutable (RNF02) + Observer |
| NotificadorAsincrono + NotificadorBandejaObserver + BandejaDestinatario | infraestructura/notificaciones/*.java | Notificación asíncrona (RNF06) + cola reintentos (7a) |
| PlataformasEstadoStub / ConfiguracionArquitectura | infraestructura/simulados/*.java, configuracion/*.java | Stubs D.S. 098-2025-PCM y ThreadPool (50 hilos) |

Nota. Elaboración propia. Repositorio público: https://github.com/jack-jimenes/dsi-grupo3-tramite-otigd.

Las Figuras 9 y 10 muestran el prototipo vertical en ejecución real sobre Spring Boot 3.4: la Figura 9 evidencia una derivación exitosa de EXP-2026-0001 con actualización del estado a «En trámite», notificación automática entregada por el Observer asíncrono y registro en bitácora; la Figura 10 evidencia la simulación del flujo de excepción 7a sobre EXP-2026-0003 dirigido al equipo INFRA_SEG, donde la derivación persiste intacta mientras NotificadorAsincrono agota 3 reintentos y registra el incidente en cola y bitácora.

Figura 9

Evidencia de ejecución de CU03: derivación exitosa, bandeja Observer y bitácora RNF02

Nota. Elaboración propia. Captura real del prototipo ejecutándose en http://localhost:8080.

Figura 10

Evidencia de ejecución del flujo de excepción 7a: derivación hacia equipo y cola con 3 reintentos

Nota. Elaboración propia. Captura real del prototipo con falla simulada del servicio de notificaciones.

5. Plan, Casos de Prueba y Evidencias de Ejecución (Unidad IV)

5.1 Plan de Pruebas y Criterios de Aceptación

El plan de pruebas verifica el vertical slice CU03 + CU04 + CU11 combinando pruebas de integración de Caja Negra mediante MockMvc (partición de equivalencia y análisis de valores límite sobre el contrato REST) y pruebas unitarias de Caja Blanca medidas con JaCoCo 0.8.13 (cobertura de sentencias, decisiones y caminos independientes). Criterio de aceptación: 100 % de los casos diseñados en estado «Pasó» tras corrección de defectos y cobertura de instrucciones ≥ 80 % en dominio y aplicación.

5.2 Casos de Prueba — Caja Negra (CN01–CN14)

Tabla 4

Casos de prueba de Caja Negra sobre CU03 (partición de equivalencia y valores límite)

| ID | Entrada / Escenario de prueba | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- |
| CN01 | EXP-2026-0001 (Registrado), USUARIO esp.sistemas, NORMAL, plazo=2 (límite sup.) | HTTP 200, En trámite, ReglaPorPrioridad, notif ENTREGADA | HTTP 200, notif ENTREGADA, bitácora registrada | Pasó |
| CN02 | EXP-2026-0003 (Seguridad), EQUIPO INFRA_SEG (flujo 3a), URGENTE, plazo=1 | HTTP 200, ReglaPorTipo, bandeja INFRA_SEG | HTTP 200, bandeja INFRA_SEG con 1 notif | Pasó |
| CN03 | EXP-2026-0001, MUY_URGENTE, plazo=0 (límite inferior en el día) | HTTP 200, plazoAsignadoDias=0 | HTTP 200, plazoAsignadoDias=0 | Pasó |
| CN04 | EXP-2026-0001, NORMAL, plazo=1 (< máx. 2, flujo alterno 4a) | HTTP 200 aceptado con plazo=1 | HTTP 200, plazoAsignadoDias=1 | Pasó |
| CN05 | EXP-2026-0001, NORMAL, plazo=3 (límite sup. inválido > 2, exc. 5a) | HTTP 400 REGLA_DERIVACION | HTTP 400 REGLA_DERIVACION | Pasó |
| CN06 | EXP-2026-0001, NORMAL, plazo=-1 (límite negativo) | HTTP 400 REGLA_DERIVACION | HTTP 400 REGLA_DERIVACION | Pasó |
| CN07 | EXP-2026-0001, MUY_URGENTE, plazo=1 (> máx. 0) | HTTP 400 REGLA_DERIVACION | HTTP 400 REGLA_DERIVACION | Pasó |
| CN08 | EXP-2026-0002 (resp. esp.sistemas), destino esp.sistemas (exc. 5a) | HTTP 400 destino igual al actual | HTTP 400 REGLA_DERIVACION | Pasó |
| CN09 | EXP-2026-0004 (estado Observado, exc. 1b) | HTTP 409 ESTADO_INVALIDO (State) | HTTP 409 ESTADO_INVALIDO | Pasó |
| CN10 | EXP-2026-0005 (estado Resuelto, exc. 1b) | HTTP 409 ESTADO_INVALIDO (State) | HTTP 409 ESTADO_INVALIDO | Pasó |
| CN11 | Actor unidad.solicitante (sin permiso, exc. 2a RNF01) | HTTP 403 ACCESO_DENEGADO + bitácora | HTTP 403 + registro en bitácora | Pasó |
| CN12 | ID inexistente EXP-9999-0000 (exc. 1a) | HTTP 404 EXPEDIENTE_NO_ENCONTRADO | HTTP 404 EXPEDIENTE_NO_ENCONTRADO | Pasó |
| CN13 | Indicaciones vacías "" (exc. 4c RNF09) | HTTP 400 VALIDACION_CAMPOS | HTTP 400 VALIDACION_CAMPOS | Pasó |
| CN14 | Notificador con fallo simulado activo (exc. 7a) | HTTP 200, derivación conservada, 3 reintentos | HTTP 200, FALLIDA_EN_COLA (intentos=3) | Pasó |

Nota. Elaboración propia. Ejecución automatizada mediante CajaNegraDerivacionTest (JUnit 5 + MockMvc).

5.3 Casos de Prueba — Caja Blanca y Cobertura JaCoCo (CB01–CB13)

Las pruebas de Caja Blanca ejercitaron explícitamente las ramas de decisión en las máquinas de estado (IEstadoExpediente), la selección y cálculo de días hábiles en Strategy (excluyendo sábados y domingos), la reversión atómica sin disparo del Observer ante falla de base de datos (excepción 6a), la expiración de sesión a los 15 minutos (RNF01) y el bucle de reintentos en NotificadorAsincrono.

// Fragmento evaluado en Caja Blanca (CB03 — IReglaDerivacion.calcularFechaVencimiento)while (restantes > 0) {    fecha = fecha.plusDays(1);    DayOfWeek dia = fecha.getDayOfWeek();    if (dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY) { restantes--; }}// Fragmento evaluado en Caja Blanca (CB07 — NotificadorAsincrono.procesarConReintentos)for (int intento = 1; intento <= maxReintentos; intento++) {    try { if (simularFallo) throw ...; notif.registrarEntrega(intento); return bandeja.recibir(notif); }    catch (RuntimeException ex) { notif.registrarPendienteReintento(intento);        if (intento == 1) colaReintentos.offer(notif);        if (intento == maxReintentos) { notif.registrarFallo(intento); ... } }}

Tabla 5

Casos de prueba de Caja Blanca sobre caminos y ramas críticas

| ID | Clase / Método evaluado | Caminos y decisiones cubiertas | Estado |
| --- | --- | --- | --- |
| CB01 | EstadoRegistrado / EnTramite / Observado / Resuelto | Todas las transiciones válidas e inválidas de State (RF08) | Pasó |
| CB02 | EstadoRegistrado/EnTramite + FabricaEstadoExpediente | Ramas de motivo/resultado vacío y códigos desconocidos/nulos | Pasó |
| CB03 | SelectorEstrategiaDerivacion + ReglaPorPrioridad / Tipo | Selección de estrategia, tope min(prioridad,tipo) y salto de fin de semana | Pasó |
| CB04 | IReglaDerivacion.validarComun | Ramas de proveído nulo, destino vacío, trámite vacío y sin conformidad | Pasó |
| CB05 | DerivacionService.derivarExpediente (exc. 6a) | Fallo simulado de repositorio aborta y verifica 0 llamadas al Observer | Pasó |
| CB06 | AuthService.validarSesion (RNF01) | Rama de expiración determinística con Clock a los 16 min (> 15 min) | Pasó |
| CB07 | NotificadorAsincrono.procesarConReintentos | Fallo transitorio en intento 1 seguido de entrega exitosa en intento 2 | Pasó |
| CB08 | Plazo + DocumentoAdjunto | Ramas próximo a vencer, vencido y verificación SHA-256 (64 hex) | Pasó |
| CB09 | PublicadorEventosDerivacion | Ramas suscripción duplicada, nula, notificación y desuscripción | Pasó |
| CB10 | SelectorEstrategiaDerivacion | Rama sin estrategia aplicable (lanza ReglaDerivacionException) | Pasó |
| CB11 | NotificadorAsincrono.procesarConReintentos | Camino base P2: maxReintentos = 0, no entra al bucle | Pasó |
| CB12 | NotificadorAsincrono.procesarConReintentos | Camino base P3: fallo simulado con un solo intento, queda FALLIDA_EN_COLA y en bitácora | Pasó |
| CB13 | NotificadorAsincrono.procesarConReintentos | Camino base P4: bandeja caída en los 3 intentos (detectó el segundo defecto) | Pasó |

Nota. Elaboración propia. Ejecución automatizada mediante CajaBlancaCoberturaTest (JUnit 5 + Mockito).

Figura 11

Reporte real de cobertura de código generado con JaCoCo 0.8.13 (27/27 pruebas en verde)

Nota. Elaboración propia. Cobertura total verificada: 84.76 % instrucciones (4187/4940), 87.84 % líneas (1069/1217), 65.94 % ramas y 100 % en dominio.eventos y configuracion.

5.4 Resultados de Ejecución y Defecto Real Resuelto

En la primera ejecución integral de la suite (24 casos), 23 pruebas pasaron y CN11 falló al verificar la persistencia del registro ACCESO_DENEGADO en bitácora tras un intento no autorizado. El análisis de causa raíz evidenció un defecto arquitectónico real: como DerivacionService.derivarExpediente() está anotado con @Transactional, la excepción AccesoDenegadoException lanzada inmediatamente después de invocar bitacora.registrar() provocaba que Spring revirtiera (rollback) también el registro de auditoría, vulnerando RNF02. El defecto se resolvió anotando BitacoraAuditoria.registrar() con @Transactional(propagation = Propagation.REQUIRES_NEW), tras lo cual la re-ejecución completa alcanzó 24/24 pruebas exitosas (0 fallos, 0 omitidas).

Posteriormente, al completar los caminos base de NotificadorAsincrono.procesarConReintentos() (V(G) = 14 − 10 + 2 = 6), la prueba CB13 detectó un segundo defecto. Si la bandeja de notificaciones fallaba en todos los intentos, el último reintento volvía a invocar bandeja.recibir() dentro del bloque catch, la excepción escapaba y no se registraba el evento NOTIFICACION_EN_COLA en la bitácora, lo que incumplía el flujo 7a y RNF02. CN14 no lo evidenciaba porque solo activa el fallo simulado. Se protegió esa llamada con un bloque try/catch y la suite completa (14 casos de Caja Negra y 13 de Caja Blanca) alcanzó 27/27 casos aprobados, sin fallos ni omisiones.

Referencias

Ambler, S. W. (2005). The Agile Unified Process (AUP). Ambysoft.

Bass, L., Clements, P., & Kazman, R. (2021). Software architecture in practice (4.ª ed.). Addison-Wesley.

Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). Design patterns: Elements of reusable object-oriented software. Addison-Wesley.

International Organization for Standardization & International Electrotechnical Commission. (2011). Systems and software engineering — Systems and software quality requirements and evaluation (SQuaRE) — System and software quality models (ISO/IEC 25010:2011).

International Organization for Standardization, International Electrotechnical Commission & Institute of Electrical and Electronics Engineers. (2011). Systems and software engineering — Architecture description (ISO/IEC/IEEE 42010:2011).

Kruchten, P. B. (1995). Architectural blueprints — The "4+1" view model of software architecture. IEEE Software, 12(6), 42–50.

Larman, C. (2004). Applying UML and patterns: An introduction to object-oriented analysis and design and iterative development (3.ª ed.). Prentice Hall.

Object Management Group. (2013). Business Process Model and Notation (BPMN), Version 2.0.2.

Object Management Group. (2017). OMG Unified Modeling Language (UML), Version 2.5.1.

Resolución de Dirección General N.° 166-2026-DG-JNJ: Aprobar la Directiva para la Gestión Documental en la Junta Nacional de Justicia. (2026, 23 de septiembre). Junta Nacional de Justicia.
