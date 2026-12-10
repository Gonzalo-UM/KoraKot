package com.kora.app.data

import org.json.JSONObject

/** Mismo modelo que la app web: los documentos viven en Firestore y son compartidos. */
data class Card(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val image: String = "",
    val categoryId: String = "default",
    val color: String? = null,
    val background: String? = null,
    val fontFamily: String? = null,
    val design: String? = null,
    val voiceName: String? = null,
    val audioUrl: String? = null,
    val createdAt: String? = null,
)

data class Category(
    val id: String = "",
    val name: String = "",
)

const val DEFAULT_CATEGORY_ID = "default"
const val DEFAULT_CATEGORY_NAME = "Default"

// ---------- Helpers para leer y escribir campos de Firestore ----------

fun stringField(value: String): JSONObject = JSONObject().put("stringValue", value)

fun timestampField(iso: String): JSONObject = JSONObject().put("timestampValue", iso)

private fun field(fields: JSONObject, key: String): JSONObject? = fields.optJSONObject(key)

fun str(fields: JSONObject, key: String): String =
    field(fields, key)?.optString("stringValue", "") ?: ""

fun nullableStr(fields: JSONObject, key: String): String? =
    field(fields, key)?.optString("stringValue", "")?.takeIf { it.isNotEmpty() }

/** Ajustes visuales que se guardan como "instantánea" al crear un card nuevo. */
data class AppSettings(
    val userName: String = "Gustavo",
    val logoColor: String = "#c180ff",
    val cardColor: String = "#ffffff",
    val cardBackground: String = "ninguno",
    val fontFamily: String = "kids",
    val cardDesign: String = "clasico",
    val voiceName: String = "",
    // Última categoría abierta: el botón "¡A jugar!" del Home continúa ahí
    val lastCategoryId: String = "default",
    // Para celulares de bajo rendimiento: desactiva animaciones de la escena
    val animationsEnabled: Boolean = true,
)
