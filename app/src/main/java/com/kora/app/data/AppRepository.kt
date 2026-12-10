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

    suspend fun getCards(): List<Card> =
        api.listDocuments("cards").map { (name, fields) ->
            Card(
                id = name.substringAfterLast("/"),
                title = str(fields, "title"),
                description = str(fields, "description"),
                image = str(fields, "image"),
                categoryId = str(fields, "categoryId").ifBlank { DEFAULT_CATEGORY_ID },
                color = nullableStr(fields, "color"),
                background = nullableStr(fields, "background"),
                fontFamily = nullableStr(fields, "fontFamily"),
                design = nullableStr(fields, "design"),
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
            .put("createdAt", timestampField(nowIso()))
            // Instantánea de la apariencia de Parámetros, igual que la app web
            .put("color", stringField(settings.cardColor))
            .put("background", stringField(settings.cardBackground))
            .put("fontFamily", stringField(settings.fontFamily))
            .put("design", stringField(card.design ?: settings.cardDesign))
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
