# SGD OTIGD–JNJ

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Mesa de Partes, Jefatura OTIGD y especialistas consultan y derivan expedientes con proveído y notificación. El rol Unidad solicitante puede consultar sin permiso para derivar. El Grupo 3 presenta y evalúa el prototipo académico según la rúbrica oficial de DSI.

## Product Purpose

Demostrar el caso de uso CU03: Derivar expediente, con trazabilidad entre requisitos, diseño, implementación y pruebas. El éxito consiste en completar ese flujo y cumplir la rúbrica; CU04: Notificar al destinatario y CU11: Autenticar usuario son soporte indispensable.

## Operating Context

Prototipo académico del Caso A, OTIGD–JNJ, desarrollado por el Grupo 3. La aplicación permite consultar la bandeja y el detalle, completar la derivación, revisar el proveído y seguir la entrega de la notificación. La bitácora está reservada a Jefatura. Un modo demostración permite mostrar trazabilidad técnica durante la exposición sin introducirla en el flujo habitual.

## Capabilities and Constraints

- Respetar `02-prototipo-sgd-otigd/docs/API_V2.md`: campos, endpoints, roles, errores, control de concurrencia y sesión.
- Mantener el alcance CU03 con soporte CU04 y CU11. No incorporar CRUD adicionales ni integraciones reales con plataformas del Estado; preservar `PlataformasEstadoStub.java`.
- Usar datos ficticios y no presentar la demostración como servicio estatal en producción.
- Stack existente: HTML5, JavaScript nativo con módulos ES, Tailwind CSS 3.4.17 compilado; recursos estáticos servidos por Spring Boot 3.4.5 y Java 17. No se ha autorizado migrar de stack.
- Sin CDN ni recursos externos; respetar la CSP. No usar `innerHTML` con datos del servidor, scripts, estilos ni manejadores en línea.
- Editar las fuentes de estilos y regenerar el CSS con `02-prototipo-sgd-otigd/build-css.sh`.
- Ejecutar `mvn clean verify` desde el prototipo antes de abrir un PR. No se ha solicitado abrir un PR en esta fase.
- Conservar trazabilidad de nombres de clases de diseño con la implementación Java conforme a AGENTS.md.
- Antes de implementar el rediseño, presentar imágenes de las pantallas y revisarlas con el usuario.

## Brand Commitments

Diseño aprobado: `.impeccable/mocks/aligned-responsive/desktop.png` y `mobile.png`. Paleta azul marino #172D4D y lima #A4C955; superficies planas claras sin relieves. En escritorio, sidebar en isla con bordes superior e inferior alineados con los paneles; en móvil, navegación compacta y una columna. Las pantallas restantes deben continuar este diseño sin reabrir la dirección visual.

Conservar el nombre y contexto institucional OTIGD–JNJ y la identificación como prototipo académico. El usuario pide una interfaz intuitiva, profesional y contemporánea, que no parezca antigua, con colores apropiados para la gestión documental institucional. El usuario confirmó únicamente la distribución «Mesa de trabajo» (navegación lateral, índice de expedientes y detalle amplio). En su última revisión rechazó las tres propuestas Soft UI y revocó el uso de neumorfismo, relieves y sombras excesivas. Pide cambiar los colores e imitar el diseño visual de esta referencia conservando aquella distribución: https://dribbble.com/shots/26816259-Finance-Management-Web-Dashboard-UI-UX-Design. La imagen exacta de referencia está disponible en `02-prototipo-sgd-otigd/dashboard-template` (WebP) y ya fue inspeccionada. Su lenguaje visual usa navegación blanca, fondo gris claro, módulos planos blancos, texto casi negro de pesos moderados y acentos verde lima; sustituye la paleta azul/teal de propuestas anteriores. Las seis pantallas complementarias y la tipografía Manrope ya fueron aprobadas; el trabajo actual es su implementación y verificación en la rama `rediseno-frontend-otigd`.

## Evidence on Hand

- Reglas del proyecto: `AGENTS.md` y `00-base-oficial/`.
- Informe: `04-hito-s16-informe-final/Informe_Final_DSI_Grupo3_CasoA.md`.
- Implementación: `02-prototipo-sgd-otigd/src/main/resources/static/`.
- Contrato REST y guía frontend: `02-prototipo-sgd-otigd/docs/API_V2.md` y `docs/FRONTEND.md`.
- Capturas de la interfaz existente: `01-diagramas/capturas-prototipo/v2/`.
- Pruebas y evidencias: `02-prototipo-sgd-otigd/src/test/` y `evidencias/`. Las métricas documentadas no sustituyen una nueva ejecución de pruebas al implementar.

## Product Principles

1. Guiar la derivación con información suficiente sobre destinatario, prioridad, plazo y proveído antes de confirmar.
2. Mostrar el estado real del servidor y acciones de recuperación claras; no simular capacidades ausentes del contrato.
3. Mantener vocabulario de negocio en el flujo normal y reservar los detalles técnicos para la demostración.
4. Preservar el alcance académico, la seguridad y la trazabilidad durante cualquier mejora de interfaz.

## Accessibility & Inclusion

Preservar etiquetas asociadas a los campos, navegación por teclado, foco visible y gestionado en diálogos, contraste y estados que no dependan únicamente del color. Mantener la adaptación móvil y el soporte de movimiento reducido existentes. La guía del frontend declara WCAG 2.2 AA como objetivo; cualquier cambio debe verificarse antes de afirmar conformidad.
