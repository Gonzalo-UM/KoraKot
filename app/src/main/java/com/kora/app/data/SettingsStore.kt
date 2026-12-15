package com.kora.app.data

import android.content.Context

/** Ajustes locales (Parámetros), como el `kora-settings` de la app web. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("kora-settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        userName = prefs.getString("userName", AppSettings().userName) ?: AppSettings().userName,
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
}
