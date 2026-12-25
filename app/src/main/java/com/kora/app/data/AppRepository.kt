package com.kora.app.data

import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Datos del usuario con sesión iniciada: cada categoría y tarjeta lleva el campo
 * "ownerId" con su uid. Las lecturas son consultas filtradas por ese campo, así
 * Firestore solo entrega (y cobra) lo del usuario.
 *
 * Las tarjetas se leen sin la imagen ni el audio; esos campos pesados se guardan en
 * [media] y solo se descargan cuando la tarjeta cambió.
 */
class AppRepository(
    private val api: FirestoreApi,
    private val ownerId: String,
    private val media: CardMediaCache? = null,
    private val local: LocalStore? = null,
) {

    // Memoria breve: el menú pide categorías, subcategorías y tarjetas a la vez; así se
    // consultan una sola vez. Cualquier escritura la invalida.
    private val memo = mutableMapOf<String, Pair<Long, List<FirestoreDoc>>>()
    private val memoLock = Mutex()
    private val flushLock = Mutex()

    /** true si la última lectura salió de la copia del teléfono por falta de internet. */
    @Volatile
    var offline: Boolean = false
        private set

    private suspend fun mine(collection: String, select: List<String>? = null): List<FirestoreDoc> =
        memoLock.withLock {
            val key = collection + (select?.joinToString(",") ?: "")
            memo[key]?.let { (time, docs) -> if (System.currentTimeMillis() - time < MEMO_MS) return@withLock docs }
            val docs = readMine(collection, select)
            memo[key] = System.currentTimeMillis() to docs
            docs
        }

    /** Lee de Firestore y guarda la copia local; sin internet usa esa copia. */
    private suspend fun readMine(collection: String, select: List<String>?): List<FirestoreDoc> {
        val store = local ?: return api.query(collection, "ownerId", ownerId, select)
        flushPending()
        // Con cambios aún sin enviar, la copia local es la más al día
        if (store.hasPending()) {
            offline = true
            return store.snapshot(collection).orEmpty()
        }
        return try {
            api.query(collection, "ownerId", ownerId, select).also {
                store.saveSnapshot(collection, it)
                offline = false
            }
        } catch (e: IOException) {
            offline = true
            store.snapshot(collection) ?: throw IOException("Sin conexión a internet y aún no hay tarjetas guardadas en este dispositivo.", e)
        } catch (e: FirestoreHttpException) {
            // Sesión vencida o servidor con problemas: se sigue con las tarjetas del teléfono
            if (!e.temporary) throw e
            offline = true
            store.snapshot(collection) ?: throw e
        }
    }

    /** Envía los cambios hechos sin conexión, en orden. Se detiene si sigue sin internet. */
    suspend fun flushPending() {
        val store = local ?: return
        if (!flushLock.tryLock()) return
        try {
            while (true) {
                val op = store.pending().firstOrNull() ?: break
                try {
                    send(op)
                } catch (e: IOException) {
                    return
                } catch (e: FirestoreHttpException) {
                    if (e.temporary) return
                    // Ya existe (se envió antes) o ya no se puede aplicar: no bloquear la cola
                    Log.w("AppRepository", "Cambio sin conexión descartado: ${op.type} ${op.id}", e)
                }
                store.dropFirst()
            }
        } finally {
            flushLock.unlock()
        }
    }

    private suspend fun send(op: PendingOp) {
        when (op.type) {
            "create" -> api.createDocument(op.collection, op.fields, op.id)
            "update" -> api.updateDocument(api.documentName(op.collection, op.id), op.fields, op.paths)
            "delete" -> api.deleteDocument(api.documentName(op.collection, op.id))
        }
    }

    /** Aplica el cambio a la copia local y lo envía; sin internet queda en cola. */
    private suspend fun write(op: PendingOp) {
        memo.clear()
        val store = local
        if (store == null) {
            send(op)
            return
        }
        applyLocally(store, op)
        if (store.hasPending()) {
            store.enqueue(op)
            flushPending()
            return
        }
        try {
            send(op)
        } catch (e: IOException) {
            offline = true
            store.enqueue(op)
        } catch (e: FirestoreHttpException) {
            if (!e.temporary) throw e
            store.enqueue(op)
        }
    }

    private fun applyLocally(store: LocalStore, op: PendingOp) {
        val docs = store.snapshot(op.collection)?.toMutableList() ?: mutableListOf()
        val stamp = "local-${System.currentTimeMillis()}"
        val name = api.documentName(op.collection, op.id)
        val index = docs.indexOfFirst { it.id == op.id }
        when (op.type) {
            "create" -> {
                val fields = JSONObject(op.fields.toString())
                if (op.collection == "cards") {
                    media?.put(op.id, stamp, CardMediaCache.Media(str(fields, "image"), str(fields, "audioUrl")))
                    fields.remove("image")
                    fields.remove("audioUrl")
                }
                if (index >= 0) docs.removeAt(index)
                docs.add(FirestoreDoc(name, fields, stamp))
            }
            "update" -> if (index >= 0) {
                val old = docs[index]
                val fields = JSONObject(old.fields.toString())
                op.paths.forEach { path -> if (op.fields.has(path)) fields.put(path, op.fields.get(path)) }
                if (op.collection == "cards") {
                    val previous = media?.get(op.id, old.updateTime)
                    val image = if ("image" in op.paths) str(op.fields, "image") else previous?.image.orEmpty()
                    val audio = if ("audioUrl" in op.paths) str(op.fields, "audioUrl") else previous?.audioUrl.orEmpty()
                    media?.put(op.id, stamp, CardMediaCache.Media(image, audio))
                    fields.remove("image")
                    fields.remove("audioUrl")
                }
                docs[index] = FirestoreDoc(name, fields, stamp)
            }
            "delete" -> if (index >= 0) docs.removeAt(index)
        }
        store.saveSnapshot(op.collection, docs)
    }

    private suspend fun create(collection: String, fields: JSONObject): String {
        val id = newId()
        write(PendingOp("create", collection, id, fields))
        return id
    }

    private suspend fun update(collection: String, id: String, fields: JSONObject, paths: List<String>) =
        write(PendingOp("update", collection, id, fields, paths))

    private suspend fun delete(collection: String, id: String) = write(PendingOp("delete", collection, id))

    /** Id de documento como los de Firestore (20 letras y números), creado en el teléfono. */
    private fun newId(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = java.security.SecureRandom()
        return (1..20).map { chars[random.nextInt(chars.length)] }.joinToString("")
    }

    /**
     * Copia al usuario las categorías base (ownerId = "base", p. ej. Frases) que aún no tiene,
     * con sus tarjetas. Cada copia guarda "baseId" con el id de la plantilla.
     * [skip] son plantillas ya copiadas antes en este dispositivo (por si el usuario las borró).
     * Devuelve los ids de plantilla que el usuario ya tiene.
     */
    suspend fun seedBase(skip: Set<String>): Set<String> {
        val baseCategories = api.query("categories", "ownerId", BASE_OWNER)
        if (baseCategories.isEmpty()) return emptySet()
        val mineNow = mine("categories")
        // Sin internet no se sabe con certeza qué tiene el usuario: no copiar nada (evita duplicados)
        if (offline) return emptySet()
        val have = mineNow.map { str(it.fields, "baseId") }.toSet()
        val satisfied = baseCategories.map { it.id }.filter { it in have }.toMutableSet()
        val todo = baseCategories.filter { it.id !in have && it.id !in skip }
        if (todo.isEmpty()) return satisfied
        val baseCards = api.query("cards", "ownerId", BASE_OWNER)
        for (template in todo) {
            val category = JSONObject(template.fields.toString())
                .put("ownerId", stringField(ownerId))
                .put("baseId", stringField(template.id))
            val newId = create("categories", category)
            baseCards.filter { str(it.fields, "categoryId") == template.id }.forEach { card ->
                create(
                    "cards",
                    JSONObject(card.fields.toString())
                        .put("ownerId", stringField(ownerId))
                        .put("categoryId", stringField(newId)),
                )
            }
            satisfied += template.id
        }
        return satisfied
    }

    suspend fun getCategories(): List<Category> =
        mine("categories").map { doc ->
            Category(
                id = doc.id,
                name = str(doc.fields, "name"),
                icon = str(doc.fields, "icon"),
            )
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }

    suspend fun createCategory(categoryName: String, icon: String = ""): Category {
        val fields = JSONObject()
            .put("name", stringField(categoryName.trim()))
            .put("createdAt", timestampField(nowIso()))
            .put("ownerId", stringField(ownerId))
        if (icon.isNotBlank()) fields.put("icon", stringField(icon))
        val id = create("categories", fields)
        return Category(id = id, name = categoryName.trim(), icon = icon)
    }

    suspend fun setCategoryIcon(categoryId: String, icon: String) {
        update("categories", categoryId, JSONObject().put("icon", stringField(icon)), listOf("icon"))
    }

    /**
     * Las subcategorías se guardan como JSON en el campo "subcategories" de cada categoría
     * ([{"id":..,"name":..,"icon":..}]). Así no hace falta otra colección y la app web no se ve afectada.
     */
    suspend fun getSubcategories(): List<Subcategory> =
        mine("categories").flatMap { doc -> parseSubcategories(doc.id, str(doc.fields, "subcategories")) }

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
        delete("categories", categoryId)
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
            .firstOrNull { it.id == categoryId }
            ?.let { parseSubcategories(categoryId, str(it.fields, "subcategories")) }
            ?: throw IllegalStateException("La categoría no existe")

    private suspend fun saveSubcategories(categoryId: String, subcategories: List<Subcategory>) {
        val json = org.json.JSONArray()
        subcategories.forEach { sub ->
            val item = JSONObject().put("id", sub.id).put("name", sub.name)
            if (sub.icon.isNotBlank()) item.put("icon", sub.icon)
            json.put(item)
        }
        update("categories", categoryId, JSONObject().put("subcategories", stringField(json.toString())), listOf("subcategories"))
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

    suspend fun getCards(): List<Card> {
        // Sin imagen ni audio (los campos pesados) si hay caché; con caché se completan aparte
        val docs = mine("cards", if (media != null) LIGHT_CARD_FIELDS else null)
        val heavy = loadMedia(docs)
        return docs.map { doc ->
            val fields = doc.fields
            val extra = heavy[doc.id]
            Card(
                id = doc.id,
                title = str(fields, "title"),
                description = str(fields, "description"),
                image = extra?.image ?: str(fields, "image"),
                categoryId = str(fields, "categoryId").ifBlank { DEFAULT_CATEGORY_ID },
                subcategoryId = nullableStr(fields, "subcategoryId"),
                color = nullableStr(fields, "color"),
                background = nullableStr(fields, "background"),
                fontFamily = nullableStr(fields, "fontFamily"),
                design = nullableStr(fields, "design"),
                frame = nullableStr(fields, "frame"),
                voiceName = nullableStr(fields, "voiceName"),
                audioUrl = (extra?.audioUrl ?: str(fields, "audioUrl")).ifBlank { null },
                createdAt = nullableStr(fields, "createdAt"),
            )
        }.sortedByDescending { it.createdAt ?: "" }
    }

    /** Imagen y audio de cada tarjeta: de la caché si no cambió, si no se descargan juntos. */
    private suspend fun loadMedia(docs: List<FirestoreDoc>): Map<String, CardMediaCache.Media> {
        val cache = media ?: return emptyMap()
        val result = mutableMapOf<String, CardMediaCache.Media>()
        val missing = mutableListOf<FirestoreDoc>()
        docs.forEach { doc -> cache.get(doc.id, doc.updateTime)?.let { result[doc.id] = it } ?: missing.add(doc) }
        // Las creadas sin conexión aún no están en Firestore: no hay qué descargar
        missing.removeAll { it.updateTime.startsWith("local-") }
        if (missing.isNotEmpty()) {
            try {
                api.batchGet(missing.map { it.name }, listOf("image", "audioUrl")).forEach { full ->
                    val item = CardMediaCache.Media(str(full.fields, "image"), str(full.fields, "audioUrl"))
                    cache.put(full.id, full.updateTime, item)
                    result[full.id] = item
                }
            } catch (e: IOException) {
                // Sin internet: se muestran sin imagen las que no estaban guardadas
                offline = true
            }
        }
        return result
    }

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

        val id = create("cards", fields)
        return card.copy(id = id)
    }

    suspend fun updateCard(cardId: String, changes: Map<String, String>) {
        val fields = JSONObject()
        changes.forEach { (key, value) -> fields.put(key, stringField(value)) }
        update("cards", cardId, fields, changes.keys.toList())
    }

    suspend fun deleteCard(cardId: String) {
        delete("cards", cardId)
        media?.remove(cardId)
    }

    private companion object {
        /** Dueño de las plantillas que recibe cada usuario nuevo. */
        const val BASE_OWNER = "base"
        const val MEMO_MS = 3_000L
        val LIGHT_CARD_FIELDS = listOf(
            "title", "description", "categoryId", "subcategoryId", "color", "background",
            "fontFamily", "design", "frame", "voiceName", "createdAt", "ownerId",
        )
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
