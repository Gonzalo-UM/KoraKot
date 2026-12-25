# Kora — Apps para Android, iPhone y iPad

Tarjetas con dibujos o fotos que dicen su nombre en voz alta, para aprender palabras y armar
frases. Son dos apps nativas con los mismos datos y el mismo arte: la de Android en Kotlin con
Jetpack Compose y la de iPhone y iPad en Swift con SwiftUI.

## Qué incluye

- Cuentas con correo y contraseña o con Google; cada persona ve solo sus tarjetas.
- Tarjetas por categoría y subcategoría, con dibujo o foto, diseño, borde, fondo y color.
- Voz natural en español que funciona sin internet, y barra de frases para juntar palabras.
- Favoritas y recientes en el Inicio.
- 14 temas: bosque, océano, desierto, amazonas, ártico, bosque japonés, pantano, sabana, pradera,
  alta montaña, cuevas, volcán, arrecife, y ríos y lagos.
- Uso sin internet: se guarda una copia local y los cambios se envían cuando vuelve la conexión.

## Carpetas

| Carpeta | Contenido |
| --- | --- |
| `app/` | App de Android. Aquí están también los dibujos, las letras, la voz y `firestore.json`, que usan las dos |
| `ios/Kora/` | App de iPhone y iPad. Al compilar copia de `app/` los dibujos, las letras, la voz y `firestore.json` |
| `ios/KoraTests/`, `ios/KoraUITests/` | Sus pruebas |
| `scripts/` | Descarga de la voz |

## Antes de compilar

1. **Voz:** `./scripts/fetch-tts-assets.sh` descarga la voz (22 MB) y el motor de Android (50 MB).
   Para compilar solo la de iPhone basta con `./scripts/fetch-tts-assets.sh --voz`. No se guardan
   en git.
2. **Firebase:** copia `app/src/main/assets/firestore.example.json` como `firestore.json` en la
   misma carpeta y complétalo. Tampoco se guarda en git:

   | Campo | Para qué |
   | --- | --- |
   | `projectId`, `apiKey` | Proyecto de Firebase (obligatorios) |
   | `googleWebClientId` | Entrar con Google en Android |
   | `googleIosClientId` | Entrar con Google en iPhone y iPad |

   Los de Google son opcionales: sin el suyo, en iPhone el botón "Continuar con Google" no aparece y
   en Android avisa que falta configurarlo.

Las apps usan las API REST de Firestore y de Firebase Authentication, sin el SDK de Firebase. Las
reglas de seguridad están en `firestore.rules` y se publican desde la consola de Firebase. La app
web anterior no inicia sesión, así que con estas reglas no puede leer ni guardar tarjetas.

Cada usuario nuevo recibe una copia de las categorías cuyo dueño (`ownerId`) es `base`, con sus
tarjetas; por ejemplo, Frases.

## Android (6.0 o posterior)

Requiere JDK 17 o 21 y el SDK de Android (basta con Android Studio).

```bash
./gradlew assembleDebug     # para probar
./gradlew assembleRelease   # optimizada
```

Queda un APK por tipo de procesador en `app/build/outputs/apk/`. Para tablets y teléfonos
actuales es el `arm64-v8a`.

## iPhone y iPad (iOS 16.4 o posterior)

### Con un Mac

Requiere Xcode 16 o posterior.

1. Haz los pasos de "Antes de compilar".
2. Para instalarla en un equipo real, escribe tu `TEAM_ID` en `ios/Configuration/Config.xcconfig`
   (Xcode › Settings › Accounts). Para el simulador no hace falta.
3. Abre `ios/Kora.xcodeproj`, elige el equipo y pulsa Run. La primera vez descarga el motor de voz.

Para probarla con tarjetas de ejemplo, sin cuenta ni internet, activa el argumento `-demo` en
Product › Scheme › Edit Scheme › Run › Arguments.

### Sin un Mac

El flujo **iOS** de GitHub Actions compila la app en un Mac de GitHub, corre las pruebas y la
recorre en simuladores de iPhone y iPad con tarjetas de ejemplo. Deja las capturas en la página
de cada ejecución.

Para instalarla en un equipo real:

1. En Settings › Secrets and variables › Actions crea el secreto `FIRESTORE_JSON` con el
   contenido de tu `firestore.json`.
2. En Actions › iOS › Run workflow marca la opción de armar `Kora.ipa`.
3. Descarga `Kora-sin-firmar` e instálala desde Windows o Mac con una herramienta que la firme
   con tu Apple ID, como Sideloadly. Con una cuenta gratuita hay que reinstalarla cada 7 días.

Ese archivo lleva dentro la configuración de Firebase y, si el repositorio es público, lo puede
descargar cualquiera que tenga una cuenta de GitHub.

### Entrar con Google

En la consola de Firebase agrega una app de iOS con el identificador `com.kora.app` y copia su
`CLIENT_ID` (viene en `GoogleService-Info.plist`) en `googleIosClientId`.

### Para publicarla en la App Store

Faltaría lo que pide Apple: poder borrar la cuenta desde la app y, si se ofrece el botón de
Google, también "Iniciar sesión con Apple".

## Agregar un tema

Los dibujos van en `app/src/main/res/drawable-nodpi/`. El tema se escribe en las dos apps, con el
mismo `id`: en `KoraThemesExtra.kt` y `CardDesigns.kt` para Android, y en `Themes.swift` y
`CardStyles.swift` para iPhone. Las pruebas de iPhone avisan si falta algún dibujo.

## Voz y licencias

La voz es **Piper `es_ES-sharvard-medium`** (mujer y hombre), que se ejecuta con
**sherpa-onnx 1.13.8** (Apache-2.0). Si no se puede cargar, Kora usa la voz en español del
sistema. La voz es CC BY 3.0 (Universidad de Edimburgo, SHARVARD) y exige atribución, que se
muestra en Configuración. Los datos de `espeak-ng` que usa para los fonemas son GPL.
