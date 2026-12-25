package com.kora.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kora.app.ui.theme.AnimalArt
import com.kora.app.ui.theme.FlyerArt
import com.kora.app.ui.theme.PerchedPair
import com.kora.app.ui.theme.WalkerArt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/*
 * Animales de los temas (sus dibujos están en KoraThemes): la pareja posada en la rama del título,
 * el que pasea por el suelo, el que cruza la pantalla y las burbujas de los temas submarinos.
 */

/**
 * Pareja de animales posados en la rama del título (adulto + cría). Se mecen; al tocarlos o al
 * hacer scroll saltan: con [PerchedPair.spin] dan una vuelta completa (caballitos), sin él un saltito.
 */
@Composable
fun PerchPairCritter(
    pair: PerchedPair,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    trigger: Int = 0,
) {
    var taps by remember { mutableIntStateOf(0) }
    val swim = remember { Animatable(0f) }
    val swimBaby = remember { Animatable(0f) }
    LaunchedEffect(taps + trigger) {
        if (animated && taps + trigger > 0) {
            launch { swim.snapTo(0f); swim.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
            delay(180)
            swimBaby.snapTo(0f)
            swimBaby.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
        }
    }
    var sway = 0f
    if (animated) {
        val t = rememberInfiniteTransition(label = "seahorse")
        sway = t.animateFloat(-1f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway").value
    }

    Row(
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { taps++ },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PerchedAnimal(pair.big, pair.bigHeight, swim.value, sway, pair.spin)
        PerchedAnimal(pair.baby, pair.babyHeight, swimBaby.value, -sway, pair.spin)
    }
}

@Composable
private fun PerchedAnimal(animal: AnimalArt, height: Dp, swim: Float, sway: Float, spin: Boolean) {
    // Nado: sube haciendo un arco, da una vuelta y vuelve a posarse
    val arc = sin(swim * PI).toFloat()
    Image(
        painter = artPainter(animal.drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .height(height)
            .aspectRatio(animal.aspect)
            .graphicsLayer {
                if (spin) {
                    translationY = (-58f * arc + 2.5f * sway) * density
                    translationX = 16f * sin(swim * 2 * PI).toFloat() * density
                    rotationZ = 360f * swim + 4f * sway
                    transformOrigin = TransformOrigin(0.5f, 0.6f)
                } else {
                    // Saltito con estirón y un leve giro de cabeza, como las lechuzas al asustarse
                    val hops = kotlin.math.abs(sin(swim * 2 * PI).toFloat())
                    translationY = -22f * hops * density
                    scaleY = 1f + 0.08f * hops
                    rotationZ = 10f * sin(swim * 4 * PI).toFloat() + 2f * sway
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
            },
    )
}

/**
 * Animal que pasea de un lado a otro por el suelo; al tocarlo sale corriendo y vuelve.
 * Se da vuelta al cambiar de dirección, salvo los que caminan de lado ([WalkerArt.facesLeft] = null).
 */
@Composable
fun WalkerCritter(walker: WalkerArt, modifier: Modifier = Modifier, animated: Boolean = true) {
    val facesLeft = walker.facesLeft
    var goingLeft by remember { androidx.compose.runtime.mutableStateOf(true) }
    val walk = remember { Animatable(0f) }
    val scuttle = remember { Animatable(0f) }
    val flee = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    suspend fun steps(count: Int, ms: Int) {
        repeat(count) {
            scuttle.animateTo(1f, tween(ms / 2))
            scuttle.animateTo(-1f, tween(ms / 2))
        }
        scuttle.animateTo(0f, tween(ms / 2))
    }

    if (animated) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(1800)
                goingLeft = true
                launch { walk.animateTo(-60f, tween(2200, easing = LinearEasing)) }
                steps(9, 240)
                delay(1500)
                goingLeft = false
                launch { walk.animateTo(0f, tween(2200, easing = LinearEasing)) }
                steps(9, 240)
            }
        }
    }

    Image(
        painter = artPainter(walker.animal.drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .offset(x = (walk.value + flee.value).dp)
            .width(walker.width)
            .aspectRatio(walker.animal.aspect)
            .graphicsLayer {
                if (facesLeft != null) scaleX = if (goingLeft == facesLeft) 1f else -1f
                rotationZ = (if (facesLeft == null) 5f else 2.5f) * scuttle.value
                translationY = -2f * kotlin.math.abs(scuttle.value) * density
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (animated) scope.launch {
                    goingLeft = false
                    launch { steps(6, 120) }
                    flee.animateTo(140f, tween(500))
                    flee.animateTo(0f, tween(900))
                }
            },
    )
}

/** Animal que cruza la pantalla de izquierda a derecha (pez nadando o ave aleteando). */
@Composable
fun Flyer(flyer: FlyerArt) {
    val swim = rememberInfiniteTransition(label = "fish")
    val x by swim.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "x")
    val bob by swim.animateFloat(-12f, 12f, infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val wiggle by swim.animateFloat(-6f, 6f, infiniteRepeatable(tween(260, easing = LinearEasing), RepeatMode.Reverse), label = "wiggle")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fishW = flyer.width
        val widthPx = with(density) { (maxWidth + fishW * 2).toPx() }
        val offsetX = x * widthPx - with(density) { fishW.toPx() }
        val offsetY = with(density) { maxHeight.toPx() * flyer.y + bob.dp.toPx() }
        Image(
            painter = artPainter(flyer.animal.drawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(fishW)
                .aspectRatio(flyer.animal.aspect)
                .graphicsLayer {
                    translationX = offsetX
                    translationY = offsetY
                    if (flyer.flap) {
                        // Aleteo: las alas se pliegan escalando el alto
                        scaleY = 0.55f + 0.45f * ((wiggle + 6f) / 12f)
                    } else {
                        rotationZ = wiggle * 0.5f
                        scaleX = 1f + wiggle / 200f
                    }
                },
        )
    }
}

/** Burbujas que suben desde el fondo (en lugar de las luciérnagas del bosque). */
@Composable
fun OceanBubbles(modifier: Modifier = Modifier, animated: Boolean = true) {
    // (x 0..1, tamaño dp, duración ms, desfase 0..1)
    val bubbles = remember {
        listOf(
            Triple(0.10f, 10f, 9000) to 0.0f,
            Triple(0.24f, 6f, 7000) to 0.5f,
            Triple(0.42f, 8f, 11000) to 0.2f,
            Triple(0.63f, 12f, 10000) to 0.7f,
            Triple(0.78f, 7f, 8000) to 0.35f,
            Triple(0.90f, 9f, 12000) to 0.85f,
        )
    }
    val t = if (animated) {
        rememberInfiniteTransition(label = "bubbles")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "t").value
    } else 0.5f

    Canvas(modifier.fillMaxSize()) {
        bubbles.forEach { (spec, phase) ->
            val (fx, sizeDp, ms) = spec
            val loops = 60000f / ms
            val p = ((t * loops + phase) % 1f)
            val r = sizeDp * density / 2f
            val y = size.height * (1.05f - p * 1.15f)
            val x = size.width * fx + sin((p * 6f + phase * 3f) * PI).toFloat() * 10f * density
            val alpha = (if (p < 0.1f) p / 0.1f else if (p > 0.85f) (1f - p) / 0.15f else 1f) * 0.8f
            drawCircle(Color(0xFFBFF6FF).copy(alpha = 0.18f * alpha), r, Offset(x, y))
            drawCircle(Color(0xFFF4F0E6).copy(alpha = alpha), r, Offset(x, y), style = Stroke(width = 1.6f * density))
            drawCircle(Color.White.copy(alpha = alpha), r * 0.28f, Offset(x - r * 0.35f, y - r * 0.35f))
        }
    }
}
