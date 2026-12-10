# Kora — App nativa en Kotlin (Jetpack Compose)

Versión nativa para Android de la app Kora, que comparte la **misma base de datos
Firestore** que la app web (`kora-speech-app`, colecciones `cards` y `categories`).

## Qué incluye

- Pantalla de inicio (logo + “¡A jugar!”).
- Categorías (listar, crear) con contador de tarjetas.
- Tarjetas por categoría: tocar reproduce el título con TTS nativo, editar y eliminar.
- Crear/editar tarjeta: título, descripción, categoría e imagen (compresa a data URL,
  igual que la app web, para no usar Firebase Storage).
- Configuración: nombre de usuario, color del logo, color/diseño/fuente/fondo del card
  (los ajustes se guardan como instantánea al crear un card nuevo).
- Fondo “bosque mágico” con resplandores, pinos, estrellas y luciérnagas animadas.

## Configuración de Firestore

El archivo `app/src/main/assets/firestore.json` contiene:

```json
{
  "projectId": "kora-speech-app",
  "apiKey": "<tu-api-key>"
}
```

- No se versiona (está en `.gitignore`); usa `firestore.example.json` como plantilla.
- La app usa la **API REST de Firestore** con reglas abiertas, igual que el script
  `scripts/seed-cards.mjs` del proyecto web. No necesita el SDK de Firebase ni
  `google-services.json`.

## Voz natural (Piper offline)

La voz por defecto es **Piper `es_ES-sharvard-medium`** (red neuronal, sin conexión) con dos
hablantes: mujer (por defecto) y hombre. Se ejecuta con **sherpa-onnx v1.13.8** (Apache-2.0).
Si el modelo no carga, `KoraTts` usa el TTS de Android; en Configuración también se pueden
elegir las voces del sistema.

- Los archivos pesan ~140 MB y **no se versionan**. Antes de compilar la primera vez:
  `./scripts/fetch-tts-assets.sh` (deja el AAR en `app/libs/` y el modelo en `assets/piper/`).
- **Licencias:** la voz es CC BY 3.0 (Univ. de Edimburgo, dataset SHARVARD): requiere atribución,
  que se muestra en Configuración. El `espeak-ng-data` que usa Piper para los fonemas es GPL.

## Compilar

Requiere **JDK 21** y **Android SDK** (los mismos del proyecto Capacitor):

```bash
cd kotlin
JAVA_HOME=$HOME/.jdks/jdk-21.0.12.1+1 ANDROID_HOME=$HOME/Android/Sdk ./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Notas

- `minSdk 23`, `targetSdk 35`, `applicationId com.kora.app` (igual que el APK web).
- Las imágenes se guardan como data URL en el campo `image` del documento, por lo que
  las tarjetas creadas desde Android se ven también en la web y viceversa.
