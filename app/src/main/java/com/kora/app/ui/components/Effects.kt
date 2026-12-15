package com.kora.app.ui.components

import com.kora.app.ui.theme.KoraThemes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.ui.theme.FredokaOne

import androidx.compose.foundation.layout.PaddingValues

/** Píldora de la barra superior ("Nueva", etc.), con sombra suave (sin losa dura). */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFFF8A3D),
    contentColor: Color = Color.White,
    leadingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.shadow(elevation = 8.dp, shape = RoundedCornerShape(50)),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontFamily = FredokaOne, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/** Botón "de juguete" con sombra dura debajo, como los de la app web. */
/**
 * Botón en estilo sticker del bosque: color plano, contorno crema como los animales y una
 * sombra dura debajo. Por defecto es verde musgo; [forestWood] da la versión de madera.
 */
@Composable
fun ToyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = KoraThemes.current.primaryButton,
    shadowColor: Color = KoraThemes.current.primaryShadow,
    contentColor: Color = Color(0xFFF4F0E6),
    fontFamily: FontFamily = FredokaOne,
) {
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .background(shadowColor, RoundedCornerShape(50))
        )
        Box(Modifier.padding(bottom = 5.dp)) {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(50),
                border = BorderStroke(3.dp, Color(0xFFF4F0E6)),
                colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text, fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, letterSpacing = 0.5.sp)
            }
        }
    }
}

/** Colores del botón secundario del tema (madera en el bosque, coral en el océano). */
val WoodButton: Color get() = KoraThemes.current.secondaryButton
val WoodButtonShadow: Color get() = KoraThemes.current.secondaryShadow
