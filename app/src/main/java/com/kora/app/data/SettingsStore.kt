package com.kora.app.data

import android.content.Context

/**
 * Ajustes locales (Parámetros), como el `kora-settings` de la app web.
 * Cada usuario tiene los suyos (`kora-settings-<uid>`); [defaultName] es el nombre
 * que se muestra si aún no eligió uno.
 */
class SettingsStore(private val context: Context, uid: String? = null, private val defaultName: String = "") {

    private val prefs = context.getSharedPreferences(
        if (uid == null) LEGACY else "$LEGACY-$uid",
        Context.MODE_PRIVATE,
    )

    /**
     * Copia los ajustes de antes del login (los del dispositivo) si este usuario aún no tiene.
     * Se usa con el primer usuario, el que se queda con las tarjetas existentes.
     */
    fun adoptLegacy() {
        if (prefs.all.isNotEmpty()) return
        val legacy = context.getSharedPreferences(LEGACY, Context.MODE_PRIVATE).all
        val editor = prefs.edit()
        legacy.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
            }
        }
        editor.apply()
    }

    private val nameFallback get() = defaultName.ifBlank { AppSettings().userName }

    fun load(): AppSettings = AppSettings(
        userName = prefs.getString("userName", nameFallback) ?: nameFallback,
        logoColor = prefs.getString("logoColor", AppSettings().logoColor) ?: AppSettings().logoColor,
        cardColor = prefs.getString("cardColor", AppSettings().cardColor) ?: AppSettings().cardColor,
        cardBackground = prefs.getString("cardBackground", AppSettings().cardBackground)
            ?: AppSettings().cardBackground,
        fontFamily = prefs.getString("fontFamily", AppSettings().fontFamily) ?: AppSettings().fontFamily,
        cardDesign = prefs.getString("cardDesign", AppSettings().cardDesign) ?: AppSettings().cardDesign,
        cardFrame = prefs.getString("cardFrame", AppSettings().cardFrame) ?: AppSettings().cardFrame,
        appScene = prefs.getInt("appScene", AppSettings().appScene),
        theme = prefs.getString("theme", AppSettings().theme) ?: AppSettings().theme,
        voiceName = prefs.getString("voiceName", AppSettings().voiceName) ?: AppSettings().voiceName,
        lastCategoryId = prefs.getString("lastCategoryId", AppSettings().lastCategoryId)
            ?: AppSettings().lastCategoryId,
        animationsEnabled = prefs.getBoolean("animationsEnabled", AppSettings().animationsEnabled),
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString("userName", settings.userName)
            .putString("logoColor", settings.logoColor)
            .putString("cardColor", settings.cardColor)
            .putString("cardBackground", settings.cardBackground)
            .putString("fontFamily", settings.fontFamily)
            .putString("cardDesign", settings.cardDesign)
            .putString("cardFrame", settings.cardFrame)
            .putInt("appScene", settings.appScene)
            .putString("theme", settings.theme)
            .putString("voiceName", settings.voiceName)
            .putString("lastCategoryId", settings.lastCategoryId)
            .putBoolean("animationsEnabled", settings.animationsEnabled)
            .apply()
    }

    /** Vista por categoría: "lista" o "cuadricula" (2 por hilera). */
    fun getCategoryLayout(categoryId: String): String =
        prefs.getString("layout_$categoryId", "lista") ?: "lista"

    fun setCategoryLayout(categoryId: String, layout: String) {
        prefs.edit().putString("layout_$categoryId", layout).apply()
    }

    /** Plantillas base (ids) ya copiadas a este usuario. */
    fun seededBase(): Set<String> = prefs.getStringSet("seededBase", emptySet()).orEmpty()

    fun addSeededBase(ids: Set<String>) {
        prefs.edit().putStringSet("seededBase", seededBase() + ids).apply()
    }

    private companion object {
        const val LEGACY = "kora-settings"
    }
}
