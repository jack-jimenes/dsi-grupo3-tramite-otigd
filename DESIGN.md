---
name: "SGD OTIGD–JNJ"
description: "Mesa de trabajo documental con navegación navy, selección lima y superficies planas."
colors:
  azul-950: "rgb(16 34 58)"
  azul-900: "rgb(23 45 77)"
  azul-700: "rgb(37 75 135)"
  azul-200: "rgb(196 207 222)"
  azul-100: "rgb(226 234 244)"
  azul-050: "rgb(239 243 248)"
  lima: "rgb(164 201 85)"
  seleccion: "rgb(241 247 229)"
  nav-activa: "#294363"
  lima-borde: "#647b2c"
  tinta: "rgb(20 24 30)"
  tinta-2: "rgb(79 85 94)"
  borde: "rgb(223 227 232)"
  borde-fuerte: "rgb(125 135 154)"
  fondo: "rgb(244 244 243)"
  papel: "rgb(255 255 255)"
  exito: "rgb(29 107 59)"
  exito-fondo: "rgb(231 242 235)"
  aviso: "rgb(138 75 0)"
  aviso-fondo: "rgb(252 241 222)"
  error: "rgb(163 38 42)"
  error-fondo: "rgb(250 233 233)"
  info: "rgb(47 85 151)"
  info-fondo: "rgb(234 240 249)"
typography:
  display:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "38px"
    fontWeight: 600
    lineHeight: 1.25
  headline:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "27px"
    fontWeight: 700
    lineHeight: 1.3
  title:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "24px"
    fontWeight: 600
    lineHeight: "30px"
  body:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: "22px"
  label:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "14px"
    fontWeight: 600
    lineHeight: "20px"
  button:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "14px"
    fontWeight: 650
    lineHeight: "20px"
  caption:
    fontFamily: "Manrope, Public Sans, sans-serif"
    fontSize: "12px"
    lineHeight: "16px"
  document-title:
    fontFamily: "Source Serif 4, Cambria, Georgia, Times New Roman, serif"
    fontSize: "20px"
    fontWeight: 600
    lineHeight: "28px"
  document-body:
    fontFamily: "Source Serif 4, Cambria, Georgia, Times New Roman, serif"
    fontSize: "15px"
    lineHeight: "24px"
rounded:
  sm: "4px"
  md: "8px"
  lg: "12px"
  island: "20px"
  full: "9999px"
spacing:
  "1": "4px"
  "2": "8px"
  "3": "12px"
  "4": "16px"
  "5": "20px"
  "6": "24px"
  "7": "32px"
  "8": "48px"
components:
  button-primary:
    backgroundColor: "{colors.azul-900}"
    textColor: "{colors.papel}"
    typography: "{typography.button}"
    rounded: "{rounded.md}"
    padding: "0 16px"
  button-primary-hover:
    backgroundColor: "{colors.azul-950}"
  button-secondary:
    backgroundColor: "{colors.papel}"
    textColor: "{colors.azul-900}"
    typography: "{typography.button}"
    rounded: "{rounded.md}"
    padding: "0 16px"
  button-ghost:
    textColor: "{colors.azul-700}"
    typography: "{typography.button}"
    rounded: "{rounded.md}"
    padding: "0 16px"
  input:
    backgroundColor: "{colors.papel}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.md}"
    padding: "0 12px"
  navigation-active:
    backgroundColor: "{colors.nav-activa}"
    textColor: "{colors.papel}"
    rounded: "{rounded.md}"
    padding: "10px 12px"
  chip-success:
    backgroundColor: "{colors.exito-fondo}"
    textColor: "{colors.exito}"
    rounded: "{rounded.sm}"
    padding: "0 8px"
    height: "24px"
  panel-detail:
    backgroundColor: "{colors.papel}"
    rounded: "{rounded.lg}"
    padding: "26px"
  row-selected:
    backgroundColor: "{colors.seleccion}"
    padding: "18px 20px"
  step-active:
    backgroundColor: "{colors.lima}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.full}"
    size: "32px"
---

# Design System: SGD OTIGD–JNJ

## Overview

**Creative North Star: "Mesa de trabajo"**

Una mesa de trabajo institucional, sobria y legible. La identidad se concentra en la isla navy de navegación y en los acentos lima de selección; el contenido se organiza sobre módulos blancos y un fondo gris cálido. Las superficies son planas, con iconos lineales y pesos tipográficos moderados.

Este documento registra la implementación del cliente académico CU03, con CU04 y CU11 como soporte. La autoridad visual es el diseño aprobado y el bloque final «Diseño aprobado» de `02-prototipo-sgd-otigd/src/main/resources/static/css/tailwind.input.css`, junto con sus ajustes posteriores. Las declaraciones originales anteriores siguen en el archivo, pero los valores sobrescritos no describen el sistema actual. Los tokens normativos conservan la forma RGB utilizada por las variables CSS; los dos colores literales recurrentes se conservan como hex.

**Key Characteristics:**

- Navegación navy persistente en escritorio y menú compacto en móvil.
- Selección lima suave con indicación adicional por forma, texto o estado ARIA.
- Paneles blancos planos, sin sombras ni relieves.
- Manrope en la interfaz y Source Serif 4 en el documento del proveído.
- Revisión explícita antes de emitir y estado de entrega proveniente de la API.

## Colors

La paleta combina navy institucional, lima de selección y neutros claros; los estados conservan sus colores semánticos propios.

El sidecar `.impeccable/design.json` amplía estos tokens con muestras de componentes y rampas OKLCH generadas para su exploración en el panel. Esas rampas no son colores adicionales implementados en el cliente.

### Primary

- **Navy institucional** (`azul-900`): isla lateral, botones primarios y marcas de selección. **Navy profundo** (`azul-950`) oscurece el hover y el panel técnico de demostración.
- **Azul de acción** (`azul-700`): enlaces, foco visible y códigos destacados del resultado. No se confunde con `info`, cuyo valor semántico permanece separado.
- **Lima de actividad** (`lima`): marcador de navegación, paso activo y último movimiento. **Selección suave** (`seleccion`) llena la fila actual y las opciones elegidas; `lima-borde` perfila los indicadores circulares.
- **Navy de navegación activa** (`nav-activa`): superficie del enlace actual dentro de la isla.

### Neutral

- **Papel** (`papel`) y **fondo cálido** (`fondo`) separan módulos y entorno sin elevación.
- **Tinta** y **tinta secundaria** (`tinta`, `tinta-2`) establecen la jerarquía de lectura.
- **Borde suave** y **borde de campo** (`borde`, `borde-fuerte`) distinguen divisores y controles.
- Los azules claros (`azul-200`, `azul-100`, `azul-050`) sirven para texto sobre navy, carga y hover suave, respectivamente.

Los pares `exito` / `exito-fondo`, `aviso` / `aviso-fondo`, `error` / `error-fondo` e `info` / `info-fondo` representan entrega, espera, errores e información. Las insignias y los avisos incluyen texto e icono; el color no debe cargar por sí solo el significado. Las insignias de las filas de la bandeja son una variante sin fondo ni borde.

**The Selection Rule.** El lima señala selección o progreso; los botones que emiten acciones conservan el navy.

## Typography

**Display Font / Body Font:** Manrope, con Public Sans y sans-serif como respaldo. Manrope variable se sirve localmente desde `fonts/manrope-variable.ttf` (pesos 200–800, `font-display: swap`), con licencia OFL incluida. Public Sans y Source Serif 4 también están autoalojadas.

**Document Font:** Source Serif 4, con Cambria, Georgia, Times New Roman y serif como respaldo. Se reserva al título y las indicaciones del proveído durante su revisión; el título del expediente y el resultado usan Manrope.

La interfaz usa texto compacto y títulos claros. Los códigos heredan la familia de interfaz y activan cifras tabulares; la clase histórica de código ya no impone monoespaciado. La escala de Tailwind es 12 / 14 / 15 / 17 / 20 / 24 / 30 px; los estilos de composición añaden tamaños específicos.

- **Display:** acceso a la sesión; baja a 28 px bajo 900 px. La marca usa los PNG proporcionados: `otigd-logo.png` en acceso y sidebar, y `otigd-symbol.png` en la cabecera móvil; se conserva su proporción y transparencia.
- **Headline:** asunto del expediente; baja a 24 px entre 900 y 1179 px y a 23 px bajo 900 px.
- **Title:** título de bandeja. El título de la tarea de derivación usa 26 px en escritorio y 23 px en móvil.
- **Body / Label / Caption:** lectura, etiquetas asociadas y datos auxiliares. Los botones usan peso 650.
- **Document title / Document body:** jerarquía propia del proveído, sin extender la serif a la navegación.

## Layout

La aplicación ocupa el ancho disponible y fija su altura a `100dvh`. El documento no crece con los datos: la lista, el detalle, las vistas secundarias y el sidebar desplazan su contenido dentro del espacio disponible. Desde 1180 px, la isla lateral ocupa 224 px, con un espacio de 20 px hacia el contenido; la bandeja distribuye lista y detalle en `minmax(290px, .85fr)` y `minmax(0, 1.55fr)` con 18 px entre ellos. La isla y los paneles comparten la fila de contenido: sus bordes superior e inferior se alinean. La cabecera de 58 px y el pie quedan fuera de esa isla.

Entre 900 y 1179 px, la isla ocupa 196 px, el espacio entre columnas y los márgenes son de 16 px, y lista y detalle se alternan según la ruta. Bajo 900 px, el shell pasa a una columna con margen y separación de 12 px. La cabecera navy contiene Menú, ruta, notificaciones y sesión; Menú despliega una navegación superpuesta, limitada al viewport y con scroll propio cuando es necesario. La ficha usa datos en una columna y la acción principal ocupa el ancho. Al abrir un expediente en las vistas que alternan paneles, se oculta la sección de lista y el detalle conserva su encabezado principal visible.

El acceso usa dos módulos desde 900 px, con máximo de 1400 px y margen interno exterior de 48 px; en móvil se apilan con 12 px de margen. Las notificaciones colocan sus acciones debajo del contenido en móvil y la bitácora transforma sus filas en pares etiqueta/valor. El punto `sm` de 640 px ajusta detalles internos del documento y de los avisos; los cambios estructurales son 900 y 1180 px.

La tarea de derivación es un diálogo nativo que ocupa el área de contenido: se mide con ResizeObserver sobre el área real de contenido en escritorio y llena la pantalla bajo 900 px. El cuerpo desplaza su contenido entre cabecera y acciones. El formulario tiene dos columnas en escritorio y una en móvil; los campos largos abarcan ambas columnas. Durante la tarea, la bandeja queda oculta visualmente. Las unidades `dvh` mantienen la relación con el alto disponible. La escala de espaciado parte de 4 px y convive con ajustes de composición observados de 18, 22, 26, 28 y 30 px.

El objetivo de adaptación declarado en la guía frontend parte de 360 px; las capturas de revisión de esta entrega cubren 390, 1024, 1280 y 1440 px. Esta documentación describe la implementación y no certifica por sí sola la fidelidad visual ni la conformidad WCAG.

## Elevation & Depth

Las superficies son planas: ambos tokens de sombra efectivos valen `none`, incluidas tarjetas, diálogos, avisos y proveído. El contraste tonal, los divisores y la composición expresan jerarquía. El diálogo de confirmación conserva un fondo oscurecido navy al 45%; la tarea de derivación tiene fondo transparente en escritorio y fondo de aplicación en móvil.

**The Flat Surface Rule.** Mantener los módulos sin sombras ni relieves; separar por espacio, tono y bordes cuando el contenido lo requiere.

Las transiciones de color de los botones duran 150 ms; los avisos entran en 180 ms y los esqueletos pulsan en 1,4 s. El panel de derivación y el sello no tienen animación ni rotación en el diseño actual. La regla `prefers-reduced-motion: reduce` reduce animaciones y transiciones a 0,01 ms y elimina el desplazamiento suave.

## Shapes

Los controles y diálogos de confirmación tienen esquinas moderadas. La escala activa usa radio pequeño para insignias, medio para campos y botones, y grande para paneles. La isla lateral y los módulos de acceso usan un radio de 20 px en escritorio y 12 px en móvil. La derivación pierde el radio al ocupar la pantalla móvil. Los números de paso y otros indicadores son circulares. Los iconos propios usan una cuadrícula SVG de 24 × 24, trazo de 1,8 y extremos redondeados.

## Components

### Buttons

Acciones compactas y legibles, con un mínimo de alto de 44 px; la variante pequeña baja a 36 px. El primario usa navy y texto blanco, con hover más oscuro. El secundario conserva papel, texto navy y borde de campo; el fantasma usa azul de acción y fondo suave al pasar el puntero. El peligro conserva texto y borde de error. El foco visible usa contorno azul de 2 px con separación de 2 px; sobre navy se vuelve blanco. Los estados deshabilitados usan opacidad 0,55 y cursor de no disponible.

### Inputs / Fields

Campos de papel con borde de campo, radio medio, mínimo de 44 px y relleno horizontal de 12 px. El foco cambia el borde a azul y añade contorno de 2 px al 35%, sin separación. Los errores cambian el borde y muestran mensaje asociado mediante `aria-describedby` y `aria-invalid`; la deshabilitación cambia fondo, texto y cursor. Las opciones de destino y prioridad son controles nativos con etiquetas de aspecto segmentado o tarjeta; la selección combina borde navy y fondo de selección, con foco visible propio.

### Navigation

Los enlaces laterales tienen mínimo de 48 px, texto de 15 px, icono lineal y radio medio. El estado actual combina fondo navy más claro, peso 700, barra lima de 3 px y `aria-current="page"`. El hover usa blanco al 8%. En móvil, el botón Menú expone `aria-expanded` y `aria-controls`; Escape cierra y devuelve el foco al botón. La bitácora se muestra solo a Jefatura; la unidad solicitante consulta sin permiso de derivación. Mantener los permisos del servidor y las razones visibles de acciones bloqueadas.

### Chips / Status

Las insignias generales tienen 24 px de alto, texto de 12 px y peso 500, borde fino y radio pequeño. Usan icono y texto. Las filas de bandeja suprimen fondo y borde de sus insignias; el estado neutro de la ficha usa la selección suave. La entrega y la cola aparecen además como bloques de estado con borde y título en caja normal, sin sello rotado.

### Cards / Containers

Los paneles blancos tienen radio grande, sin borde exterior ni sombra. La ficha tiene 26 px de relleno en escritorio y 20 px en móvil. La lista usa filas de 18 px verticales y 20 px horizontales; la fila actual incorpora fondo de selección y una barra navy de 3 px. Los divisores internos mantienen el ritmo entre acciones, datos y pestañas. Las pestañas indican selección mediante borde inferior navy y peso 700, además de los estados ARIA.

### Derivation / Review / Result

El diálogo nativo mantiene el foco dentro y lo devuelve al control de origen al cerrar. La cabecera presenta dos pasos: «Datos del proveído» y «Revisión», con número circular lima en el paso activo y `aria-current="step"`. El cierre solicita descartar cuando hay datos pendientes. La revisión permite volver a editar o emitir; durante el envío se bloquean acciones repetidas.

El proveído de revisión conserva membrete, campos y texto serif, con borde fino y sin relieve. El resultado presenta códigos de expediente y proveído, asunto, destinatario, prioridad y plazo en un resumen de dos columnas, que pasa a una en móvil. Su estado de notificación procede de la respuesta y seguimiento de la API: entregada y en cola conservan mensajes y acciones acordes. Nunca anticipar entrega por el solo hecho de emitir.

### Login / Feedback

El acceso distingue identidad navy y formulario blanco. Las dos primeras cuentas de demostración quedan visibles; las restantes se agrupan en un `details`. Las etiquetas, la visualización de clave y sus nombres accesibles se conservan. Avisos, resultados de búsqueda, errores y entrega usan regiones vivas; los estados de carga y vacíos ofrecen texto y acciones de recuperación. La información técnica pertenece al modo de demostración.

## Do's and Don'ts

### Do:

- **Do** mantener navy y lima, superficies planas y alineación superior e inferior entre isla y paneles en escritorio.
- **Do** conservar etiquetas, foco visible, estados con texto e icono y navegación por teclado al extender componentes.
- **Do** revisar el proveído antes de emitir y mostrar el estado real de entrega desde la API.
- **Do** editar las fuentes de CSS y regenerar `app.css` con `build-css.sh`.
- **Do** servir fuentes e iconos localmente, respetar la CSP y construir los datos del servidor como texto mediante las utilidades de nodos existentes.

### Don't:

- **Don't** reintroducir neumorfismo, relieves, sombras de tarjetas o el sello inclinado del diseño anterior.
- **Don't** trasladar la tipografía serif del proveído a títulos de expediente o navegación.
- **Don't** insertar imágenes de las propuestas como recursos de interfaz; los mocks son evidencia de revisión y no hay rasters de entrega.
- **Don't** añadir CDN, scripts, estilos o manejadores en línea, ni insertar datos del servidor con `innerHTML`.
- **Don't** ampliar el prototipo con CRUD adicionales o integraciones estatales reales fuera de CU03 y su soporte CU04/CU11.
