package com.kora.app.data

import org.json.JSONObject

/** Mismo modelo que la app web: los documentos viven en Firestore y son compartidos. */
data class Card(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val image: String = "",
    val categoryId: String = "default",
    /** Subcategoría dentro de la categoría; null o desconocida = la subcategoría "Default". */
    val subcategoryId: String? = null,
    val color: String? = null,
    val background: String? = null,
    val fontFamily: String? = null,
    val design: String? = null,
    /** Borde decorado (ver FRAME_LABELS); null = el de Parámetros. */
    val frame: String? = null,
    val voiceName: String? = null,
    val audioUrl: String? = null,
    val createdAt: String? = null,
)

data class Category(
    val id: String = "",
    val name: String = "",
    // Emoji elegido por el usuario (vacío = ícono por defecto)
    val icon: String = "",
)

/** Ícono a mostrar de una categoría. */
val Category.shownIcon: String get() = icon.ifBlank { if (id == DEFAULT_CATEGORY_ID) "🌈" else "📁" }

/**
 * Subcategoría de una categoría (colección "subcategories"). Las tarjetas siguen guardando su
 * categoryId (así la app web las sigue viendo) y además un subcategoryId.
 */
data class Subcategory(
    val id: String = "",
    val name: String = "",
    val categoryId: String = "",
    val createdAt: String? = null,
    val icon: String = "",
)

/** Ícono a mostrar de una subcategoría. */
val Subcategory.shownIcon: String get() = icon.ifBlank { "🏷️" }

/** Subcategoría virtual para las tarjetas que no tienen una (o cuando la categoría no tiene ninguna). */
const val DEFAULT_SUBCATEGORY_ID = "default"
const val DEFAULT_SUBCATEGORY_NAME = "Otras"

/** Subcategoría real de la tarjeta, o "default" si no tiene o ya no existe. */
fun Card.subcategoryIn(subcategories: List<Subcategory>): String {
    val sub = subcategoryId
    return if (sub != null && subcategories.any { it.id == sub && it.categoryId == categoryId.ifBlank { DEFAULT_CATEGORY_ID } }) sub
    else DEFAULT_SUBCATEGORY_ID
}

/**
 * Subcategorías que se muestran para una categoría: las reales y, si la categoría no tiene
 * ninguna o le quedan tarjetas sin subcategoría, la "Default".
 */
fun subcategoriesOf(categoryId: String, subcategories: List<Subcategory>, cards: List<Card>?): List<Subcategory> {
    val real = subcategories.filter { it.categoryId == categoryId }
    val orphans = cards?.any { it.categoryId.ifBlank { DEFAULT_CATEGORY_ID } == categoryId && it.subcategoryIn(subcategories) == DEFAULT_SUBCATEGORY_ID } ?: false
    val default = Subcategory(DEFAULT_SUBCATEGORY_ID, DEFAULT_SUBCATEGORY_NAME, categoryId)
    return if (real.isEmpty() || orphans) listOf(default) + real else real
}

/**
 * "Todo": muestra todas las tarjetas del usuario. Usa el id "default" (el de las tarjetas sin
 * categoría), así esas tarjetas también se ven aquí.
 */
const val DEFAULT_CATEGORY_ID = "default"
const val DEFAULT_CATEGORY_NAME = "Todo"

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
    val userName: String = "Aurora",
    val logoColor: String = "#c180ff",
    val cardColor: String = "#ffffff",
    val cardBackground: String = "ninguno",
    val fontFamily: String = "kids",
    val cardDesign: String = "clasico",
    val cardFrame: String = "ninguno",
    // Escena de fondo de la app (0 a 3, ver FOREST_SCENES)
    val appScene: Int = 3,
    // Tema visual de toda la app: "bosque" u "oceano" (ver KoraThemes)
    val theme: String = "bosque",
    val voiceName: String = "",
    // Última categoría abierta: el botón "¡A jugar!" del Home continúa ahí
    val lastCategoryId: String = "default",
    // Para celulares de bajo rendimiento: desactiva animaciones de la escena
    val animationsEnabled: Boolean = true,
)
