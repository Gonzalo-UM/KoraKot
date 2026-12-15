package com.kora.app.data

import android.content.Context
import org.json.JSONObject

data class FirestoreConfig(
    val projectId: String,
    val apiKey: String,
    /** ID de cliente web de Google (opcional): habilita "Continuar con Google". */
    val googleWebClientId: String = "",
)

/**
 * Lee la configuración de Firestore desde `assets/firestore.json`.
 * Igual que el `.env` de la app web, no se versiona el archivo real.
 */
object FirestoreConfigLoader {
    private var cached: FirestoreConfig? = null

    fun load(context: Context): FirestoreConfig {
        cached?.let { return it }
        val text = context.assets.open("firestore.json").bufferedReader().use { it.readText() }
        val obj = JSONObject(text)
        val config = FirestoreConfig(
            projectId = obj.getString("projectId"),
            apiKey = obj.getString("apiKey"),
            googleWebClientId = obj.optString("googleWebClientId", ""),
        )
        cached = config
        return config
    }
}
