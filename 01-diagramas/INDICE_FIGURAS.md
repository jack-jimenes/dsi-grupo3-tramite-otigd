# Índice de Diagramas y Evidencias Visuales (`01-diagramas/`)

Todos los diagramas fueron generados en formato vectorial (`svg/`) y renderizados en alta resolución (`png/`) respetando las especificaciones **UML 2.5.1 (OMG, 2017)** y **BPMN 2.0 (OMG, 2013)** y la paleta institucional establecida por el Grupo 3.

| N.° | Archivo PNG | Descripción | Estado / Novedad |
|---|---|---|---|
| 01 | `png/01_bpmn_as_is_corregido.png` | Proceso actual de atención de solicitudes tecnológicas (AS-IS) | Corregido (sin solapamiento de ícono, con rótulo y nota APA 7) |
| 02 | `png/02_bpmn_to_be.png` | Proceso propuesto automatizado con SGD-OTIGD (TO-BE) | Nuevo (Unidad I/IV) |
| 03 | `png/03_casos_de_uso_corregido.png` | Diagrama de Casos de Uso del Sistema (`CU01`–`CU11`) | Corregido (`CU11 Autenticar usuario`) |
| 04 | `png/04_modelo_dominio_corregido.png` | Modelo Conceptual de Dominio (Larman, 2004) | Corregido (`0..*`, enlace a `Equipo`, clases completas) |
| 05 | `png/05_vista_logica_corregida.png` | Vista Lógica 4+1 (capas, servicios, patrones y puertos) | Corregido (sin solapamiento `«realize»`, incluye `Observer`) |
| 06 | `png/06_vista_procesos_actualizada.png` | Vista de Procesos 4+1 (ThreadPool, Worker asíncrono y cola 7a) | Actualizado |
| 07 | `png/07_vista_desarrollo_actualizada.png` | Vista de Desarrollo 4+1 (paquetes Java y regla de dependencias) | Actualizado (`estado/`, `reglas/`, `eventos/`) |
| 08 | `png/08_vista_fisica_corregida.png` | Vista Física 4+1 / Despliegue (`sgd-otigd-api.jar`, PostgreSQL 15, Stubs) | Corregido (cliente ligero sin `.war`, nombres reales) |
| 09 | `png/09_clases_diseno_v2.png` | Diagrama de Clases de Diseño v2 (trazabilidad 1:1 con Java) | Actualizado (State + Strategy + Observer + DTOs) |
| 10 | `png/10_estados_expediente_v2.png` | Diagrama de Estados del Expediente (`IEstadoExpediente`) | Actualizado (alineado a `State` y `Observer`) |
| 11 | `png/11_patron_state.png` | Instancia del Patrón **State** en el dominio OTIGD–JNJ | Nuevo (Unidad III) |
| 12 | `png/12_patron_strategy.png` | Instancia del Patrón **Strategy** en el dominio OTIGD–JNJ | Nuevo (Unidad III) |
| 13 | `png/13_patron_observer.png` | Instancia del Patrón **Observer** en el dominio OTIGD–JNJ | Nuevo (Unidad III) |
| 14 | `png/14_refactoring_antes_despues.png` | Evidencia visual de Refactoring (PE1 acoplado → diseño con patrones) | Nuevo (Unidad III, Rúbrica 5.3) |
| 15 | `png/15_secuencia_cu03_combinados.png` | Diagrama de Secuencia `CU03` con fragmentos combinados (`alt`, `opt`, `loop`) | Nuevo (Unidad IV, Rúbrica 5.4) |
| 16 | `png/16_componentes_uml251.png` | Diagrama de Componentes UML 2.5.1 (interfaces provistas/requeridas) | Nuevo (Unidad IV) |
| 17 | `png/17_arquitectura_web_capas_mvc_soa.png` | Arquitectura Web (Cliente ligero + MVC/REST + Servicios) trazada a RNF | Nuevo (Unidad IV, Rúbrica 5.4) |
| 18 | `png/18_grafo_flujo_procesarConReintentos.png` | Grafo de flujo de `NotificadorAsincrono.procesarConReintentos()` para caja blanca (V(G) = 6) | Nuevo (Unidad IV, auditoría S15) |
| — | `capturas-prototipo/*.png` | Capturas reales del prototipo ejecutándose y reporte JaCoCo | Evidencias en vivo (Unidad IV) |
