plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kora.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kora.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

    }

    // El modelo de voz se lee directo desde assets: mejor sin comprimir.
    androidResources {
        noCompress += listOf("onnx")
    }

    // Un APK por tipo de procesador (cada uno lleva solo su motor de voz): arm64-v8a para
    // tablets y teléfonos actuales, armeabi-v7a para equipos antiguos y x86_64 para el emulador.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    buildTypes {
        release {
            // Código optimizado y sin lo que no se usa: APK más chico y la app más fluida
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Misma firma que la versión de prueba: así sirve la huella SHA-1 registrada en
            // Firebase para entrar con Google. Para Play Store hará falta una clave propia.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.8.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // Lectura de la orientación EXIF para que las fotos de la cámara no salgan de lado
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-gif:2.7.0")
    // Inicio de sesión con Google (Credential Manager); la cuenta se valida con Firebase Auth vía REST
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // Voz neuronal offline (Piper vía sherpa-onnx). Se baja con scripts/fetch-tts-assets.sh
    implementation(files("libs/sherpa-onnx-1.13.8.aar"))

    debugImplementation("androidx.compose.ui:ui-tooling")
}
