package com.kora.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** Documento leído de Firestore: nombre completo, campos y fecha de última modificación. */
data class FirestoreDoc(
    val name: String,
    val fields: JSONObject,
    val updateTime: String,
) {
    val id: String get() = name.substringAfterLast("/")
}

/**
 * Cliente mínimo de Firestore vía REST (sin el SDK de Firebase).
 *
 * Si hay sesión, cada petición lleva el ID token del usuario ([tokenProvider]) para que
 * las reglas de seguridad sepan quién pide los datos. Las lecturas se hacen con consultas
 * filtradas ([query]) para descargar solo lo del usuario, no toda la colección.
 */
class FirestoreApi(
    private val config: FirestoreConfig,
    private val tokenProvider: (suspend () -> String?)? = null,
) {

    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()
    private val root = "https://firestore.googleapis.com/v1"
    private val base = "$root/projects/${config.projectId}/databases/(default)/documents"

    private suspend fun request(url: String): Request.Builder {
        val builder = Request.Builder().url(url)
        tokenProvider?.invoke()?.let { builder.header("Authorization", "Bearer $it") }
        return builder
    }

    private fun check(code: Int, ok: Boolean, body: String) {
        if (!ok) throw IllegalStateException("Firestore HTTP $code: ${body.take(200)}")
    }

    /**
     * Documentos de [collection] cuyo campo [field] es igual a [value].
     * Con [select] solo se traen esos campos (p. ej. sin la imagen, que pesa mucho).
     */
    suspend fun query(
        collection: String,
        field: String,
        value: String,
        select: List<String>? = null,
    ): List<FirestoreDoc> {
        val structured = JSONObject()
            .put("from", JSONArray().put(JSONObject().put("collectionId", collection)))
            .put(
                "where",
                JSONObject().put(
                    "fieldFilter",
                    JSONObject()
                        .put("field", JSONObject().put("fieldPath", field))
                        .put("op", "EQUAL")
                        .put("value", JSONObject().put("stringValue", value)),
                ),
            )
        if (select != null) {
            val fields = JSONArray()
            select.forEach { fields.put(JSONObject().put("fieldPath", it)) }
            structured.put("select", JSONObject().put("fields", fields))
        }
        val body = JSONObject().put("structuredQuery", structured).toString()
        val builder = request("$base:runQuery?key=${config.apiKey}")
        return withContext(Dispatchers.IO) {
            client.newCall(builder.post(body.toRequestBody(jsonType)).build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                check(response.code, response.isSuccessful, text)
                val results = JSONArray(text)
                (0 until results.length()).mapNotNull { i ->
                    results.getJSONObject(i).optJSONObject("document")?.toDoc()
                }
            }
        }
    }

    /** Lee varios documentos de una vez; con [mask] solo esos campos. */
    suspend fun batchGet(names: List<String>, mask: List<String>? = null): List<FirestoreDoc> {
        if (names.isEmpty()) return emptyList()
        val out = mutableListOf<FirestoreDoc>()
        for (chunk in names.chunked(100)) {
            val body = JSONObject().put("documents", JSONArray(chunk))
            if (mask != null) body.put("mask", JSONObject().put("fieldPaths", JSONArray(mask)))
            val builder = request("$base:batchGet?key=${config.apiKey}")
            withContext(Dispatchers.IO) {
                client.newCall(builder.post(body.toString().toRequestBody(jsonType)).build()).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    check(response.code, response.isSuccessful, text)
                    val results = JSONArray(text)
                    for (i in 0 until results.length()) {
                        results.getJSONObject(i).optJSONObject("found")?.toDoc()?.let(out::add)
                    }
                }
            }
        }
        return out
    }

    /** Crea un documento y devuelve su id. */
    suspend fun createDocument(collection: String, fields: JSONObject): String {
        val body = JSONObject().put("fields", fields).toString()
        val builder = request("$base/$collection?key=${config.apiKey}")
        return withContext(Dispatchers.IO) {
            client.newCall(builder.post(body.toRequestBody(jsonType)).build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                check(response.code, response.isSuccessful, text)
                JSONObject(text).getString("name").substringAfterLast("/")
            }
        }
    }

    suspend fun updateDocument(documentName: String, fields: JSONObject, paths: List<String>) {
        val mask = paths.joinToString("&") { "updateMask.fieldPaths=$it" }
        val body = JSONObject().put("fields", fields).toString()
        val builder = request("$root/$documentName?$mask&key=${config.apiKey}")
        withContext(Dispatchers.IO) {
            client.newCall(builder.patch(body.toRequestBody(jsonType)).build()).execute().use { response ->
                check(response.code, response.isSuccessful, response.body?.string().orEmpty())
            }
        }
    }

    suspend fun deleteDocument(documentName: String) {
        val builder = request("$root/$documentName?key=${config.apiKey}")
        withContext(Dispatchers.IO) {
            client.newCall(builder.delete().build()).execute().use { response ->
                check(response.code, response.isSuccessful, response.body?.string().orEmpty())
            }
        }
    }

    fun documentName(collection: String, id: String): String =
        "projects/${config.projectId}/databases/(default)/documents/$collection/$id"

    private fun JSONObject.toDoc() = FirestoreDoc(
        name = getString("name"),
        fields = optJSONObject("fields") ?: JSONObject(),
        updateTime = optString("updateTime"),
    )
}
