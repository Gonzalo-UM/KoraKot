package com.kora.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Colores que cambian con el tema (ver KoraThemes)
val Night: Color get() = KoraThemes.current.night
/** Recuadros translúcidos oscuros para que el texto se lea sobre el fondo ilustrado. */
val Panel: Color get() = KoraThemes.current.panel
val Cream = Color(0xFF1F1733)
val Ink = Color(0xFFF4ECFF)
val Grape: Color get() = KoraThemes.current.accent
/** Letras sobre el color de acento: blancas u oscuras, lo que se lea mejor en cada tema. */
val OnGrape: Color get() = if (Grape.luminance() > 0.35f) Night else Color.White
val GrapeDark: Color get() = KoraThemes.current.accentSoft
val Bubble = Color(0xFFD946EF)
val Sunny = Color(0xFFFFD166)
val Mint = Color(0xFF34D399)
val Orange = Color(0xFFFF8A3D)
val Cloud = Color(0xFF3B2B58)
val Plum = Color(0xFF2A1B3D)
val CardInk = Color(0xFF5B21B6)
val CardBody = Color(0xFF5B4A75)

private fun koraColors() = darkColorScheme(
    primary = Grape,
    onPrimary = OnGrape,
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
    MaterialTheme(colorScheme = koraColors(), content = content)
}
