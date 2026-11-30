#!/usr/bin/env bash
# Recompila los estilos del cliente web (Tailwind CSS v3.4.17, standalone CLI, sin Node).
#
#   ./build-css.sh            compila y minifica static/css/app.css
#   ./build-css.sh --watch    recompila al guardar (desarrollo)
#
# El ejecutable no se versiona. Se busca, en este orden:
#   1. la variable TAILWIND_BIN;
#   2. tailwindcss en el PATH;
#   3. ~/.cache/tailwindcss/tailwindcss-v3.4.17(.exe).
# Descarga: https://github.com/tailwindlabs/tailwindcss/releases/tag/v3.4.17
# (tailwindcss-windows-x64.exe, tailwindcss-linux-x64 o tailwindcss-macos-arm64).
set -euo pipefail

cd "$(dirname "$0")"

VERSION="3.4.17"
ENTRADA="src/main/resources/static/css/tailwind.input.css"
SALIDA="src/main/resources/static/css/app.css"

bin="${TAILWIND_BIN:-}"
if [[ -z "$bin" ]] && command -v tailwindcss >/dev/null 2>&1; then
  bin="$(command -v tailwindcss)"
fi
if [[ -z "$bin" ]]; then
  for candidato in "$HOME/.cache/tailwindcss/tailwindcss-v$VERSION.exe" "$HOME/.cache/tailwindcss/tailwindcss-v$VERSION"; do
    if [[ -x "$candidato" ]]; then
      bin="$candidato"
      break
    fi
  done
fi
if [[ -z "$bin" ]]; then
  echo "No se encontró el CLI de Tailwind v$VERSION. Defina TAILWIND_BIN o descárguelo en ~/.cache/tailwindcss/ (ver docs/FRONTEND.md)." >&2
  exit 1
fi

version_bin="$("$bin" --help 2>/dev/null | grep -o 'v[0-9.]*' | head -1 || true)"
if [[ "$version_bin" != "v$VERSION" ]]; then
  echo "Aviso: se esperaba Tailwind v$VERSION y se encontró ${version_bin:-una versión desconocida}." >&2
fi

if [[ "${1:-}" == "--watch" ]]; then
  exec "$bin" -c tailwind.config.js -i "$ENTRADA" -o "$SALIDA" --watch
fi

"$bin" -c tailwind.config.js -i "$ENTRADA" -o "$SALIDA" --minify
# Se conserva el aviso de licencia (MIT) que inserta Tailwind, sin su dirección web:
# static/ no debe contener URL externas (lo verifica FrontendEstaticoTest).
sed -i.bak -E 's#\| MIT License \| https?://[^*]*\*/#| MIT License */#' "$SALIDA" && rm -f "$SALIDA.bak"
if grep -Eq 'https?://' "$SALIDA"; then
  echo "El CSS generado contiene una URL externa; revise $ENTRADA." >&2
  exit 1
fi
echo "Generado $SALIDA ($(wc -c < "$SALIDA") bytes)"
