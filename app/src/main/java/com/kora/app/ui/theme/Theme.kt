package com.kora.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta "bosque mágico" (misma que la app web)
val Night = Color(0xFF120B1F)
val Cream = Color(0xFF1F1733)
val Ink = Color(0xFFF4ECFF)
val Grape = Color(0xFFA855F7)
val GrapeDark = Color(0xFFD8B4FE)
val Bubble = Color(0xFFD946EF)
val Sunny = Color(0xFFFFD166)
val Mint = Color(0xFF34D399)
val Orange = Color(0xFFFF8A3D)
val Cloud = Color(0xFF3B2B58)
val Plum = Color(0xFF2A1B3D)
val CardInk = Color(0xFF5B21B6)
val CardBody = Color(0xFF5B4A75)

private val KoraColors = darkColorScheme(
    primary = Grape,
    onPrimary = Color.White,
    secondary = Bubble,
    onSecondary = Color.White,
    background = Night,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Cloud,
    onSurfaceVariant = Ink,
)

@Composable
fun KoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KoraColors, content = content)
}
