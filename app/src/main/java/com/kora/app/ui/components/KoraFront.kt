package com.kora.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Capa frontal (hojas/pasto/viñeta) que pasa por delante de la UI, como KoraSceneFront. */
@Composable
fun KoraFrontOverlay(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Hojas en las esquinas inferiores
            val leaf = Color(0xFF143A25)
            val left = Path().apply {
                moveTo(-0.04f * w, h)
                cubicTo(0.04f * w, 0.84f * h, 0.10f * w, 0.72f * h, 0.16f * w, 0.64f * h)
                cubicTo(0.22f * w, 0.58f * h, 0.30f * w, 0.56f * h, 0.36f * w, 0.60f * h)
                cubicTo(0.32f * w, 0.65f * h, 0.28f * w, 0.70f * h, 0.28f * w, 0.76f * h)
                cubicTo(0.34f * w, 0.72f * h, 0.40f * w, 0.72f * h, 0.45f * w, 0.76f * h)
                cubicTo(0.40f * w, 0.82f * h, 0.35f * w, 0.89f * h, 0.31f * w, 0.95f * h)
                cubicTo(0.36f * w, 0.94f * h, 0.42f * w, 0.95f * h, 0.46f * w, 0.98f * h)
                cubicTo(0.30f * w, 1.0f * h, 0.14f * w, 1.0f * h, 0.02f * w, h)
                close()
            }
            drawPath(left, leaf.copy(alpha = 0.8f))

            val right = Path().apply {
                moveTo(1.04f * w, h)
                cubicTo(0.96f * w, 0.86f * h, 0.90f * w, 0.76f * h, 0.82f * w, 0.70f * h)
                cubicTo(0.74f * w, 0.64f * h, 0.64f * w, 0.64f * h, 0.56f * w, 0.68f * h)
                cubicTo(0.62f * w, 0.73f * h, 0.67f * w, 0.78f * h, 0.68f * w, 0.84f * h)
                cubicTo(0.61f * w, 0.82f * h, 0.54f * w, 0.84f * h, 0.49f * w, 0.88f * h)
                cubicTo(0.56f * w, 0.93f * h, 0.62f * w, 0.98f * h, 0.68f * w, 1.02f * h)
                cubicTo(0.78f * w, 1.0f * h, 0.92f * w, 1.0f * h, 1.04f * w, h)
                close()
            }
            drawPath(right, leaf.copy(alpha = 0.7f))

            // Pasto
            val grass = Color(0xFF1F5A3A)
            for (i in 0..6) {
                val x = 0.03f * w + i * 0.05f * w
                val top = h - (0.05f + (i % 3) * 0.04f) * h
                drawLine(grass.copy(alpha = 0.7f), Offset(x, h), Offset(x + 0.02f * w, top), strokeWidth = 6f, cap = StrokeCap.Round)
            }

            // Viñeta
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xFF06030C).copy(alpha = 0.5f)),
                    center = Offset(w / 2f, h * 0.45f),
                    radius = w * 0.85f,
                )
            )
        }
    }
}

/** Fauna interactiva: luciérnagas, hormigas y una mariposa (toca para que reaccionen). */
@Composable
fun KoraCritters(modifier: Modifier = Modifier, animated: Boolean = true) {
    Box(modifier.fillMaxSize()) {
        Firefly(30.dp, 430.dp, 7.dp, animated)
        Firefly(285.dp, 360.dp, 6.dp, animated)
        Firefly(130.dp, 580.dp, 5.dp, animated)
        Ant(24.dp, 700.dp, direction = 1, animated = animated)
        Ant(180.dp, 730.dp, direction = -1, animated = animated)
        if (animated) Butterfly()
    }
}

@Composable
private fun Firefly(startX: Dp, startY: Dp, size: Dp, animated: Boolean) {
    if (!animated) {
        Box(
            Modifier
                .offset(x = startX, y = startY)
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFFFFD166).copy(alpha = 0.7f))
        )
        return
    }

    val flash = remember { Animatable(0f) }
    var burst by remember { mutableIntStateOf(0) }
    val drift = rememberInfiniteTransition(label = "firefly")
    val dx by drift.animateFloat(-10f, 10f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "dx")
    val dy by drift.animateFloat(-6f, 6f, infiniteRepeatable(tween(3200), RepeatMode.Reverse), label = "dy")
    val glow by drift.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "glow")

    LaunchedEffect(burst) {
        if (burst > 0) {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(900))
        }
    }

    val alpha = (glow * 0.85f + flash.value).coerceAtMost(1f)
    Box(
        Modifier
            .offset(x = startX, y = startY)
            .offset(x = dx.dp, y = dy.dp)
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFFFD166).copy(alpha = alpha))
            .clickable { burst++ }
    )
}

@Composable
private fun Ant(startX: Dp, baseY: Dp, direction: Int, animated: Boolean) {
    if (!animated) {
        Box(Modifier.offset(x = startX, y = baseY).size(12.dp)) { AntBody() }
        return
    }

    var reverse by remember { mutableStateOf(false) }
    val walk = rememberInfiniteTransition(label = "ant")
    val dx by walk.animateFloat(-36f, 36f, infiniteRepeatable(tween(7000), RepeatMode.Reverse), label = "x")
    val dir = if (reverse) -direction else direction
    val x = startX + (dx * dir).dp

    Box(
        Modifier
            .offset(x = x, y = baseY)
            .size(12.dp)
            .graphicsLayer { rotationY = if (dir < 0) 180f else 0f }
            .clickable { reverse = !reverse }
    ) {
        AntBody()
    }
}

@Composable
private fun AntBody() {
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFF150C23), radius = 3.5f, center = c)
        drawLine(Color(0xFF150C23), c, Offset(size.width * 0.08f, size.height * 0.2f), 1.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF150C23), c, Offset(size.width * 0.92f, size.height * 0.2f), 1.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF150C23), c, Offset(size.width * 0.08f, size.height * 0.8f), 1.4f, cap = StrokeCap.Round)
        drawLine(Color(0xFF150C23), c, Offset(size.width * 0.92f, size.height * 0.8f), 1.4f, cap = StrokeCap.Round)
    }
}

@Composable
private fun Butterfly() {
    val flight = rememberInfiniteTransition(label = "butterfly")
    val x by flight.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "x",
    )
    val flap by flight.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(180, easing = LinearEasing), RepeatMode.Reverse),
        label = "flap",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val offsetX = x * widthPx - with(density) { 17.dp.toPx() }
        val offsetY = with(density) { maxHeight.toPx() * 0.30f }
        Canvas(
            Modifier
                .size(34.dp, 26.dp)
                .graphicsLayer {
                    translationX = offsetX
                    translationY = offsetY
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val body = Color(0xFF3B2B58)
            val upper = Color(0xFFFFB35C)
            val lower = Color(0xFFFFD8A8)
            val spot = Color(0xFFFFF3D6)

            // Alas: dos superiores grandes y dos inferiores más pequeñas (se pliegan al aletear)
            val wingW = w * 0.46f * flap
            val upperH = h * 0.52f
            val lowerW = wingW * 0.78f
            val lowerH = h * 0.40f
            val upperTop = h * 0.05f
            val lowerTop = h * 0.52f

            drawOval(upper, topLeft = Offset(cx - wingW, upperTop), size = Size(wingW, upperH))
            drawOval(upper, topLeft = Offset(cx, upperTop), size = Size(wingW, upperH))
            drawOval(lower, topLeft = Offset(cx - lowerW, lowerTop), size = Size(lowerW, lowerH))
            drawOval(lower, topLeft = Offset(cx, lowerTop), size = Size(lowerW, lowerH))

            drawCircle(spot, radius = h * 0.08f, center = Offset(cx - wingW * 0.55f, upperTop + upperH * 0.38f))
            drawCircle(spot, radius = h * 0.08f, center = Offset(cx + wingW * 0.55f, upperTop + upperH * 0.38f))

            // Cuerpo
            drawRoundRect(
                color = body,
                topLeft = Offset(cx - w * 0.032f, h * 0.19f),
                size = Size(w * 0.064f, h * 0.70f),
                cornerRadius = CornerRadius(w * 0.032f),
            )
            drawCircle(body, radius = w * 0.05f, center = Offset(cx, h * 0.19f))

            // Antenas
            val stroke = w * 0.045f
            drawPath(
                Path().apply {
                    moveTo(cx, h * 0.17f)
                    quadraticTo(cx - w * 0.14f, h * 0.09f, cx - w * 0.24f, h * 0.04f)
                },
                color = body,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawPath(
                Path().apply {
                    moveTo(cx, h * 0.17f)
                    quadraticTo(cx + w * 0.14f, h * 0.09f, cx + w * 0.24f, h * 0.04f)
                },
                color = body,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawCircle(body, radius = w * 0.035f, center = Offset(cx - w * 0.24f, h * 0.04f))
            drawCircle(body, radius = w * 0.035f, center = Offset(cx + w * 0.24f, h * 0.04f))
        }
    }
}

@Composable
fun PuduCritter(modifier: Modifier = Modifier, animated: Boolean = true) {
    val flee = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier
            .offset(x = flee.value.dp)
            .clickable {
                if (animated) {
                    scope.launch {
                        flee.animateTo(-190f, tween(420))
                        flee.animateTo(0f, tween(800))
                    }
                }
            }
    ) {
        PuduArt(96.dp)
    }
}

@Composable
fun OwlCritter(modifier: Modifier = Modifier, animated: Boolean = true) {
    val flee = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier
            .offset(x = flee.value.dp)
            .clickable {
                if (animated) {
                    scope.launch {
                        flee.animateTo(90f, tween(420))
                        flee.animateTo(0f, tween(800))
                    }
                }
            }
    ) {
        OwlArt(64.dp)
    }
}

@Composable
private fun PuduArt(size: Dp) {
    Canvas(Modifier.size(size, size * (74f / 96f))) {
        val s = this.size.width / 96f
        val leg = Color(0xFF5B3420)
        drawLine(leg, Offset(22 * s, 58 * s), Offset(20 * s, 70 * s), 5 * s, cap = StrokeCap.Round)
        drawLine(leg, Offset(34 * s, 60 * s), Offset(33 * s, 71 * s), 5 * s, cap = StrokeCap.Round)
        drawLine(leg, Offset(58 * s, 60 * s), Offset(59 * s, 71 * s), 5 * s, cap = StrokeCap.Round)
        drawLine(leg, Offset(70 * s, 58 * s), Offset(74 * s, 69 * s), 5 * s, cap = StrokeCap.Round)

        drawOval(Color(0xFF9A6238), Offset((44 - 26) * s, (47 - 16) * s), Size(52 * s, 32 * s))
        drawOval(Color(0xFFE6C9A4), Offset((42 - 14) * s, (52 - 8) * s), Size(28 * s, 16 * s))
        drawCircle(Color(0xFFF2E6D6), 5 * s, Offset(18 * s, 42 * s))

        val head = Path().apply {
            moveTo(58 * s, 38 * s)
            cubicTo(58 * s, 26 * s, 64 * s, 20 * s, 72 * s, 20 * s)
            cubicTo(82 * s, 20 * s, 88 * s, 28 * s, 87 * s, 38 * s)
            cubicTo(86 * s, 48 * s, 78 * s, 52 * s, 70 * s, 50 * s)
            cubicTo(62 * s, 48 * s, 58 * s, 44 * s, 58 * s, 38 * s)
            close()
        }
        drawPath(head, Color(0xFFA9704C))

        rotate(-28f, pivot = Offset(62 * s, 21 * s)) {
            drawOval(Color(0xFF8A5636), Offset((62 - 4) * s, (21 - 8) * s), Size(8 * s, 16 * s))
        }
        rotate(26f, pivot = Offset(85 * s, 21 * s)) {
            drawOval(Color(0xFF8A5636), Offset((85 - 4) * s, (21 - 8) * s), Size(8 * s, 16 * s))
        }

        drawLine(Color(0xFFE6D2B8), Offset(66 * s, 16 * s), Offset(64 * s, 9 * s), 2.6f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFFE6D2B8), Offset(81 * s, 16 * s), Offset(83 * s, 9 * s), 2.6f * s, cap = StrokeCap.Round)

        drawOval(Color(0xFFE6C9A4), Offset((83 - 7) * s, (40 - 6) * s), Size(14 * s, 12 * s))
        drawCircle(Color(0xFF2A1A1F), 3.4f * s, Offset(70 * s, 33 * s))
        drawCircle(Color.White, 1.1f * s, Offset(71.2f * s, 31.8f * s))
        drawCircle(Color(0xFF2A1A1F), 3f * s, Offset(81 * s, 32 * s))
        drawCircle(Color.White, 1f * s, Offset(82 * s, 30.9f * s))
        drawOval(Color(0xFFFF9A8B).copy(alpha = 0.5f), Offset((73 - 4) * s, (42 - 2.2f) * s), Size(8 * s, 4.4f * s))
        drawCircle(Color(0xFFE9CFA8).copy(alpha = 0.55f), 2f * s, Offset(34 * s, 42 * s))
        drawCircle(Color(0xFFE9CFA8).copy(alpha = 0.5f), 1.6f * s, Offset(42 * s, 38 * s))
        drawCircle(Color(0xFFE9CFA8).copy(alpha = 0.45f), 1.4f * s, Offset(48 * s, 44 * s))
    }
}

@Composable
private fun OwlArt(size: Dp) {
    Canvas(Modifier.size(size, size * (86f / 72f))) {
        val s = this.size.width / 72f
        val dark = Color(0xFF5A3B78)
        drawLine(dark, Offset(17 * s, 8 * s), Offset(28 * s, 24 * s), 7 * s, cap = StrokeCap.Round)
        drawLine(dark, Offset(55 * s, 8 * s), Offset(44 * s, 24 * s), 7 * s, cap = StrokeCap.Round)

        drawOval(Color(0xFF6D4A8F), Offset((36 - 26) * s, (50 - 30) * s), Size(52 * s, 60 * s))
        drawOval(Color(0xFFA887C6), Offset((36 - 16) * s, (58 - 20) * s), Size(32 * s, 40 * s))

        val leftWing = Path().apply {
            moveTo(12 * s, 38 * s)
            cubicTo(4 * s, 50 * s, 6 * s, 64 * s, 16 * s, 70 * s)
        }
        drawPath(leftWing, dark, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8 * s, cap = StrokeCap.Round))
        val rightWing = Path().apply {
            moveTo(60 * s, 38 * s)
            cubicTo(68 * s, 50 * s, 66 * s, 64 * s, 56 * s, 70 * s)
        }
        drawPath(rightWing, dark, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8 * s, cap = StrokeCap.Round))

        drawCircle(Color(0xFFF4E6C8), 10.5f * s, Offset(26 * s, 37 * s))
        drawCircle(Color(0xFFF4E6C8), 10.5f * s, Offset(46 * s, 37 * s))
        drawCircle(Color(0xFF2A1B3D), 5.2f * s, Offset(26 * s, 37 * s))
        drawCircle(Color(0xFF2A1B3D), 5.2f * s, Offset(46 * s, 37 * s))
        drawCircle(Color.White, 1.7f * s, Offset(27.6f * s, 35.4f * s))
        drawCircle(Color.White, 1.7f * s, Offset(47.6f * s, 35.4f * s))

        val beak = Path().apply {
            moveTo(36 * s, 43 * s)
            lineTo(31 * s, 50 * s)
            lineTo(41 * s, 50 * s)
            close()
        }
        drawPath(beak, Color(0xFFFFB347))

        drawLine(Color(0xFFF0B35A), Offset(26 * s, 74 * s), Offset(22 * s, 81 * s), 3.4f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFFF0B35A), Offset(46 * s, 74 * s), Offset(50 * s, 81 * s), 3.4f * s, cap = StrokeCap.Round)
    }
}
