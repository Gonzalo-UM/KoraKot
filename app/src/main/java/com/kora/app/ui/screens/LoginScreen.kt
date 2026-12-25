package com.kora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.AuthException
import com.kora.app.data.AuthManager
import com.kora.app.data.UserSession
import com.kora.app.data.requestGoogleIdToken
import com.kora.app.ui.components.KoraBackground
import com.kora.app.ui.components.LogoHeart
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night
import com.kora.app.ui.theme.OnGrape
import kotlinx.coroutines.launch

/**
 * Pantalla de inicio de sesión: correo y contraseña (entrar o crear cuenta) o Google.
 * [onSignedIn] recibe la sesión y prepara los datos del usuario antes de entrar.
 */
@Composable
fun LoginScreen(
    auth: AuthManager,
    googleWebClientId: String,
    onSignedIn: suspend (UserSession) -> Unit,
) {
    val activity = LocalContext.current
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> UserSession?) {
        if (busy) return
        busy = true; error = null; info = null
        scope.launch {
            try {
                block()?.let { onSignedIn(it) }
            } catch (e: AuthException) {
                error = e.message
            } catch (e: Exception) {
                error = "Algo salió mal: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun submit() = run {
        when {
            email.isBlank() || password.isBlank() -> { error = "Escribe tu correo y tu contraseña."; null }
            creating && name.isBlank() -> { error = "Escribe tu nombre."; null }
            creating -> auth.signUp(name, email, password)
            else -> auth.signIn(email, password)
        }
    }

    Box(Modifier.fillMaxSize()) {
        KoraBackground(animated = true)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LogoHeart(color = Grape, animated = false, modifier = Modifier.size(120.dp))
            Text("KORA", color = Color.White, fontFamily = FredokaOne, fontSize = 48.sp)
            Text(
                if (creating) "Crea tu cuenta para guardar tus tarjetas" else "Entra para ver tus tarjetas",
                color = Ink.copy(alpha = 0.85f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))

            Column(
                Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .background(Night.copy(alpha = 0.88f), RoundedCornerShape(28.dp))
                    .border(2.dp, Grape.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (creating) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Tu nombre") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    label = { Text("Correo") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Contraseña") }, singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Ocultar" else "Ver", color = Grape)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                error?.let { Text(it, color = Color(0xFFFF8A8A), fontSize = 14.sp) }
                info?.let { Text(it, color = Color(0xFF8BE3B0), fontSize = 14.sp) }

                Button(
                    onClick = { submit() },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Grape, contentColor = OnGrape),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (busy) CircularProgressIndicator(color = OnGrape, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    else Text(if (creating) "Crear cuenta" else "Entrar", fontFamily = FredokaOne, fontSize = 19.sp)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { creating = !creating; error = null; info = null }) {
                        Text(if (creating) "Ya tengo cuenta" else "Crear una cuenta", color = Grape, fontWeight = FontWeight.Bold)
                    }
                    if (!creating) {
                        TextButton(onClick = {
                            if (email.isBlank()) { error = "Escribe tu correo para recuperar la contraseña."; return@TextButton }
                            run {
                                auth.sendPasswordReset(email)
                                info = "Te enviamos un correo para cambiar la contraseña."
                                null
                            }
                        }) { Text("¿Olvidaste tu contraseña?", color = Ink.copy(alpha = 0.75f), fontSize = 13.sp) }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f), color = Ink.copy(alpha = 0.2f))
                    Text("  o  ", color = Ink.copy(alpha = 0.6f))
                    HorizontalDivider(Modifier.weight(1f), color = Ink.copy(alpha = 0.2f))
                }

                OutlinedButton(
                    onClick = {
                        run {
                            val token = requestGoogleIdToken(activity, googleWebClientId) ?: return@run null
                            auth.signInWithGoogle(token)
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Spacer(Modifier.size(10.dp))
                    Text("Continuar con Google", color = Ink, fontFamily = FredokaOne, fontSize = 17.sp)
                }
            }
        }
    }
}
