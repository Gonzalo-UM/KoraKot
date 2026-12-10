package com.kora.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kora.app.R
import com.kora.app.data.AppSettings
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.CategoryBadge
import com.kora.app.ui.components.LogoHeart
import com.kora.app.ui.components.OwlCritter
import com.kora.app.ui.components.PuduCritter
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.components.SpeakerDot
import com.kora.app.ui.components.ToyButton
import com.kora.app.ui.components.resolveLogoColor
import com.kora.app.ui.theme.CardBody
import kotlin.math.min
import com.kora.app.ui.theme.CardInk
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Orange

@Composable
fun HomeScreen(
    onStart: () -> Unit,
    onCreate: () -> Unit,
    onMenu: () -> Unit,
    settings: AppSettings,
) {
    val name = settings.userName.trim()
    val logoColor = resolveLogoColor(settings.logoColor, Grape)

    ScreenScaffold(title = "🏠 Inicio", onMenu = onMenu) {
        Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Chip de saludo
            Row(
                Modifier
                    .background(Color(0x14FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).background(Orange, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(
                    "¡Hola${if (name.isNotEmpty()) ", $name" else ""}! 👋",
                    color = Ink,
                    fontFamily = FredokaOne,
                    fontSize = 14.sp,
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "KORA",
                    color = Color.White,
                    fontFamily = FredokaOne,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 56.sp,
                    letterSpacing = (-1).sp,
                    style = TextStyle(
                        shadow = Shadow(color = Grape.copy(alpha = 0.45f), offset = Offset(0f, 10f), blurRadius = 35f)
                    ),
                )
                Spacer(Modifier.width(10.dp))
                OwlCritter(Modifier.size(44.dp), animated = settings.animationsEnabled)
            }
            Text(
                "Juega, escucha y aprende palabras",
                color = Ink.copy(alpha = 0.8f),
                fontFamily = FredokaOne,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                "Un bosque mágico lleno de palabras. Toca una tarjeta y escúchala en voz alta. 🎧",
                color = Ink.copy(alpha = 0.6f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )

            Spacer(Modifier.height(24.dp))
            ToyButton(text = "🎈 ¡A jugar!", onClick = onStart, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            ToyButton(
                text = "✨ Crear tarjeta",
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color(0xFF2A1B3D),
                shadowColor = Color(0x66000000),
                contentColor = Ink,
            )

            Spacer(Modifier.height(28.dp))

            // Mascota sobre un tronco con setitas y estrellas (como el escenario de Ionic)
            StumpStage(animated = settings.animationsEnabled, logoColor = logoColor)

            Spacer(Modifier.height(20.dp))

            // Tarjeta de muestra
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0x14FFFFFF), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Text(
                    "PRUEBA UNA TARJETA",
                    color = Ink.copy(alpha = 0.45f),
                    fontFamily = FredokaOne,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                )
                Spacer(Modifier.height(8.dp))
                DemoCard()
                Text(
                    "Toca la tarjeta para escuchar la palabra 🔊",
                    color = Ink.copy(alpha = 0.6f),
                    fontFamily = FredokaOne,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
            PuduCritter(
                Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp),
                animated = settings.animationsEnabled,
            )
        }
    }
}

@Composable
private fun StumpStage(animated: Boolean, logoColor: Color) {
    val bob: Dp = if (animated) {
        val transition = rememberInfiniteTransition(label = "stage")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -7f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bob",
        ).value.dp
    } else {
        0.dp
    }

    BoxWithConstraints(Modifier.fillMaxWidth().height(250.dp)) {
        Canvas(Modifier.fillMaxSize()) { drawStumpStage() }

        val mascot = 128.dp
        Box(
            Modifier
                .offset(x = maxWidth * 0.45f - mascot / 2, y = maxHeight * 0.62f - mascot + bob)
                .size(mascot)
                .background(Color.White.copy(alpha = 0.05f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (animated) {
                LogoHeart(
                    color = logoColor,
                    animated = true,
                    modifier = Modifier.size(mascot * 0.9f),
                )
            } else {
                LogoHeart(
                    color = logoColor,
                    animated = false,
                    modifier = Modifier.size(mascot * 0.72f),
                )
            }
        }

        Text("⭐", fontSize = 18.sp, modifier = Modifier.align(Alignment.TopEnd).padding(end = 30.dp, top = 6.dp))
        Text("✨", fontSize = 15.sp, modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 26.dp))
    }
}

/** Escenario del tronco, calcado del SVG `KoraStumpStage` de la app web. */
private fun DrawScope.drawStumpStage() {
    val vw = 360f
    val vh = 320f
    val s = min(size.width / vw, size.height / vh)
    val ox = (size.width - vw * s) / 2f
    val oy = (size.height - vh * s) / 2f

    fun pt(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun oval(x: Float, y: Float, rx: Float, ry: Float): Pair<Offset, Size> =
        Offset(ox + (x - rx) * s, oy + (y - ry) * s) to Size(2f * rx * s, 2f * ry * s)

    val matrix = Matrix().apply {
        translate(ox, oy)
        scale(s, s)
    }
    fun vpath(block: Path.() -> Unit): Path = Path().apply(block).apply { transform(matrix) }

    // Halo morado detrás de la mascota
    val (glowTopLeft, glowSize) = oval(180f, 168f, 152f, 132f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x80A855F7), Color(0x00A855F7)),
            center = pt(180f, 168f),
            radius = 152f * s,
        ),
        topLeft = glowTopLeft,
        size = glowSize,
    )

    // Sombra del suelo
    val (shadowTopLeft, shadowSize) = oval(180f, 294f, 138f, 20f)
    drawOval(Color(0xE608110C), topLeft = shadowTopLeft, size = shadowSize)

    // Tronco
    val trunk = vpath {
        moveTo(118f, 252f)
        cubicTo(114f, 222f, 118f, 202f, 124f, 188f)
        lineTo(236f, 188f)
        cubicTo(242f, 204f, 246f, 224f, 244f, 252f)
        cubicTo(230f, 264f, 132f, 264f, 118f, 252f)
        close()
    }
    drawPath(
        trunk,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF6B4632), Color(0xFF3A2317)),
            start = pt(180f, 188f),
            end = pt(180f, 264f),
        ),
    )
    val (topTl, topSize) = oval(180f, 186f, 60f, 16f)
    drawOval(Color(0xFF8A5A3D), topLeft = topTl, size = topSize)
    val (ring1Tl, ring1Size) = oval(180f, 186f, 46f, 11f)
    drawOval(Color(0xFFA06B48), topLeft = ring1Tl, size = ring1Size, style = Stroke(width = 3f * s))
    val (ring2Tl, ring2Size) = oval(180f, 186f, 27f, 6f)
    drawOval(Color(0xFFA06B48), topLeft = ring2Tl, size = ring2Size, style = Stroke(width = 2.5f * s))
    drawPath(
        vpath {
            moveTo(136f, 208f)
            cubicTo(150f, 214f, 160f, 216f, 174f, 216f)
        },
        color = Color(0xFF5A3927),
        style = Stroke(width = 3f * s, cap = StrokeCap.Round),
    )
    drawPath(
        vpath {
            moveTo(208f, 222f)
            cubicTo(218f, 226f, 226f, 228f, 234f, 229f)
        },
        color = Color(0xFF5A3927),
        style = Stroke(width = 3f * s, cap = StrokeCap.Round),
    )

    // Musgo
    val moss = Color(0xFF1F6F45)
    drawPath(
        vpath {
            moveTo(120f, 196f)
            cubicTo(132f, 188f, 146f, 191f, 150f, 200f)
            cubicTo(142f, 208f, 128f, 207f, 120f, 202f)
            close()
        },
        color = moss,
    )
    drawPath(
        vpath {
            moveTo(226f, 206f)
            cubicTo(238f, 198f, 248f, 202f, 246f, 212f)
            cubicTo(238f, 216f, 230f, 214f, 226f, 210f)
            close()
        },
        color = moss,
    )

    // Setita izquierda
    drawPath(
        vpath {
            moveTo(96f, 284f)
            cubicTo(94f, 270f, 98f, 260f, 104f, 254f)
        },
        color = Color(0xFFE8DCC8),
        style = Stroke(width = 7f * s, cap = StrokeCap.Round),
    )
    drawPath(
        vpath {
            moveTo(74f, 258f)
            cubicTo(80f, 238f, 128f, 238f, 134f, 258f)
            cubicTo(120f, 266f, 88f, 266f, 74f, 258f)
            close()
        },
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFF9A52), Color(0xFFD95A17)),
            start = pt(74f, 238f),
            end = pt(134f, 266f),
        ),
    )
    drawCircle(Color(0xFFFFE9D6), radius = 3f * s, center = pt(96f, 250f))
    drawCircle(Color(0xFFFFE9D6), radius = 2.4f * s, center = pt(113f, 253f))

    // Setita derecha (translate(252 272) scale(0.8) en el SVG original)
    drawPath(
        vpath {
            moveTo(252f, 291.2f)
            cubicTo(250.4f, 283.2f, 253.6f, 276.8f, 258.4f, 272f)
        },
        color = Color(0xFFE8DCC8),
        style = Stroke(width = 5.6f * s, cap = StrokeCap.Round),
    )
    drawPath(
        vpath {
            moveTo(239.2f, 275.2f)
            cubicTo(244f, 262.4f, 279.2f, 262.4f, 284f, 275.2f)
            cubicTo(274.4f, 281.6f, 248.8f, 281.6f, 239.2f, 275.2f)
            close()
        },
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFF9A52), Color(0xFFD95A17)),
            start = pt(239f, 262f),
            end = pt(284f, 282f),
        ),
    )
    drawCircle(Color(0xFFFFE9D6), radius = 2.4f * s, center = pt(255.2f, 270.4f))

    // Pasto
    val grass = Color(0xFF1D5C3C)
    fun grassStroke(x1: Float, y1: Float, cx1: Float, cy1: Float, cx2: Float, cy2: Float, x2: Float, y2: Float) {
        drawPath(
            vpath {
                moveTo(x1, y1)
                cubicTo(cx1, cy1, cx2, cy2, x2, y2)
            },
            color = grass,
            style = Stroke(width = 5f * s, cap = StrokeCap.Round),
        )
    }
    grassStroke(60f, 292f, 66f, 278f, 70f, 268f, 78f, 258f)
    grassStroke(286f, 292f, 280f, 276f, 276f, 266f, 268f, 256f)
    grassStroke(150f, 296f, 152f, 288f, 154f, 280f, 160f, 274f)

    // Luciérnagas
    drawCircle(Color(0xCCFFD166), radius = 7f * s, center = pt(74f, 148f))
    drawCircle(Color(0xB3FFD166), radius = 6f * s, center = pt(302f, 176f))
    drawCircle(Color(0xCCF0ABFC), radius = 5f * s, center = pt(264f, 92f))
    drawCircle(Color(0xFFFFF8E1), radius = 2.2f * s, center = pt(74f, 148f))
    drawCircle(Color(0xFFFFF8E1), radius = 2f * s, center = pt(302f, 176f))
    drawCircle(Color(0xFFFDF4FF), radius = 1.6f * s, center = pt(264f, 92f))
}

@Composable
private fun DemoCard() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(4.dp, Color.White, RoundedCornerShape(22.dp))
            .clickable { KoraTts.speak("Gato") }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Gato", color = CardInk, fontFamily = FredokaOne, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                CategoryBadge("Animales", Modifier.padding(top = 4.dp))
                Text(
                    "Un animal que dice miau",
                    color = CardBody,
                    fontFamily = FredokaOne,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            SpeakerDot(40.dp)
        }
    }
}
