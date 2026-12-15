package com.kora.app.data

import android.content.Context

/**
 * Ajustes locales (Parámetros), como el `kora-settings` de la app web.
 * Cada usuario tiene los suyos (`kora-settings-<uid>`); [defaultName] es el nombre
 * que se muestra si aún no eligió uno.
 */
class SettingsStore(context: Context, uid: String? = null, private val defaultName: String = "") {

    private val prefs = context.getSharedPreferences(
        if (uid == null) LEGACY else "$LEGACY-$uid",
        Context.MODE_PRIVATE,
    )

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

    /** Tarjetas favoritas (ids), en el orden en que se marcaron. */
    fun favorites(): List<String> = idList("favorites")

    fun toggleFavorite(cardId: String): List<String> {
        val current = favorites()
        val next = if (cardId in current) current - cardId else current + cardId
        saveIdList("favorites", next)
        return next
    }

    /** Últimas tarjetas tocadas (ids), la más reciente primero. */
    fun recents(): List<String> = idList("recents")

    fun addRecent(cardId: String): List<String> {
        val next = (listOf(cardId) + recents().filter { it != cardId }).take(MAX_RECENTS)
        saveIdList("recents", next)
        return next
    }

    private fun idList(key: String): List<String> =
        prefs.getString(key, "").orEmpty().split(",").filter { it.isNotBlank() }

    private fun saveIdList(key: String, ids: List<String>) {
        prefs.edit().putString(key, ids.joinToString(",")).apply()
    }

    private companion object {
        const val LEGACY = "kora-settings"
        const val MAX_RECENTS = 12
    }
}
