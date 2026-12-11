package com.kora.app.ui.components

import com.kora.app.ui.theme.SceneOption
import com.kora.app.ui.theme.KoraThemes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kora.app.R
import com.kora.app.ui.theme.Night

private val SKY_STARS = listOf(
    // x, y (fracción de pantalla), ancho en dp, destello (true) o estrella
    SkyStar(0.80f, 0.27f, 34f, false),
    SkyStar(0.10f, 0.36f, 30f, true),
    SkyStar(0.60f, 0.07f, 22f, true),
    SkyStar(0.28f, 0.17f, 20f, false),
    SkyStar(0.90f, 0.52f, 20f, true),
)

private data class SkyStar(val x: Float, val y: Float, val width: Float, val sparkle: Boolean)

@Composable
private fun SkyStars(animated: Boolean) {
    val twinkle: Float = if (animated) {
        rememberInfiniteTransition(label = "sky-stars").animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
            label = "twinkle",
        ).value
    } else {
        0.85f
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        SKY_STARS.forEachIndexed { i, star ->
            val option = if (star.sparkle) KoraDecor.sparkle else KoraDecor.star
            Image(
                painter = painterResource(option.blurred),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = maxWidth * star.x - star.width.dp / 2, y = maxHeight * star.y)
                    .width(star.width.dp)
                    .aspectRatio(option.aspect)
                    // Cada estrella titila con un desfase distinto
                    .graphicsLayer { alpha = if (i % 2 == 0) twinkle else 1.55f - twinkle },
            )
        }
    }
}

/** Escenas del tema en uso, elegibles en Configuración. */
val FOREST_SCENES: List<SceneOption> get() = KoraThemes.current.scenes

/** Fondo ilustrado del bosque; [scene] elige la escena de FOREST_SCENES. */
@Composable
fun KoraBackground(modifier: Modifier = Modifier, animated: Boolean = true, scene: Int = 3) {
    val pulse: Float = if (animated) {
        val transition = rememberInfiniteTransition(label = "kora-fireflies")
        transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
            label = "firefly-pulse",
        ).value
    } else {
        0.7f
    }

    val theme = KoraThemes.current
    Box(modifier = modifier.fillMaxSize().background(Night)) {
        // Fondo por capas generado con Figma AI (frames 37:2 y 37:3, estilo de los animales),
        // difuminado de origen para que no compita con las tarjetas.
        // Capa 1: cielo azul noche con luna y estrellas
        if (theme.sky != null) Image(
            painter = painterResource(theme.sky),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize(),
        )
        // Estrellas sticker difuminadas: quedan detrás, como parte del cielo
        if (theme.skyStars) SkyStars(animated)
        // Capa 2: colinas (desde la segunda colina hacia atrás van difuminadas; el prado queda nítido)
        Image(
            painter = painterResource(FOREST_SCENES[scene.coerceIn(0, FOREST_SCENES.lastIndex)].image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize(),
        )
        // Capa 3: raíces del gran árbol (su rama pasa por el título del Inicio), frame 44:3
        if (theme.starsOverScene) SkyStars(animated)
        if (theme.roots != null) Image(
            painter = painterResource(theme.roots),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-12).dp, y = (-52).dp)
                .width(230.dp)
                .aspectRatio(800f / 461f),
        )
        // Viñeta suave para que el texto se lea bien sobre el cielo
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xFF06030C).copy(alpha = 0.40f)),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = size.width * 0.9f,
                )
            )
        }

        // Luciérnagas flotando
        val fireflies = listOf(
            0.30f to 0.55f,
            0.72f to 0.46f,
            0.60f to 0.62f,
            0.86f to 0.70f,
            0.15f to 0.72f,
        )
        fireflies.forEach { (fx, fy) ->
            Box(
                Modifier
                    .offset(x = (fx * 360).dp, y = (fy * 780).dp)
                    .size(6.dp)
                    .background(theme.glow.copy(alpha = pulse), CircleShape)
            )
        }
    }
}
