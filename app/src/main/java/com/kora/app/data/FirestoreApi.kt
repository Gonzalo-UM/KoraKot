package com.kora.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Cliente mínimo de Firestore vía REST.
 *
 * El proyecto usa reglas abiertas (lectura/escritura sin autenticación) y la
 * app web guarda las imágenes como data URL dentro del campo `image`, así que
 * no hace falta el SDK de Firebase ni Firebase Storage.
 */
class FirestoreApi(private val config: FirestoreConfig) {

    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()
    private val base =
        "https://firestore.googleapis.com/v1/projects/${config.projectId}/databases/(default)/documents"

    /** Devuelve pares (nombre completo del documento, objeto fields). */
    suspend fun listDocuments(collection: String): List<Pair<String, JSONObject>> = withContext(Dispatchers.IO) {
        val documents = mutableListOf<Pair<String, JSONObject>>()
        var pageToken: String? = null
        do {
            val url = buildString {
                append("$base/$collection?key=${config.apiKey}&pageSize=300")
                if (pageToken != null) append("&pageToken=").append(pageToken)
            }
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Firestore HTTP ${response.code}: ${body.take(200)}")
                }
                val root = JSONObject(body)
                val list = root.optJSONArray("documents")
                if (list != null) {
                    for (i in 0 until list.length()) {
                        val doc = list.getJSONObject(i)
                        val name = doc.getString("name")
                        val fields = doc.optJSONObject("fields") ?: JSONObject()
                        documents.add(name to fields)
                    }
                }
                pageToken = root.optString("nextPageToken", "").takeIf { it.isNotEmpty() }
            }
        } while (pageToken != null)
        documents
    }

    /** Crea un documento y devuelve su id. */
    suspend fun createDocument(collection: String, fields: JSONObject): String = withContext(Dispatchers.IO) {
        val body = JSONObject().put("fields", fields).toString()
        val request = Request.Builder()
            .url("$base/$collection?key=${config.apiKey}")
            .post(body.toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Firestore HTTP ${response.code}: ${text.take(200)}")
            }
            JSONObject(text).getString("name").substringAfterLast("/")
        }
    }

    suspend fun updateDocument(documentName: String, fields: JSONObject, paths: List<String>) = withContext(Dispatchers.IO) {
        val mask = paths.joinToString("&") { "updateMask.fieldPaths=$it" }
        val body = JSONObject().put("fields", fields).toString()
        val request = Request.Builder()
            .url("https://firestore.googleapis.com/v1/$documentName?$mask&key=${config.apiKey}")
            .patch(body.toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Firestore HTTP ${response.code}")
            }
        }
    }

    suspend fun deleteDocument(documentName: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://firestore.googleapis.com/v1/$documentName?key=${config.apiKey}")
            .delete()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Firestore HTTP ${response.code}")
            }
        }
    }

    fun documentName(collection: String, id: String): String =
        "projects/${config.projectId}/databases/(default)/documents/$collection/$id"
}
