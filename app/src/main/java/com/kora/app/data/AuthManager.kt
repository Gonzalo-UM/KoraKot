package com.kora.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

/** Usuario con sesión iniciada. */
data class UserSession(
    val uid: String,
    val email: String,
    val name: String,
)

/** Error de inicio de sesión con un mensaje listo para mostrar. */
class AuthException(message: String) : Exception(message)

/**
 * Inicio de sesión con Firebase Authentication vía REST (Identity Toolkit),
 * igual que Firestore: sin el SDK de Firebase.
 *
 * Soporta correo + contraseña y Google (con el ID token que entrega Credential Manager).
 * La sesión (uid, correo, nombre y refresh token) se guarda en SharedPreferences.
 */
class AuthManager(context: Context, private val config: FirestoreConfig) {

    private val prefs = context.getSharedPreferences("kora-auth", Context.MODE_PRIVATE)
    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()
    private val formType = "application/x-www-form-urlencoded".toMediaType()
    private val base = "https://identitytoolkit.googleapis.com/v1/accounts"

    /** Sesión guardada, o null si nadie ha iniciado sesión. */
    fun currentSession(): UserSession? {
        val uid = prefs.getString("uid", null) ?: return null
        return UserSession(
            uid = uid,
            email = prefs.getString("email", "") ?: "",
            name = prefs.getString("name", "") ?: "",
        )
    }

    suspend fun signIn(email: String, password: String): UserSession {
        val result = post(
            "signInWithPassword",
            JSONObject().put("email", email.trim()).put("password", password).put("returnSecureToken", true),
        )
        return save(result, fallbackName = result.optString("displayName"))
    }

    suspend fun signUp(name: String, email: String, password: String): UserSession {
        val result = post(
            "signUp",
            JSONObject().put("email", email.trim()).put("password", password).put("returnSecureToken", true),
        )
        // Guarda el nombre en la cuenta para verlo también desde otros dispositivos
        runCatching {
            post(
                "update",
                JSONObject().put("idToken", result.getString("idToken")).put("displayName", name.trim())
                    .put("returnSecureToken", false),
            )
        }
        return save(result, fallbackName = name.trim())
    }

    /** Entra con el ID token de Google obtenido con Credential Manager. */
    suspend fun signInWithGoogle(googleIdToken: String): UserSession {
        val result = post(
            "signInWithIdp",
            JSONObject()
                .put("postBody", "id_token=$googleIdToken&providerId=google.com")
                .put("requestUri", "http://localhost")
                .put("returnIdpCredential", true)
                .put("returnSecureToken", true),
        )
        val name = result.optString("displayName").ifBlank { result.optString("fullName") }
        return save(result, fallbackName = name)
    }

    suspend fun sendPasswordReset(email: String) {
        post("sendOobCode", JSONObject().put("requestType", "PASSWORD_RESET").put("email", email.trim()))
    }

    /**
     * ID token vigente para enviar a Firestore (dura 1 hora). Si venció, lo renueva con el
     * refresh token. Devuelve null si no hay sesión o no se pudo renovar.
     */
    suspend fun idToken(): String? {
        val token = prefs.getString("idToken", null)
        val expiresAt = prefs.getLong("idTokenExpiresAt", 0L)
        if (token != null && System.currentTimeMillis() < expiresAt - 60_000) return token
        val refresh = prefs.getString("refreshToken", null)?.takeIf { it.isNotBlank() } ?: return null
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("https://securetoken.googleapis.com/v1/token?key=${config.apiKey}")
                .post("grant_type=refresh_token&refresh_token=$refresh".toRequestBody(formType))
                .build()
            // Sin internet la falla se avisa (IOException) para que los cambios queden en cola y no se pierdan
            client.newCall(request).execute().use { response ->
                if (response.code == 429 || response.code >= 500) throw IOException("No se pudo renovar la sesión (${response.code})")
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string().orEmpty())
                val fresh = json.getString("id_token")
                prefs.edit()
                    .putString("idToken", fresh)
                    .putLong("idTokenExpiresAt", System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000)
                    .putString("refreshToken", json.optString("refresh_token", refresh))
                    .apply()
                fresh
            }
        }
    }

    fun signOut() {
        prefs.edit().clear().apply()
    }

    private fun save(result: JSONObject, fallbackName: String): UserSession {
        val email = result.optString("email")
        val session = UserSession(
            uid = result.getString("localId"),
            email = email,
            name = fallbackName.ifBlank { email.substringBefore("@") },
        )
        prefs.edit()
            .putString("uid", session.uid)
            .putString("email", session.email)
            .putString("name", session.name)
            .putString("refreshToken", result.optString("refreshToken"))
            .putString("idToken", result.optString("idToken"))
            .putLong("idTokenExpiresAt", System.currentTimeMillis() + result.optString("expiresIn", "3600").toLong() * 1000)
            .apply()
        return session
    }

    private suspend fun post(method: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$base:$method?key=${config.apiKey}")
            .post(body.toString().toRequestBody(jsonType))
            .build()
        val response = runCatching { client.newCall(request).execute() }
            .getOrElse { throw AuthException("No hay conexión a internet. Inténtalo de nuevo.") }
        response.use {
            val text = it.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (!it.isSuccessful) {
                val code = json.optJSONObject("error")?.optString("message").orEmpty()
                throw AuthException(friendlyMessage(code))
            }
            json
        }
    }

    private fun friendlyMessage(code: String): String = when {
        code.startsWith("EMAIL_EXISTS") -> "Ya existe una cuenta con ese correo. Prueba entrar."
        code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") ||
            code.startsWith("EMAIL_NOT_FOUND") -> "El correo o la contraseña no son correctos."
        code.startsWith("INVALID_EMAIL") -> "Ese correo no es válido."
        code.startsWith("WEAK_PASSWORD") || code.startsWith("MISSING_PASSWORD") ->
            "La contraseña debe tener al menos 6 caracteres."
        code.startsWith("USER_DISABLED") -> "Esta cuenta está desactivada."
        code.startsWith("TOO_MANY_ATTEMPTS") -> "Demasiados intentos. Espera un momento e inténtalo de nuevo."
        code.startsWith("CONFIGURATION_NOT_FOUND") || code.startsWith("OPERATION_NOT_ALLOWED") ||
            code.startsWith("PASSWORD_LOGIN_DISABLED") ->
            "El inicio de sesión aún no está activado en Firebase."
        code.startsWith("INVALID_IDP_RESPONSE") -> "Google no aceptó el inicio de sesión. Inténtalo de nuevo."
        else -> "No se pudo iniciar sesión ($code)."
    }
}
