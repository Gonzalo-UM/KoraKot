package com.kora.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.kora.app.R

/**
 * Logo de Kora (corazón con latido) pintado del color elegido.
 *
 * El GIF animado se colorea con un `SrcIn` sobre una capa offscreen porque el
 * `colorFilter` de Coil pinta el cuadro completo cuando la imagen es animada.
 */
@Composable
fun LogoHeart(
    color: Color,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (animated) {
        Box(
            modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(color = color, blendMode = BlendMode.SrcIn)
                }
        ) {
            AsyncImage(
                model = R.drawable.animation_loop,
                contentDescription = "Logo de Kora",
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Image(
            painter = painterResource(R.drawable.logo_heart),
            contentDescription = "Logo de Kora",
            colorFilter = ColorFilter.tint(color),
            modifier = modifier,
        )
    }
}
