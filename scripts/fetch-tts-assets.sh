#!/usr/bin/env bash
# Descarga el motor sherpa-onnx (v1.13.8, Apache-2.0) y la voz Piper
# es_ES-sharvard-medium (hombre + mujer, CC BY 3.0) usados por KoraTts.
set -euo pipefail
cd "$(dirname "$0")/.."

AAR_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-1.13.8.aar"
MODEL_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-es_ES-sharvard-medium.tar.bz2"

mkdir -p app/libs app/src/main/assets/piper
[ -f app/libs/sherpa-onnx-1.13.8.aar ] || curl -fL -o app/libs/sherpa-onnx-1.13.8.aar "$AAR_URL"

if [ ! -f app/src/main/assets/piper/es_ES-sharvard-medium.onnx ]; then
  tmp="$(mktemp -d)"
  curl -fL -o "$tmp/model.tar.bz2" "$MODEL_URL"
  tar -xjf "$tmp/model.tar.bz2" -C "$tmp"
  m="$tmp/vits-piper-es_ES-sharvard-medium"
  cp -r "$m/es_ES-sharvard-medium.onnx" "$m/tokens.txt" "$m/MODEL_CARD" "$m/espeak-ng-data" app/src/main/assets/piper/
  rm -rf "$tmp"
fi
echo "Listo: motor y voz Piper instalados."
