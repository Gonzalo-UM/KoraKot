# Kora — App para Android

Tarjetas con dibujos o fotos que dicen su nombre en voz alta, para aprender palabras y armar
frases. Es una app nativa en Kotlin con Jetpack Compose.

## Qué incluye

- Cuentas con correo y contraseña o con Google; cada persona ve solo sus tarjetas.
- Tarjetas por categoría y subcategoría, con dibujo o foto, diseño, borde, fondo y color.
- Voz natural en español que funciona sin internet, y barra de frases para juntar palabras.
- Favoritas y recientes en el Inicio.
- 14 temas: bosque, océano, desierto, amazonas, ártico, bosque japonés, pantano, sabana, pradera,
  alta montaña, cuevas, volcán, arrecife, y ríos y lagos.
- Uso sin internet: se guarda una copia local y los cambios se envían cuando vuelve la conexión.

## Antes de compilar

1. **Voz:** `./scripts/fetch-tts-assets.sh` descarga la voz (22 MB) y su motor (50 MB). No se guardan
   en git.
2. **Firebase:** copia `app/src/main/assets/firestore.example.json` como `firestore.json` en la
   misma carpeta y complétalo. Tampoco se guarda en git:

   | Campo | Para qué |
   | --- | --- |
   | `projectId`, `apiKey` | Proyecto de Firebase (obligatorios) |
   | `googleWebClientId` | Entrar con Google (opcional: sin él, el botón avisa que falta configurarlo) |

La app usa las API REST de Firestore y de Firebase Authentication, sin el SDK de Firebase. Las
reglas de seguridad están en `firestore.rules` y se publican desde la consola de Firebase. La app
web anterior no inicia sesión, así que con estas reglas no puede leer ni guardar tarjetas.

Cada usuario nuevo recibe una copia de las categorías cuyo dueño (`ownerId`) es `base`, con sus
tarjetas; por ejemplo, Frases.

## Compilar

Para Android 6.0 o posterior. Requiere JDK 17 o 21 y el SDK de Android (basta con Android Studio).

```bash
./gradlew assembleDebug     # para probar
./gradlew assembleRelease   # optimizada
```

Queda un APK por tipo de procesador en `app/build/outputs/apk/`. Para tablets y teléfonos
actuales es el `arm64-v8a`.

## Agregar un tema

Los dibujos van en `app/src/main/res/drawable-nodpi/` y el tema se escribe en `KoraThemesExtra.kt`
y `CardDesigns.kt`.

## Voz y licencias

La voz es **Piper `es_ES-sharvard-medium`** (mujer y hombre), que se ejecuta con
**sherpa-onnx 1.13.8** (Apache-2.0). Si no se puede cargar, Kora usa la voz en español del
sistema. La voz es CC BY 3.0 (Universidad de Edimburgo, SHARVARD) y exige atribución, que se
muestra en Configuración. Los datos de `espeak-ng` que usa para los fonemas son GPL.
