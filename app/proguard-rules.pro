# Reglas de ProGuard/R8 del proyecto (por ahora no se minifica).

# Motor de voz sherpa-onnx: el código nativo (JNI) busca estas clases y campos por nombre
-keep class com.k2fsa.sherpa.onnx.** { *; }
# Inicio de sesión con Google (Credential Manager)
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**
