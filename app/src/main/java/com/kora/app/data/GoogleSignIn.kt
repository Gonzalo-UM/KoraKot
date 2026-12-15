package com.kora.app.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Muestra el selector de cuentas de Google y devuelve el ID token de la cuenta elegida,
 * o null si el usuario lo cerró. [activityContext] debe ser la Activity.
 */
suspend fun requestGoogleIdToken(activityContext: Context, webClientId: String): String? {
    if (webClientId.isBlank()) {
        throw AuthException("Falta configurar Google: agrega \"googleWebClientId\" en firestore.json.")
    }
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
        .build()
    return try {
        val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } else {
            throw AuthException("Google devolvió una credencial desconocida.")
        }
    } catch (e: GetCredentialCancellationException) {
        null
    } catch (e: NoCredentialException) {
        throw AuthException("No hay cuentas de Google en este dispositivo.")
    } catch (e: GetCredentialException) {
        throw AuthException("No se pudo usar Google: ${e.message ?: e.type}")
    }
}
