/*
 * Configuración de Tailwind CSS v3.4 para el cliente web del SGD-OTIGD.
 * Los colores, radios y sombras apuntan a las variables de diseño definidas en
 * src/main/resources/static/css/tailwind.input.css, que son la única fuente de verdad.
 * Para recompilar: ./build-css.sh (ver docs/FRONTEND.md).
 */
const canal = (nombre) => `rgb(var(--c-${nombre}) / <alpha-value>)`;

module.exports = {
  content: [
    './src/main/resources/static/index.html',
    './src/main/resources/static/js/**/*.js'
  ],
  theme: {
    screens: {
      sm: '640px',
      md: '900px',
      lg: '1180px',
      xl: '1440px'
    },
    colors: {
      transparent: 'transparent',
      current: 'currentColor',
      white: '#ffffff',
      azul: {
        950: canal('azul-950'),
        900: canal('azul-900'),
        800: canal('azul-800'),
        700: canal('azul-700'),
        500: canal('azul-500'),
        200: canal('azul-200'),
        100: canal('azul-100'),
        50: canal('azul-050')
      },
      lima: {
        DEFAULT: canal('lima'),
        700: canal('lima-700'),
        fondo: canal('seleccion')
      },
      tinta: {
        DEFAULT: canal('tinta'),
        2: canal('tinta-2'),
        3: canal('tinta-3')
      },
      borde: {
        DEFAULT: canal('borde'),
        fuerte: canal('borde-fuerte')
      },
      fondo: canal('fondo'),
      papel: canal('papel'),
      franja: canal('franja'),
      exito: { DEFAULT: canal('exito'), fondo: canal('exito-fondo') },
      aviso: { DEFAULT: canal('aviso'), fondo: canal('aviso-fondo') },
      error: { DEFAULT: canal('error'), fondo: canal('error-fondo') },
      info: { DEFAULT: canal('info'), fondo: canal('info-fondo') }
    },
    fontFamily: {
      display: ['"Cormorant Garamond"', 'Garamond', 'Georgia', 'serif'],
      sans: ['"Public Sans"', 'system-ui', '"Segoe UI"', 'Roboto', 'Arial', 'sans-serif'],
      serif: ['"Source Serif 4"', 'Cambria', 'Georgia', '"Times New Roman"', 'serif'],
      mono: ['"JetBrains Mono"', 'ui-monospace', '"Cascadia Mono"', 'Consolas', '"SFMono-Regular"', 'Menlo', 'monospace']
    },
    fontSize: {
      xs: ['12px', { lineHeight: '16px' }],
      sm: ['14px', { lineHeight: '20px' }],
      base: ['15px', { lineHeight: '22px' }],
      lg: ['17px', { lineHeight: '24px' }],
      xl: ['20px', { lineHeight: '28px' }],
      '2xl': ['24px', { lineHeight: '30px' }],
      '3xl': ['30px', { lineHeight: '36px' }],
      '4xl': ['38px', { lineHeight: '44px' }]
    },
    borderRadius: {
      none: '0',
      sm: 'var(--radius-sm)',
      DEFAULT: 'var(--radius-md)',
      lg: 'var(--radius-lg)',
      xl: 'var(--radius-xl)',
      full: '9999px'
    },
    boxShadow: {
      none: 'none',
      1: 'var(--shadow-1)',
      2: 'var(--shadow-2)',
      3: 'var(--shadow-3)',
      DEFAULT: 'var(--shadow-1)'
    },
    extend: {
      maxWidth: {
        app: '1440px'
      }
    }
  },
  plugins: []
};
