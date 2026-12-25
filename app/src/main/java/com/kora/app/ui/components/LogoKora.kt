package com.kora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kora.app.R

// logo_latido: los 16 cuadros del latido en una sola imagen de 4 columnas y 4 filas
private const val LOGO_FRAMES = 16
private const val LOGO_COLUMNS = 4
private const val LOGO_FRAME_MS = 120

/** Logo de Kora (corazón con latido) pintado del color elegido. */
@Composable
fun LogoHeart(
    color: Color,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (animated) {
        val frames = artImage(R.drawable.logo_latido)
        val frame by rememberInfiniteTransition(label = "logo").animateValue(
            initialValue = 0,
            targetValue = LOGO_FRAMES,
            typeConverter = Int.VectorConverter,
            animationSpec = infiniteRepeatable(tween(LOGO_FRAMES * LOGO_FRAME_MS, easing = LinearEasing)),
            label = "latido",
        )
        Canvas(modifier, contentDescription = "Logo de Kora") {
            val side = frames.width / LOGO_COLUMNS
            val shown = frame.coerceAtMost(LOGO_FRAMES - 1)
            drawImage(
                image = frames,
                srcOffset = IntOffset(shown % LOGO_COLUMNS * side, shown / LOGO_COLUMNS * side),
                srcSize = IntSize(side, side),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                colorFilter = ColorFilter.tint(color),
            )
        }
    } else {
        Image(
            painter = artPainter(R.drawable.logo_corazon),
            contentDescription = "Logo de Kora",
            colorFilter = ColorFilter.tint(color),
            modifier = modifier,
        )
    }
}
