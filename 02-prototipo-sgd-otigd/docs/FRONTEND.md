# Cliente web del SGD-OTIGD

Interfaz de cliente ligero del prototipo (CU11 Autenticar usuario, CU03 Derivar expediente y CU04 Notificar al
destinatario, más la consulta de expedientes y la bitácora). Consume exclusivamente el contrato de
[`API_V2.md`](API_V2.md) y se sirve desde el propio Spring Boot: `mvn spring-boot:run` publica la interfaz completa en
`http://localhost:8080` sin internet, sin CDN y sin Node.

## Rediseño de interfaz (rama `ui/rediseno-premium-otigd`)

Segunda iteración visual sobre la misma arquitectura (HTML, módulos ES y Tailwind 3.4.17 compilado; sin
frameworks, sin CDN, sin cambios en la API ni en la lógica de negocio). La dirección es **sobriedad institucional**:
tinta azul marino, papel blanco, líneas finas, un único acento lima para lo activo y movimiento breve
(150–260 ms) que acompaña la tarea. Las metáforas vienen del trámite en papel.

| Pantalla | Qué cambió |
|---|---|
| Inicio de sesión | Panel institucional con trama de guilloché (como el papel de seguridad), titular editorial, recorrido Mesa de Partes → Jefatura → Especialista con un pulso que viaja entre paradas, y cuentas de demostración como tarjetas con avatar. |
| Marco | Lateral de altura completa con indicador lima animado, contador de no leídas en el menú, perfil con iniciales. Cabecera con migas de pan y contador de inactividad en forma de anillo que se vacía. |
| Bandeja | Saludo con fecha y franja de indicadores (En bandeja, Por derivar, En trámite, Observados) que funcionan como filtros rápidos. Filas con señal de prioridad en el borde, plazo en lenguaje natural ("Vence mañana", "Venció hace 2 días"), entrada escalonada y atajo `/` para buscar. |
| Detalle | Folio del expediente, título en serif, **ciclo de vida** Registrado → En trámite/Observado → Resuelto (refleja el estado real; ilustra el patrón State), datos en rejilla con iconos y la hoja de ruta como folios numerados. |
| Derivación (CU03) | Pasos Datos → Revisión → Emitido, control segmentado persona/equipo, tarjetas de prioridad y **vista previa en vivo del proveído** en pantallas anchas. Al emitir, una marca de confirmación se dibuja y el sello de recepción se estampa cuando la notificación llega. |
| Notificaciones y bitácora | Encabezados editoriales, avatares, punto de "nueva" con onda, salida animada al marcar como leída y filas escalonadas. |
| Avisos | Icono en recuadro, línea de tiempo restante que se pausa con el puntero o el foco, y salida suave. Se ubican sobre el pie para no tapar controles. |

Se mantienen todos los contratos anteriores: CSP (`script-src 'self'`, sin estilos en línea; las variables
dinámicas como `--i` o el avance del anillo se asignan por CSSOM), `textContent` para todo dato, foco visible,
`prefers-reduced-motion` y las pruebas FE01–FE03.

## Rediseño anterior (rama `rediseno-frontend-otigd`)

El cliente usa Manrope autoalojada (licencia OFL incluida), con Public Sans como respaldo y Source Serif 4 para el documento del proveído. Se mantiene HTML, módulos ES y Tailwind 3.4.17 compilado con `bash build-css.sh`; no requiere Node al ejecutar el prototipo.

La navegación ocupa una isla azul marino `#172D4D`, alineada arriba y abajo con la bandeja y el detalle. El botón principal comparte ese color; la selección usa lima `#A4C955` sobre fondo suave `#F1F7E5`. Las superficies blancas sobre `#F4F4F3` no tienen sombras ni relieves. Las variables del bloque «Diseño aprobado» en `tailwind.input.css` sustituyen los valores históricos de la sección 3.

- Desde 1180 px: navegación, lista y detalle simultáneos; columnas flexibles y bordes alineados.
- Entre 900 y 1179 px: navegación lateral y una vista de lista o detalle para evitar columnas estrechas.
- Menos de 900 px: botón Menú con estado expandido, cierre con Escape y retorno del foco; lista y detalle en vistas separadas. Los campos y metadatos se apilan.
- La derivación conserva el diálogo nativo, el foco protegido, la confirmación al descartar y todas las validaciones. En escritorio ocupa el espacio de contenido; en móvil, la pantalla completa. La bandeja subyacente se oculta durante la tarea.
- Los estados del documento y la entrega se leen de la API: no se copian números, fechas ni textos añadidos por las imágenes de propuesta.

La CSP, los permisos y los stubs estatales mantienen el contrato existente. No se agregan endpoints ni dependencias de ejecución. Las pruebas de navegador son evidencia de los tamaños y recorridos verificados, no una certificación integral de WCAG.

### Altura de pantalla y logos

Todas las plantillas se limitan a `100dvh`: cabecera y pie permanecen dentro del viewport y el contenido largo utiliza scroll interno. En escritorio, lista y detalle pueden desplazarse independientemente; el estado vacío conserva la altura del panel. El ingreso tiene scroll en sus áreas y en móvil en la vista de acceso. El menú móvil se superpone con altura limitada. `ResizeObserver` mantiene el diálogo de derivación alineado con el espacio real al redimensionar o mostrar el banner de conexión.

Las imágenes de marca están en `src/main/resources/static/img/` y se sirven localmente: `otigd-logo.png` en sidebar e ingreso, `otigd-symbol.png` en cabecera móvil. Se conserva proporción y transparencia, con texto alternativo en el logo completo y símbolo decorativo en móvil.

## 1. Estructura

```
src/main/resources/static/
├── index.html                 Estructura estática: login, cabecera, pie y diálogo de inactividad
├── favicon.svg
├── css/
│   ├── tailwind.input.css     Fuente de estilos: variables de diseño y componentes
│   └── app.css                CSS compilado y minificado (se versiona; no se edita a mano)
├── fonts/                     Public Sans y Source Serif 4 (woff2, subconjunto latino) con sus licencias OFL
└── js/                        Módulos ES, sin variables globales ni manejadores en línea
    ├── main.js                Arranque, enrutador por hash y enlace entre módulos
    ├── api.js                 Cliente REST: X-Session-Token, ProblemDetail, 401 y errores de red
    ├── ui.js                  Nodos seguros, iconos SVG, avisos, diálogos, pestañas, esqueletos y fechas es-PE
    ├── auth.js                CU11: login, bloqueo 423, cabecera de sesión y contador de inactividad
    ├── etiquetas.js           Vocabulario de negocio: insignias, catálogo de prioridades y textos legibles
    ├── expedientes.js         Bandeja con búsqueda, filtros y paginación; detalle con pestañas
    ├── derivacion.js          CU03: panel de derivación en dos pasos y seguimiento de la notificación
    ├── notificaciones.js      CU04: campana y "Mis notificaciones"
    ├── bitacora.js            Bitácora de auditoría (solo Jefatura OTIGD)
    └── demo.js                Modo demostración: panel de trazabilidad técnica

tailwind.config.js             Configuración de Tailwind: apunta a las variables de diseño
build-css.sh                   Recompila css/app.css
```

### Rutas

| Ruta | Pantalla | Quién la ve |
|---|---|---|
| `#/bandeja` | Bandeja de expedientes | Todos los roles |
| `#/expedientes/{id}` | Bandeja con el detalle del expediente | Todos los roles |
| `#/notificaciones` | Mis notificaciones | Todos los roles |
| `#/bitacora` | Bitácora de auditoría | Solo `JEFATURA_OTIGD`; otros roles ven un aviso de acceso restringido |

El alcance se limita a esas pantallas (Guía, sección 6): no hay registro de expedientes, administración de usuarios ni
CRUD. Las plataformas del Estado solo se muestran, como stubs, en el modo demostración.

## 2. Recompilar el CSS

El CSS se compila con el **CLI standalone de Tailwind CSS v3.4.17** (un ejecutable, sin Node). El ejecutable no se
versiona.

1. Descargar `tailwindcss-windows-x64.exe` (o la variante de Linux o macOS) de la página de releases de Tailwind CSS
   v3.4.17 y guardarlo como `~/.cache/tailwindcss/tailwindcss-v3.4.17.exe`, o indicar su ruta en `TAILWIND_BIN`.
2. Desde `02-prototipo-sgd-otigd/`:

```bash
./build-css.sh            # compila y minifica src/main/resources/static/css/app.css
./build-css.sh --watch    # recompila al guardar (desarrollo)
```

- El script conserva el aviso de licencia de Tailwind sin su dirección web y falla si el CSS generado contiene una URL
  externa (`FrontendEstaticoTest` también lo verifica).
- Tailwind solo genera las clases que encuentra **escritas literalmente** en `index.html` y `js/**/*.js`. Por eso el
  código nunca arma nombres de clase por concatenación (`'aviso-' + tipo`); usa mapas con el nombre completo.
- Después de cambiar estilos o JS con la app en marcha, el navegador puede conservar módulos anteriores en caché (ver
  la sección 6.8).

## 3. Variables de diseño

Todas están en `css/tailwind.input.css` (`:root`) y `tailwind.config.js` las expone como utilidades
(`bg-azul-900`, `text-tinta-2`, `rounded-lg`, `shadow-2`…). Los colores se guardan como canales RGB para admitir
opacidad (`bg-azul-900/80`).

### Color (contraste medido según WCAG 2.2)

| Variable | Hex | Uso | Contraste |
|---|---|---|---|
| `--c-azul-900` | `#1F3864` | Cabecera, botón primario | Blanco sobre él: 11,6:1 |
| `--c-azul-950` | `#182C4F` | Hover del primario, fondo del modo demostración | Blanco: 13,6:1 |
| `--c-azul-700` | `#2F5597` | Enlaces, foco, información | Sobre blanco: 7,3:1 |
| `--c-azul-200` | `#9EB3D8` | Texto secundario sobre azul | Sobre `#1F3864`: 5,5:1 |
| `--c-tinta` | `#1B2433` | Texto principal | Sobre blanco: 15,6:1 |
| `--c-tinta-2` | `#4E586A` | Texto secundario | Sobre blanco: 7,2:1; sobre fondo: 6,5:1 |
| `--c-borde-fuerte` | `#7D879A` | Borde de campos | 3,6:1 (≥ 3:1, criterio 1.4.11) |
| `--c-fondo` | `#F2F4F7` | Fondo de la aplicación | — |
| `--c-exito` / `--c-exito-fondo` | `#1D6B3B` / `#E7F2EB` | Entregada, en plazo, íntegro | 5,7:1 |
| `--c-aviso` / `--c-aviso-fondo` | `#8A4B00` / `#FCF1DE` | Vence hoy, observado, en cola | 6,1:1 |
| `--c-error` / `--c-error-fondo` | `#A3262A` / `#FAE9E9` | Vencido, errores | 6,2:1 |
| `--c-info` / `--c-info-fondo` | `#2F5597` / `#EAF0F9` | En trámite, avisos informativos | 6,4:1 |
| `--c-franja` | `#B3121F` | Franja bajo la cabecera y contador de la campana | Decorativa; blanco sobre ella: 7,0:1 |

### Tipografía, espaciado, radios y sombras

| Grupo | Valores |
|---|---|
| Familias | Public Sans (interfaz), Source Serif 4 (proveído y títulos de expediente), monoespaciada del sistema con cifras tabulares (códigos `EXP-…`, `PROV-…`) |
| Escala | 12 / 14 / 15 / 17 / 20 / 24 / 30 px; cuerpo 14–15 px y texto secundario 12–13 px |
| Espaciado | `--space-1` a `--space-8`: 4, 8, 12, 16, 20, 24, 32 y 48 px |
| Radios | `--radius-sm` 4 px, `--radius-md` 6 px, `--radius-lg` 10 px |
| Sombras | `--shadow-1` (tarjetas) y `--shadow-2` (paneles, diálogos y avisos) |

### Componentes

Botones (`btn-primario`, `btn-secundario`, `btn-fantasma`, `btn-peligro`), campos (`campo`, `etiqueta`, `ayuda`,
`error-campo`), avisos en línea (`aviso-*`), insignias (`insignia-*`, siempre con icono y texto), filas de la bandeja,
pestañas, línea de tiempo (`hito`), documento del proveído (`hoja-proveido`), sello de recepción (`sello-*`),
interruptor (`role="switch"`), tabla responsiva, esqueletos de carga, avisos flotantes y panel lateral sobre `<dialog>`.

## 4. Seguridad del cliente

- **Nada de HTML con datos.** Todo texto se inserta con `textContent` mediante `el()` de `ui.js`; el código no usa
  `innerHTML`. Un trámite `<img src=x onerror=alert(1)>` se muestra como texto en el proveído, la notificación y la
  bitácora (verificado en el navegador).
- **Compatible con la CSP** del servidor (`script-src 'self'`, estilos solo de `'self'`): sin scripts, estilos ni
  manejadores en línea. Los únicos estilos dinámicos (ancho de la barra de tiempo del modo demostración) se asignan por
  CSSOM, que la CSP permite.
- **Sesión en `sessionStorage`**: el token se borra al cerrar la pestaña, al cerrar sesión o ante cualquier 401.
- **El rol no se elige en el cliente**: nombre y rol se leen siempre de `GET /api/auth/session`. El cliente solo
  oculta opciones; la autorización real la hace el servidor (403).

## 5. Comportamiento relevante por caso de uso

- **CU11.** Errores claros para 401 y 423, con cuenta regresiva según `Retry-After`. Contador de inactividad de
  15 minutos en la cabecera; a los 2 minutos del final abre "Su sesión está por cerrarse" con "Seguir conectado", que
  consulta `/api/auth/session`. Ante un 401, vuelve al login con "Su sesión expiró".
- **Bandeja y detalle.** Búsqueda (`q`), filtros por estado, prioridad y vencimiento, paginación de 10 en 10,
  insignias de estado y plazo, esqueletos de carga y estados vacíos con una acción. El detalle tiene las pestañas Hoja
  de ruta, Proveídos y Adjuntos (con la integridad SHA-256 verificada por el servidor).
- **CU03.** El botón "Derivar" se deshabilita con `aria-disabled`, un tooltip y el `motivoNoDerivable` visible.
  - **Destinatarios:** el combo excluye al responsable actual y, para Seguridad de la Información, ofrece solo
    Infraestructura y Seguridad, sus integrantes y Jefatura OTIGD.
  - **Plazo:** al cambiar la prioridad se ajusta al máximo del catálogo, con el tope del tipo de solicitud cuando
    corresponde.
  - **Validación:** contadores de 150 y 1000 caracteres, errores por campo (también los de `errores[]` del servidor),
    paso de revisión con el proveído completo, y 409 con "Recargar expediente".
- **CU04.** Tras el 201, el sello del proveído y un aviso flotante pasan de "Enviando…" a "Entregada" o "En cola de
  reintento". Para eso se consulta `/api/derivaciones/{n}/notificacion` cada 500 ms durante 10 s como máximo. "Mis
  notificaciones" muestra las del usuario y su equipo, con la campana de no leídas y "Marcar como leída".
- **Modo demostración.** Es un interruptor en el pie que abre un panel no modal con la trazabilidad de la última
  derivación: estrategia aplicada, transición de estado, observadores, tiempo frente al límite de 3 s (RNF06), estado de
  la notificación y stubs de plataformas del Estado.
  - Jefatura OTIGD tiene además "Simular fallo del notificador".
  - Es el único lugar de la interfaz con nombres de patrones y requisitos.

## 6. Decisiones de diseño

1. **Tailwind compilado y no CDN** (hallazgo C8). El CDN de desarrollo no es apto para producción y deja la demo sin
   estilos si no hay internet. El CSS compilado pesa unos 42 KB y se versiona.
2. **Fuentes autoalojadas.** Public Sans es una tipografía libre pensada para interfaces de gobierno y Source Serif 4
   se reserva para el proveído. Ambas tienen licencia OFL y suman unos 77 KB, así la apariencia es la misma en
   cualquier equipo o proyector.
3. **El proveído como documento.** El paso de revisión muestra el proveído tal como se emite, y el sello de recepción
   es el indicador real del estado de la notificación. Reproduce el "cargo" en papel que conoce el operador de Mesa de
   Partes. Con `prefers-reduced-motion` el sello aparece sin animación.
4. **Lenguaje de negocio** (F9). En la interfaz normal no aparecen patrones, requisitos ni clases Java. Los textos que
   redacta el servidor se vuelven legibles: las prioridades usan las etiquetas del catálogo y las fechas ISO pasan a
   formato `es-PE` en hora de Lima (`textoLegible`).
5. **Campana sin sondeo periódico.** Cada petición renueva la sesión, así que un sondeo automático impediría que la
   sesión expire por inactividad. La campana se actualiza al navegar y tras cada derivación.
6. **Modo demostración no modal.** Permite seguir derivando mientras se expone. En pantallas anchas desplaza el
   contenido y los avisos para no taparlos. Se recuerda al cambiar de usuario, y la traza se borra al cerrar sesión.
7. **Avisos dentro de los diálogos.** Un `<dialog>` modal deja inerte el resto de la página, así que la zona de avisos
   se mueve dentro del diálogo abierto para que siga visible y accesible.
8. **Limitaciones del contrato (no se simulan en el cliente).**
   - **Responsable actual:** la API no expone su código, así que la exclusión del combo se basa en el texto
     `responsableActual` (`Nombre (usuario)` o `Equipo X`).
   - **Simular fallo:** no existe un GET de su estado, así que se recuerda en la pestaña y el control se oculta si el
     servidor responde 403 o 404.
   - **Trazabilidad:** solo llega en la respuesta del `POST`, así que el panel muestra la última derivación hecha desde
     ese navegador.
   - **Caché:** Spring sirve los recursos estáticos sin `Cache-Control`, así que tras actualizar el JS conviene recargar
     sin caché (Ctrl+Mayús+R). La solución definitiva es `spring.web.resources.cache.cachecontrol.no-cache=true` en
     `application.yml`, fuera del alcance de este trabajo.

## 7. Accesibilidad (WCAG 2.2 AA)

- Todos los campos tienen `label for`; errores asociados con `aria-describedby` y `aria-invalid`.
- `aria-live` en avisos flotantes, mensajes del login, resultados de la bandeja y sello de la notificación; los errores
  usan `role="alert"`.
- Foco visible de 2 px en todos los controles; enlace "Saltar al contenido"; foco atrapado en diálogos y en el panel de
  derivación (Tab y Mayús+Tab circulan dentro, Escape cierra con confirmación si hay datos sin enviar) y retorno del
  foco al control que los abrió.
- Navegación por teclado en la bandeja (flechas, Inicio y Fin) y en las pestañas (patrón `tablist`).
- Estados con icono y texto, nunca solo con color; contraste ≥ 4,5:1 en texto y ≥ 3:1 en bordes de campos.
- `prefers-reduced-motion` desactiva animaciones; diseño responsivo desde 360 px sin desplazamiento horizontal.
- Comprobación automatizada en el navegador: sin campos sin etiqueta, controles sin nombre, IDs duplicados ni
  referencias ARIA rotas en ninguna pantalla.

## 8. Pruebas y verificación

`FrontendEstaticoTest` (FE01–FE03) verifica tres cosas:

- `index.html` y todos sus recursos, módulos importados y fuentes responden 200.
- Los archivos del cliente no contienen URL externas (solo se admite el espacio de nombres SVG del W3C).
- Ningún archivo usa `innerHTML`, scripts, estilos o manejadores en línea.

Verificación manual en el navegador, sin errores de JavaScript en consola:

1. Login con clave incorrecta, bloqueo tras 5 intentos y login correcto.
2. Filtrar la bandeja y abrir un expediente.
3. Derivar y ver la notificación entregada.
4. Ver la bitácora como jefatura y comprobar que otro rol no la ve.
5. Expiración de sesión y aviso de inactividad.
6. Expediente observado con la derivación bloqueada.
7. Simular el fallo y ver "En cola de reintento".
8. Derivar con `<img src=x onerror=alert(1)>` en el trámite y verlo como texto.
9. Vista en 360 px.

La primera pantalla carga 13 recursos, todos del propio servidor (unos 259 KB sin comprimir).

Capturas de cada pantalla y estado relevante: [`01-diagramas/capturas-prototipo/v2/`](../../01-diagramas/capturas-prototipo/v2).
