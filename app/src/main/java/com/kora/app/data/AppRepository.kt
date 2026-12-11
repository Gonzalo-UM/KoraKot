package com.kora.app.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AppRepository(private val api: FirestoreApi) {

    suspend fun getCategories(): List<Category> =
        api.listDocuments("categories").map { (name, fields) ->
            Category(
                id = name.substringAfterLast("/"),
                name = str(fields, "name"),
            )
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }

    suspend fun createCategory(categoryName: String): Category {
        val fields = JSONObject()
            .put("name", stringField(categoryName.trim()))
            .put("createdAt", timestampField(nowIso()))
        val id = api.createDocument("categories", fields)
        return Category(id = id, name = categoryName.trim())
    }

    /**
     * Las subcategorías se guardan como JSON en el campo "subcategories" de cada categoría
     * ([{"id":..,"name":..}]). Así no hace falta otra colección y la app web no se ve afectada.
     */
    suspend fun getSubcategories(): List<Subcategory> =
        api.listDocuments("categories").flatMap { (name, fields) ->
            val categoryId = name.substringAfterLast("/")
            parseSubcategories(str(fields, "subcategories")).map { (id, subName) ->
                Subcategory(id = id, name = subName, categoryId = categoryId)
            }
        }

    suspend fun createSubcategory(categoryId: String, subcategoryName: String): Subcategory {
        val docName = api.documentName("categories", categoryId)
        val current = api.listDocuments("categories")
            .firstOrNull { it.first.substringAfterLast("/") == categoryId }
            ?.let { parseSubcategories(str(it.second, "subcategories")) }
            ?: throw IllegalStateException("La categoría no existe")
        val id = subcategoryName.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "sub" } +
            "-" + java.util.UUID.randomUUID().toString().take(6)
        val updated = current + (id to subcategoryName.trim())
        val json = org.json.JSONArray()
        updated.forEach { (subId, subName) -> json.put(JSONObject().put("id", subId).put("name", subName)) }
        api.updateDocument(docName, JSONObject().put("subcategories", stringField(json.toString())), listOf("subcategories"))
        return Subcategory(id = id, name = subcategoryName.trim(), categoryId = categoryId)
    }

    /**
     * Elimina una categoría. Sus tarjetas no se borran: pasan a la categoría "Default"
     * (subcategoría "Default") para no perder nada.
     */
    suspend fun deleteCategory(categoryId: String) {
        getCards()
            .filter { it.categoryId == categoryId }
            .forEach { card ->
                updateCard(card.id, mapOf("categoryId" to DEFAULT_CATEGORY_ID, "subcategoryId" to DEFAULT_SUBCATEGORY_ID))
            }
        api.deleteDocument(api.documentName("categories", categoryId))
    }

    /**
     * Elimina una subcategoría. Sus tarjetas quedan en la misma categoría, en la
     * subcategoría "Default".
     */
    suspend fun deleteSubcategory(categoryId: String, subcategoryId: String) {
        val docName = api.documentName("categories", categoryId)
        val current = api.listDocuments("categories")
            .firstOrNull { it.first.substringAfterLast("/") == categoryId }
            ?.let { parseSubcategories(str(it.second, "subcategories")) }
            ?: throw IllegalStateException("La categoría no existe")
        getCards()
            .filter { it.categoryId == categoryId && it.subcategoryId == subcategoryId }
            .forEach { card -> updateCard(card.id, mapOf("subcategoryId" to DEFAULT_SUBCATEGORY_ID)) }
        val json = org.json.JSONArray()
        current.filter { it.first != subcategoryId }
            .forEach { (subId, subName) -> json.put(JSONObject().put("id", subId).put("name", subName)) }
        api.updateDocument(docName, JSONObject().put("subcategories", stringField(json.toString())), listOf("subcategories"))
    }

    private fun parseSubcategories(raw: String): List<Pair<String, String>> = runCatching {
        val array = org.json.JSONArray(raw.ifBlank { "[]" })
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            item.getString("id") to item.getString("name")
        }
    }.getOrDefault(emptyList())

    suspend fun getCards(): List<Card> =
        api.listDocuments("cards").map { (name, fields) ->
            Card(
                id = name.substringAfterLast("/"),
                title = str(fields, "title"),
                description = str(fields, "description"),
                image = str(fields, "image"),
                categoryId = str(fields, "categoryId").ifBlank { DEFAULT_CATEGORY_ID },
                subcategoryId = nullableStr(fields, "subcategoryId"),
                color = nullableStr(fields, "color"),
                background = nullableStr(fields, "background"),
                fontFamily = nullableStr(fields, "fontFamily"),
                design = nullableStr(fields, "design"),
                frame = nullableStr(fields, "frame"),
                voiceName = nullableStr(fields, "voiceName"),
                audioUrl = nullableStr(fields, "audioUrl"),
                createdAt = nullableStr(fields, "createdAt"),
            )
        }.sortedByDescending { it.createdAt ?: "" }

    suspend fun createCard(card: Card, settings: AppSettings): Card {
        val fields = JSONObject()
            .put("title", stringField(card.title))
            .put("description", stringField(card.description))
            .put("image", stringField(card.image))
            .put("categoryId", stringField(card.categoryId.ifBlank { DEFAULT_CATEGORY_ID }))
            .put("audioUrl", stringField(card.audioUrl ?: ""))
            .put("subcategoryId", stringField(card.subcategoryId ?: DEFAULT_SUBCATEGORY_ID))
            .put("createdAt", timestampField(nowIso()))
            // Instantánea de la apariencia de Parámetros, igual que la app web
            .put("color", stringField(settings.cardColor))
            .put("background", stringField(card.background ?: settings.cardBackground))
            .put("fontFamily", stringField(settings.fontFamily))
            .put("design", stringField(card.design ?: settings.cardDesign))
            .put("frame", stringField(card.frame ?: settings.cardFrame))
            .put("voiceName", stringField(settings.voiceName))

        val id = api.createDocument("cards", fields)
        return card.copy(id = id)
    }

    suspend fun updateCard(cardId: String, changes: Map<String, String>) {
        val fields = JSONObject()
        changes.forEach { (key, value) -> fields.put(key, stringField(value)) }
        api.updateDocument(api.documentName("cards", cardId), fields, changes.keys.toList())
    }

    suspend fun deleteCard(cardId: String) {
        api.deleteDocument(api.documentName("cards", cardId))
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
