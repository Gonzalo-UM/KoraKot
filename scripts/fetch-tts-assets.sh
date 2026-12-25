#!/usr/bin/env bash
# Descarga el motor sherpa-onnx (v1.13.8, Apache-2.0) y la voz Piper (versión int8, 22 MB)
# es_ES-sharvard-medium (hombre + mujer, CC BY 3.0) usados por KoraTts.
# Con --voz baja solo la voz: la app de iPhone recibe el motor desde Xcode.
set -euo pipefail
cd "$(dirname "$0")/.."

AAR_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-1.13.8.aar"
MODEL_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-es_ES-sharvard-medium-int8.tar.bz2"

mkdir -p app/libs app/src/main/assets/piper
if [ "${1:-}" != "--voz" ] && [ ! -f app/libs/sherpa-onnx-1.13.8.aar ]; then
  curl -fL -o app/libs/sherpa-onnx-1.13.8.aar "$AAR_URL"
fi

if [ ! -f app/src/main/assets/piper/es_ES-sharvard-medium.onnx ]; then
  tmp="$(mktemp -d)"
  curl -fL -o "$tmp/model.tar.bz2" "$MODEL_URL"
  tar -xjf "$tmp/model.tar.bz2" -C "$tmp"
  m="$tmp/vits-piper-es_ES-sharvard-medium-int8"
  cp -r "$m/es_ES-sharvard-medium.onnx" "$m/tokens.txt" "$m/MODEL_CARD" "$m/espeak-ng-data" app/src/main/assets/piper/
  rm -rf "$tmp"
  # Solo se usa español: los diccionarios de los otros ~110 idiomas pesan 16 MB
  find app/src/main/assets/piper/espeak-ng-data -maxdepth 1 -name "*_dict" ! -name "es_dict" -delete
fi
echo "Listo."
