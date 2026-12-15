package com.kora.app.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Datos del usuario con sesión iniciada: cada categoría y tarjeta lleva el campo
 * "ownerId" con su uid, y solo se leen las propias.
 */
class AppRepository(private val api: FirestoreApi, private val ownerId: String) {

    private suspend fun mine(collection: String): List<Pair<String, JSONObject>> =
        api.listDocuments(collection).filter { str(it.second, "ownerId") == ownerId }

    /**
     * Las categorías y tarjetas creadas antes del login no tienen dueño: se las queda
     * el primer usuario que inicia sesión. Devuelve cuántas se asignaron.
     */
    /**
     * Copia al usuario las categorías base (ownerId = "base", p. ej. Frases) que aún no tiene,
     * con sus tarjetas. Cada copia guarda "baseId" con el id de la plantilla.
     * [skip] son plantillas ya copiadas antes en este dispositivo (por si el usuario las borró).
     * Devuelve los ids de plantilla que el usuario ya tiene.
     */
    suspend fun seedBase(skip: Set<String>): Set<String> {
        val allCategories = api.listDocuments("categories")
        val baseCategories = allCategories.filter { str(it.second, "ownerId") == BASE_OWNER }
        if (baseCategories.isEmpty()) return emptySet()
        val have = allCategories.filter { str(it.second, "ownerId") == ownerId }.map { str(it.second, "baseId") }.toSet()
        val satisfied = baseCategories.map { it.first.substringAfterLast("/") }.filter { it in have }.toMutableSet()
        val todo = baseCategories.filter { (name, _) -> name.substringAfterLast("/").let { it !in have && it !in skip } }
        if (todo.isEmpty()) return satisfied
        val baseCards = api.listDocuments("cards").filter { str(it.second, "ownerId") == BASE_OWNER }
        for ((name, fields) in todo) {
            val baseId = name.substringAfterLast("/")
            val category = JSONObject(fields.toString())
                .put("ownerId", stringField(ownerId))
                .put("baseId", stringField(baseId))
            val newId = api.createDocument("categories", category)
            baseCards.filter { str(it.second, "categoryId") == baseId }.forEach { (_, cardFields) ->
                val card = JSONObject(cardFields.toString())
                    .put("ownerId", stringField(ownerId))
                    .put("categoryId", stringField(newId))
                api.createDocument("cards", card)
            }
            satisfied += baseId
        }
        return satisfied
    }

    suspend fun claimUnowned(): Int {
        var count = 0
        for (collection in listOf("categories", "cards")) {
            api.listDocuments(collection)
                .filter { str(it.second, "ownerId").isBlank() }
                .forEach { (name, _) ->
                    api.updateDocument(name, JSONObject().put("ownerId", stringField(ownerId)), listOf("ownerId"))
                    count++
                }
        }
        return count
    }

    suspend fun getCategories(): List<Category> =
        mine("categories").map { (name, fields) ->
            Category(
                id = name.substringAfterLast("/"),
                name = str(fields, "name"),
                icon = str(fields, "icon"),
            )
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }

    suspend fun createCategory(categoryName: String, icon: String = ""): Category {
        val fields = JSONObject()
            .put("name", stringField(categoryName.trim()))
            .put("createdAt", timestampField(nowIso()))
            .put("ownerId", stringField(ownerId))
        if (icon.isNotBlank()) fields.put("icon", stringField(icon))
        val id = api.createDocument("categories", fields)
        return Category(id = id, name = categoryName.trim(), icon = icon)
    }

    suspend fun setCategoryIcon(categoryId: String, icon: String) {
        api.updateDocument(api.documentName("categories", categoryId), JSONObject().put("icon", stringField(icon)), listOf("icon"))
    }

    /**
     * Las subcategorías se guardan como JSON en el campo "subcategories" de cada categoría
     * ([{"id":..,"name":..,"icon":..}]). Así no hace falta otra colección y la app web no se ve afectada.
     */
    suspend fun getSubcategories(): List<Subcategory> =
        mine("categories").flatMap { (name, fields) ->
            parseSubcategories(name.substringAfterLast("/"), str(fields, "subcategories"))
        }

    suspend fun createSubcategory(categoryId: String, subcategoryName: String, icon: String = ""): Subcategory {
        val current = subcategoriesStored(categoryId)
        val id = subcategoryName.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "sub" } +
            "-" + java.util.UUID.randomUUID().toString().take(6)
        val created = Subcategory(id = id, name = subcategoryName.trim(), categoryId = categoryId, icon = icon)
        saveSubcategories(categoryId, current + created)
        return created
    }

    suspend fun setSubcategoryIcon(categoryId: String, subcategoryId: String, icon: String) {
        val current = subcategoriesStored(categoryId)
        saveSubcategories(categoryId, current.map { if (it.id == subcategoryId) it.copy(icon = icon) else it })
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
        val current = subcategoriesStored(categoryId)
        getCards()
            .filter { it.categoryId == categoryId && it.subcategoryId == subcategoryId }
            .forEach { card -> updateCard(card.id, mapOf("subcategoryId" to DEFAULT_SUBCATEGORY_ID)) }
        saveSubcategories(categoryId, current.filter { it.id != subcategoryId })
    }

    private suspend fun subcategoriesStored(categoryId: String): List<Subcategory> =
        mine("categories")
            .firstOrNull { it.first.substringAfterLast("/") == categoryId }
            ?.let { parseSubcategories(categoryId, str(it.second, "subcategories")) }
            ?: throw IllegalStateException("La categoría no existe")

    private suspend fun saveSubcategories(categoryId: String, subcategories: List<Subcategory>) {
        val json = org.json.JSONArray()
        subcategories.forEach { sub ->
            val item = JSONObject().put("id", sub.id).put("name", sub.name)
            if (sub.icon.isNotBlank()) item.put("icon", sub.icon)
            json.put(item)
        }
        api.updateDocument(
            api.documentName("categories", categoryId),
            JSONObject().put("subcategories", stringField(json.toString())),
            listOf("subcategories"),
        )
    }

    private fun parseSubcategories(categoryId: String, raw: String): List<Subcategory> = runCatching {
        val array = org.json.JSONArray(raw.ifBlank { "[]" })
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Subcategory(
                id = item.getString("id"),
                name = item.getString("name"),
                categoryId = categoryId,
                icon = item.optString("icon", ""),
            )
        }
    }.getOrDefault(emptyList())

    suspend fun getCards(): List<Card> =
        mine("cards").map { (name, fields) ->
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
            .put("ownerId", stringField(ownerId))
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

    private companion object {
        /** Dueño de las plantillas que recibe cada usuario nuevo. */
        const val BASE_OWNER = "base"
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
