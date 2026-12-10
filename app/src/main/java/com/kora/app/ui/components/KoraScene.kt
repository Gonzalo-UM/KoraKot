package com.kora.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kora.app.ui.theme.Bubble
import com.kora.app.ui.theme.Night
import kotlin.math.cos
import kotlin.math.sin

/** Fondo ilustrado "bosque mágico" (versión simplificada del SVG de la app web). */
@Composable
fun KoraBackground(modifier: Modifier = Modifier, animated: Boolean = true) {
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

    Box(modifier = modifier.fillMaxSize().background(Night)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1030), Color(0xFF28163C), Color(0xFF0F0919))
                )
            )

            // Resplandores de color
            drawGlow(Offset(w * 0.84f, h * 0.08f), w * 0.62f, Bubble.copy(alpha = 0.45f))
            drawGlow(Offset(w * 0.08f, h * 0.58f), w * 0.55f, Color(0xFF8B5CF6).copy(alpha = 0.35f))
            drawGlow(Offset(w * 0.55f, h * 1.05f), w * 0.70f, Color(0xFF22D3EE).copy(alpha = 0.18f))
            drawGlow(Offset(w * 0.50f, h * 0.98f), w * 0.50f, Color(0xFFFF8A3D).copy(alpha = 0.16f))

            // Trazos mágicos del fondo (curvas del SVG de Ionic)
            drawTrail(
                listOf(
                    Offset(-0.08f * w, 0.28f * h), Offset(0.08f * w, 0.10f * h),
                    Offset(0.19f * w, 0.44f * h), Offset(0.36f * w, 0.26f * h),
                    Offset(0.52f * w, 0.06f * h), Offset(0.66f * w, 0.26f * h),
                    Offset(0.82f * w, 0.20f * h),
                ),
                Color(0xFFD946EF), 34f, 0.10f,
            )
            drawTrail(
                listOf(
                    Offset(-0.06f * w, 0.72f * h), Offset(0.10f * w, 0.52f * h),
                    Offset(0.26f * w, 0.84f * h), Offset(0.43f * w, 0.67f * h),
                    Offset(0.62f * w, 0.47f * h), Offset(0.82f * w, 0.69f * h),
                ),
                Color(0xFFA855F7), 26f, 0.12f,
            )
            drawTrail(
                listOf(
                    Offset(-0.04f * w, 0.44f * h), Offset(0.08f * w, 0.34f * h),
                    Offset(0.20f * w, 0.52f * h), Offset(0.34f * w, 0.40f * h),
                    Offset(0.52f * w, 0.22f * h), Offset(0.68f * w, 0.42f * h),
                ),
                Color(0xFFF472B6), 12f, 0.16f,
            )

            // Pinos lejanos
            val pine = Color(0xFF150C23)
            drawPine(Offset(w * 0.05f, h * 0.95f), h * 0.28f, pine)
            drawPine(Offset(w * 0.32f, h * 0.97f), h * 0.20f, pine)
            drawPine(Offset(w * 0.70f, h * 0.96f), h * 0.24f, pine)
            drawPine(Offset(w * 0.90f, h * 0.98f), h * 0.18f, pine)

            // Estrellas de cuatro puntas
            val star = Color(0xFFF5D0FE)
            drawStar(Offset(w * 0.15f, h * 0.13f), 7f, star)
            drawStar(Offset(w * 0.36f, h * 0.07f), 5f, star.copy(alpha = 0.6f))
            drawStar(Offset(w * 0.82f, h * 0.12f), 8f, star)
            drawStar(Offset(w * 0.66f, h * 0.06f), 5f, star.copy(alpha = 0.55f))
            drawStar(Offset(w * 0.92f, h * 0.30f), 6f, star.copy(alpha = 0.6f))

            // Luciérnagas lejanas (puntitos)
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.55f), 2.6f, Offset(w * 0.29f, h * 0.56f))
            drawCircle(Color(0xFFF0ABFC).copy(alpha = 0.5f), 2.2f, Offset(w * 0.86f, h * 0.47f))
            drawCircle(Color(0xFF7DD3FC).copy(alpha = 0.45f), 2f, Offset(w * 0.67f, h * 0.62f))
            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.45f), 1.8f, Offset(w * 0.12f, h * 0.72f))

            // Hojas desenfocadas delante (esquinas inferiores) + pasto
            drawFrontLeaves(w, h)

            // Viñeta oscura
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0xFF06030C).copy(alpha = 0.55f)),
                    center = Offset(w / 2f, h * 0.45f),
                    radius = w * 0.85f,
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
                    .background(Color(0xFFFFD166).copy(alpha = pulse), CircleShape)
            )
        }
    }
}

private fun DrawScope.drawPine(base: Offset, height: Float, color: Color) {
    val halfWidth = height * 0.42f
    val path = Path().apply {
        moveTo(base.x - halfWidth, base.y)
        lineTo(base.x, base.y - height)
        lineTo(base.x + halfWidth, base.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 8) {
        val angle = (Math.PI * 2.0 * i / 8.0) - Math.PI / 2.0
        val r = if (i % 2 == 0) radius else radius * 0.28f
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color) {
    drawCircle(
        Brush.radialGradient(listOf(color, Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawTrail(points: List<Offset>, color: Color, width: Float, alpha: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size - 1 step 2) {
            val mid = points[i]
            val next = points[i + 1]
            quadraticTo(mid.x, mid.y, next.x, next.y)
        }
    }
    drawPath(
        path,
        color.copy(alpha = alpha),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = width, cap = StrokeCap.Round),
    )
    drawPath(
        path,
        color.copy(alpha = (alpha * 2.2f).coerceAtMost(0.45f)),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = width * 0.35f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawFrontLeaves(w: Float, h: Float) {
    val leaf = Color(0xFF143A25)

    val left = Path().apply {
        moveTo(-0.05f * w, h)
        cubicTo(0.03f * w, 0.84f * h, 0.08f * w, 0.72f * h, 0.14f * w, 0.64f * h)
        cubicTo(0.20f * w, 0.58f * h, 0.28f * w, 0.56f * h, 0.34f * w, 0.60f * h)
        cubicTo(0.30f * w, 0.64f * h, 0.27f * w, 0.68f * h, 0.26f * w, 0.73f * h)
        cubicTo(0.31f * w, 0.69f * h, 0.37f * w, 0.68f * h, 0.42f * w, 0.71f * h)
        cubicTo(0.38f * w, 0.76f * h, 0.34f * w, 0.82f * h, 0.31f * w, 0.88f * h)
        cubicTo(0.36f * w, 0.87f * h, 0.41f * w, 0.88f * h, 0.44f * w, 0.91f * h)
        cubicTo(0.34f * w, 0.95f * h, 0.20f * w, 0.98f * h, 0.08f * w, h)
        close()
    }
    drawPath(left, leaf.copy(alpha = 0.92f))

    val right = Path().apply {
        moveTo(1.02f * w, h)
        cubicTo(0.96f * w, 0.87f * h, 0.92f * w, 0.78f * h, 0.86f * w, 0.72f * h)
        cubicTo(0.80f * w, 0.66f * h, 0.72f * w, 0.65f * h, 0.66f * w, 0.68f * h)
        cubicTo(0.70f * w, 0.72f * h, 0.74f * w, 0.76f * h, 0.75f * w, 0.81f * h)
        cubicTo(0.70f * w, 0.79f * h, 0.64f * w, 0.80f * h, 0.60f * w, 0.83f * h)
        cubicTo(0.65f * w, 0.88f * h, 0.69f * w, 0.93f * h, 0.72f * w, 0.98f * h)
        cubicTo(0.80f * w, 0.98f * h, 0.92f * w, 1.0f * h, 1.02f * w, h)
        close()
    }
    drawPath(right, leaf.copy(alpha = 0.85f))

    val grass = Color(0xFF1F5A3A)
    for (i in 0..5) {
        val x = 0.02f * w + i * 0.045f * w
        val top = h - (0.06f + (i % 3) * 0.04f) * h
        drawLine(
            grass.copy(alpha = 0.8f),
            Offset(x, h),
            Offset(x + 0.02f * w, top),
            strokeWidth = 6f,
            cap = StrokeCap.Round,
        )
    }
}
