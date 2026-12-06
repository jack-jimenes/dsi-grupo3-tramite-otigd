/**
 * Emblema de partículas (decorativo, aria-hidden): el símbolo oficial de la OTIGD dibujado con
 * puntos que entran desde una nube, se apartan del cursor y vuelven a su sitio. Se usa en el
 * inicio de sesión y en la ficha vacía de la bandeja.
 *
 * El color sale del CSS del lienzo, no del código: `color` para la mayoría de los puntos y la
 * variable `--punto-acento` (canales RGB, p. ej. «159 176 230») para una minoría. Así el mismo
 * emblema funciona sobre el riel en tinta y sobre la hoja blanca.
 *
 * Con prefers-reduced-motion se dibuja una sola vez, sin seguimiento.
 */

const reducido = () => matchMedia('(prefers-reduced-motion: reduce)').matches;

/** Lee «rgb(r, g, b)» o «r g b» y devuelve [r, g, b]. */
function canales(texto, respaldo) {
  const n = String(texto || '').match(/\d+(\.\d+)?/g);
  return n && n.length >= 3 ? n.slice(0, 3).map(Number) : respaldo;
}

/* ==================================================== emblema de puntos */

const imagenes = new Map();
function cargarImagen(src) {
  if (!imagenes.has(src)) {
    const img = new Image();
    img.decoding = 'async';
    img.src = src;
    imagenes.set(src, img.decode().then(() => img));
  }
  return imagenes.get(src);
}

/**
 * Dibuja el símbolo de la OTIGD con partículas. Las partículas entran desde una nube dispersa,
 * respiran en reposo, huyen del puntero y estallan suavemente con un clic.
 * Devuelve { detener() }. Se detiene sola cuando el lienzo sale del documento.
 */
export function emblemaDePuntos(canvas, { fuente = '/img/otigd-symbol.png', margen = 0.05, paso: pasoBase = 4 } = {}) {
  const ctx = canvas.getContext('2d');
  let particulas = [];
  let ancho = 0;
  let alto = 0;
  let cuadro = 0;
  let activo = true;
  let pausa = 0;
  const raton = { x: -9999, y: -9999, dentro: false };
  let inicio = performance.now();
  let corriendo = false;

  const muestrear = async () => {
    const img = await cargarImagen(fuente);
    const caja = canvas.getBoundingClientRect();
    if (caja.width < 10 || caja.height < 10) return false;
    const dpr = Math.min(2, window.devicePixelRatio || 1);
    ancho = caja.width;
    alto = caja.height;
    canvas.width = Math.round(ancho * dpr);
    canvas.height = Math.round(alto * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    const lienzo = document.createElement('canvas');
    lienzo.width = Math.round(ancho);
    lienzo.height = Math.round(alto);
    const c2 = lienzo.getContext('2d', { willReadFrequently: true });
    const escala = Math.min((ancho * (1 - margen * 2)) / img.width, (alto * (1 - margen * 2)) / img.height);
    const w = img.width * escala;
    const h = img.height * escala;
    c2.drawImage(img, (ancho - w) / 2, (alto - h) / 2, w, h);
    const datos = c2.getImageData(0, 0, lienzo.width, lienzo.height).data;

    // Ajusta la separación para que la cantidad de partículas no pase de ~1500.
    let paso = Math.max(3, Math.round(pasoBase * Math.sqrt((ancho * alto) / 90000)));
    let puntos = [];
    for (let intento = 0; intento < 4; intento += 1) {
      puntos = [];
      for (let y = 0; y < lienzo.height; y += paso) {
        for (let x = 0; x < lienzo.width; x += paso) {
          if (datos[(y * lienzo.width + x) * 4 + 3] > 120) puntos.push([x, y]);
        }
      }
      if (puntos.length <= 1500) break;
      paso += 1;
    }
    particulas = puntos.map(([x, y]) => {
      const angulo = Math.random() * Math.PI * 2;
      const lejos = Math.max(ancho, alto) * (0.4 + Math.random() * 0.5);
      return {
        hx: x + (Math.random() - 0.5) * 1.2,
        hy: y + (Math.random() - 0.5) * 1.2,
        x: ancho / 2 + Math.cos(angulo) * lejos,
        y: alto / 2 + Math.sin(angulo) * lejos,
        vx: 0,
        vy: 0,
        tam: 0.7 + Math.random() * 1.1,
        fase: Math.random() * Math.PI * 2,
        acento: Math.random() < 0.22,
        retraso: Math.random() * 500
      };
    });
    if (reducido()) {
      particulas.forEach((p) => { p.x = p.hx; p.y = p.hy; });
    }
    inicio = performance.now();
    return true;
  };

  let colorBase = [27, 42, 65];
  let colorAcento = [45, 68, 160];
  const leerColores = () => {
    const estilo = getComputedStyle(canvas);
    colorBase = canales(estilo.color, colorBase);
    colorAcento = canales(estilo.getPropertyValue('--punto-acento'), colorAcento);
  };

  const dibujar = (t) => {
    ctx.clearRect(0, 0, ancho, alto);
    for (const p of particulas) {
      const brillo = 0.55 + 0.45 * Math.sin(t * 0.0021 + p.fase);
      const color = p.acento ? colorAcento : colorBase;
      const cerca = p.cerca || 0;
      ctx.fillStyle = `rgba(${color[0]},${color[1]},${color[2]},${Math.min(1, 0.35 + brillo * 0.55 + cerca * 0.4)})`;
      const r = p.tam * (1 + cerca * 0.9);
      ctx.beginPath();
      ctx.arc(p.x, p.y, r, 0, Math.PI * 2);
      ctx.fill();
    }
  };

  const RADIO = 70;
  const fotograma = (t) => {
    cuadro = 0;
    pausa = 0;
    if (!activo) return;
    if (!canvas.isConnected) {
      detener();
      return;
    }
    // Oculto (otra pantalla): se revisa cada medio segundo sin dibujar.
    if (canvas.offsetParent === null || document.hidden) {
      pausa = setTimeout(() => { cuadro = requestAnimationFrame(fotograma); }, 500);
      return;
    }
    const transcurrido = t - inicio;
    for (const p of particulas) {
      let tx = p.hx + Math.sin(t * 0.0012 + p.fase) * 0.7;
      let ty = p.hy + Math.cos(t * 0.0011 + p.fase) * 0.7;
      p.cerca = 0;
      if (raton.dentro) {
        const dx = p.x - raton.x;
        const dy = p.y - raton.y;
        const d = Math.hypot(dx, dy);
        if (d < RADIO && d > 0.01) {
          const f = (1 - d / RADIO) ** 2;
          tx += (dx / d) * f * 46;
          ty += (dy / d) * f * 46;
          p.cerca = 1 - d / RADIO;
        }
      }
      const fuerza = transcurrido < p.retraso ? 0.004 : 0.055;
      p.vx = (p.vx + (tx - p.x) * fuerza) * 0.86;
      p.vy = (p.vy + (ty - p.y) * fuerza) * 0.86;
      p.x += p.vx;
      p.y += p.vy;
    }
    dibujar(t);
    cuadro = requestAnimationFrame(fotograma);
  };

  const mover = (ev) => {
    const caja = canvas.getBoundingClientRect();
    raton.x = ev.clientX - caja.left;
    raton.y = ev.clientY - caja.top;
    raton.dentro = raton.x > -RADIO && raton.y > -RADIO && raton.x < caja.width + RADIO && raton.y < caja.height + RADIO;
  };
  const salir = () => { raton.dentro = false; };
  const estallar = (ev) => {
    const caja = canvas.getBoundingClientRect();
    const cx = ev.clientX - caja.left;
    const cy = ev.clientY - caja.top;
    for (const p of particulas) {
      const dx = p.x - cx;
      const dy = p.y - cy;
      const d = Math.hypot(dx, dy) || 1;
      const f = Math.max(0, 1 - d / 220) * 18;
      p.vx += (dx / d) * f;
      p.vy += (dy / d) * f;
    }
  };

  let observador = null;
  function detener() {
    activo = false;
    cancelAnimationFrame(cuadro);
    clearTimeout(pausa);
    window.removeEventListener('pointermove', mover);
    document.documentElement.removeEventListener('mouseleave', salir);
    canvas.removeEventListener('pointerdown', estallar);
    observador?.disconnect();
  }

  const preparar = async () => {
    leerColores();
    const listo = await muestrear();
    if (!listo || !activo) return;
    if (reducido()) {
      dibujar(0);
      return;
    }
    if (!corriendo) {
      corriendo = true;
      cuadro = requestAnimationFrame(fotograma);
    }
  };

  if (!reducido()) {
    window.addEventListener('pointermove', mover, { passive: true });
    document.documentElement.addEventListener('mouseleave', salir);
    canvas.addEventListener('pointerdown', estallar);
  }
  // El observador arranca el emblema cuando el lienzo tiene tamaño (también al volver a mostrarse:
  // las partículas se dispersan y se vuelven a reunir) y lo vuelve a muestrear si cambia de ancho.
  let espera = 0;
  let anchoPrevio = 0;
  observador = new ResizeObserver(() => {
    clearTimeout(espera);
    espera = setTimeout(() => {
      const caja = canvas.getBoundingClientRect();
      if (caja.width < 10) {
        anchoPrevio = 0;
        return;
      }
      if (Math.abs(caja.width - anchoPrevio) < 2) return;
      anchoPrevio = caja.width;
      preparar().catch(() => { /* sin imagen no hay emblema: es decorativo */ });
    }, 90);
  });
  observador.observe(canvas);

  return { detener };
}
