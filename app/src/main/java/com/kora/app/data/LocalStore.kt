package com.kora.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Cambio hecho sin conexión que falta enviar a Firestore. */
data class PendingOp(
    val type: String, // "create", "update" o "delete"
    val collection: String,
    val id: String,
    val fields: JSONObject = JSONObject(),
    val paths: List<String> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("type", type)
        .put("collection", collection)
        .put("id", id)
        .put("fields", fields)
        .put("paths", JSONArray(paths))

    companion object {
        fun fromJson(json: JSONObject) = PendingOp(
            type = json.getString("type"),
            collection = json.getString("collection"),
            id = json.getString("id"),
            fields = json.optJSONObject("fields") ?: JSONObject(),
            paths = json.optJSONArray("paths")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
        )
    }
}

/**
 * Copia local de las categorías y tarjetas del usuario, para usar Kora sin internet,
 * y la cola de cambios hechos sin conexión (se envían cuando vuelve la red).
 */
class LocalStore(context: Context, uid: String) {

    private val dir = File(context.filesDir, "offline-$uid").apply { mkdirs() }
    private val pendingFile = File(dir, "pending.json")

    private fun snapshotFile(collection: String) = File(dir, "$collection.json")

    @Synchronized
    fun snapshot(collection: String): List<FirestoreDoc>? = runCatching {
        val file = snapshotFile(collection)
        if (!file.exists()) return null
        val array = JSONArray(file.readText())
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            FirestoreDoc(item.getString("name"), item.getJSONObject("fields"), item.optString("updateTime"))
        }
    }.getOrNull()

    @Synchronized
    fun saveSnapshot(collection: String, docs: List<FirestoreDoc>) {
        val array = JSONArray()
        docs.forEach { doc ->
            array.put(JSONObject().put("name", doc.name).put("fields", doc.fields).put("updateTime", doc.updateTime))
        }
        runCatching { snapshotFile(collection).writeText(array.toString()) }
    }

    @Synchronized
    fun pending(): List<PendingOp> = runCatching {
        if (!pendingFile.exists()) return emptyList()
        val array = JSONArray(pendingFile.readText())
        (0 until array.length()).map { PendingOp.fromJson(array.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    @Synchronized
    fun hasPending(): Boolean = pending().isNotEmpty()

    @Synchronized
    fun enqueue(op: PendingOp) = savePending(pending() + op)

    /** Quita la primera operación de la cola (ya enviada o descartada). */
    @Synchronized
    fun dropFirst() = savePending(pending().drop(1))

    private fun savePending(ops: List<PendingOp>) {
        val array = JSONArray()
        ops.forEach { array.put(it.toJson()) }
        runCatching { pendingFile.writeText(array.toString()) }
    }
}
