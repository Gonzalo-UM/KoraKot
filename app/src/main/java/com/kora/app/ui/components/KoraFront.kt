package com.kora.app.ui.components

import com.kora.app.ui.theme.KoraThemes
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import com.kora.app.R
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Capa 3 del fondo: hojas en las esquinas inferiores que pasan por DELANTE de la UI
 * (generadas con Figma AI, frame 37:4, estilo sticker de los animales). No capturan toques.
 *
 * Se hunden bajo el borde inferior para que asomen solo ~90 dp: las
 * listas reservan ese espacio abajo, así la última tarjeta nunca queda tapada.
 */
@Composable
fun KoraFrontOverlay(modifier: Modifier = Modifier, animated: Boolean = true) {
    // Leve vaivén de las hojas, como si las moviera la brisa (cada lado con su ritmo)
    val breeze = rememberInfiniteTransition(label = "breeze")
    val swayL by breeze.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "swayL")
    val swayR by breeze.animateFloat(2f, -3f, infiniteRepeatable(tween(2900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "swayR")
    Box(modifier.fillMaxSize()) {
        Image(
            painter = painterResource(KoraThemes.current.frontLeft),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-10).dp, y = 66.dp)
                .width(110.dp)
                .aspectRatio(KoraThemes.current.frontLeftAspect)
                .graphicsLayer {
                    rotationZ = if (animated) swayL else 0f
                    transformOrigin = TransformOrigin(0.3f, 1f)
                },
        )
        Image(
            painter = painterResource(KoraThemes.current.frontRight),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 10.dp, y = 56.dp)
                .width(100.dp)
                .aspectRatio(KoraThemes.current.frontRightAspect)
                .graphicsLayer {
                    rotationZ = if (animated) swayR else 0f
                    transformOrigin = TransformOrigin(0.7f, 1f)
                },
        )
    }
}

/** Fauna interactiva: luciérnagas, hormigas y una polilla (toca para que reaccionen). */
@Composable
fun KoraCritters(modifier: Modifier = Modifier, animated: Boolean = true) {
    if (KoraThemes.current.isOcean) {
        OceanBubbles(modifier, animated)
        return
    }
    Box(modifier.fillMaxSize()) {
        Firefly(30.dp, 430.dp, 7.dp, animated)
        Firefly(285.dp, 360.dp, 6.dp, animated)
        Firefly(130.dp, 580.dp, 5.dp, animated)
        if (KoraThemes.current.key == "bosque") {
            Ant(24.dp, 700.dp, direction = 1, animated = animated)
            Ant(180.dp, 730.dp, direction = -1, animated = animated)
        }
    }
}

/** Polilla que cruza la pantalla por delante de todo (incluidas las hojas y las tarjetas). */
@Composable
fun KoraMothLayer(modifier: Modifier = Modifier, animated: Boolean = true) {
    if (!animated) return
    Box(modifier.fillMaxSize()) {
        when {
            KoraThemes.current.isOcean -> Fish()
            KoraThemes.current.isDesert -> Flyer(R.drawable.de_murcielago, 300f / 208f, 56.dp, yFraction = 0.24f, flap = true)
            KoraThemes.current.isAmazon -> Flyer(R.drawable.am_guacamayo, 360f / 395f, 58.dp, yFraction = 0.28f, flap = true)
            else -> Moth()
        }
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

/** Polilla azul (ilustración del Figma) que cruza la pantalla aleteando. */
@Composable
private fun Moth() {
    val flight = rememberInfiniteTransition(label = "moth")
    val x by flight.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
        label = "x",
    )
    val bobY by flight.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob",
    )
    // Aleteo: las alas se "pliegan" escalando el ancho
    val flap by flight.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(200, easing = LinearEasing), RepeatMode.Reverse),
        label = "flap",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val mothWidth = 48.dp
        val widthPx = with(density) { (maxWidth + mothWidth).toPx() }
        val offsetX = x * widthPx - with(density) { mothWidth.toPx() }
        val offsetY = with(density) { maxHeight.toPx() * 0.30f + bobY.dp.toPx() }
        Image(
            painter = painterResource(R.drawable.animal_polilla_azul),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(mothWidth, mothWidth * (466f / 646f))
                .graphicsLayer {
                    translationX = offsetX
                    translationY = offsetY
                    scaleX = flap
                },
        )
    }
}

/** Búho grande con su búho bebé al lado (ilustraciones del Figma). Al tocarlos abren las alas y vuelan. */
@Composable
fun OwlCritter(modifier: Modifier = Modifier, animated: Boolean = true, flyTrigger: Int = 0) {
    var taps by remember { mutableIntStateOf(0) }
    // Vuelan al tocarlos y también cada vez que cambia flyTrigger (p. ej. al desplazar la pantalla)
    val flights = taps + flyTrigger

    Row(
        modifier.clickable(enabled = animated) { taps++ },
        verticalAlignment = Alignment.Bottom,
    ) {
        FlyingOwl(
            body = R.drawable.owl_real_perch,
            description = "Búho",
            height = 59.dp,
            aspect = 417f / 586f,
            shoulder = 0.575f,
            wingFill = Color(0xFF7A5C43),
            wingDark = Color(0xFF4E3A2B),
            lift = 46f,
            startDelay = 0L,
            trigger = flights,
        )
        Spacer(Modifier.width(2.dp))
        FlyingOwl(
            body = R.drawable.owl_baby_perch,
            description = "Búho bebé",
            height = 36.dp,
            aspect = 534f / 629f,
            shoulder = 0.52f,
            wingFill = Color(0xFFA27853),
            wingDark = Color(0xFF6B4A30),
            lift = 30f,
            startDelay = 160L,
            trigger = flights,
        )
    }
}

/**
 * Un búho: con cada [trigger] nuevo despliega las alas, aletea, se eleva y vuelve a posarse.
 * Se posa en la rama del título: la imagen termina en sus patas.
 */
@Composable
private fun FlyingOwl(
    @DrawableRes body: Int,
    description: String,
    height: Dp,
    aspect: Float,
    shoulder: Float,
    wingFill: Color,
    wingDark: Color,
    lift: Float,
    startDelay: Long,
    trigger: Int,
) {
    val open = remember { Animatable(0f) }
    val flap = remember { Animatable(0f) }
    val rise = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        delay(startDelay)
        open.animateTo(1f, tween(160))
        launch {
            rise.animateTo(-lift, tween(650, easing = FastOutSlowInEasing))
            delay(350)
            rise.animateTo(0f, tween(750, easing = FastOutSlowInEasing))
        }
        repeat(7) {
            flap.animateTo(38f, tween(120))
            flap.animateTo(-14f, tween(120))
        }
        flap.animateTo(0f, tween(160))
        open.animateTo(0f, tween(220))
    }

    val width = height * aspect
    Box(Modifier.size(width, height)) {
        // Búho + alas: se elevan juntos
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = rise.value * density },
            contentAlignment = Alignment.Center,
        ) {
            // Alas por detrás del cuerpo (más anchas que el búho, se salen de su caja)
            Canvas(Modifier.requiredSize(width * 3.4f, height)) {
                val o = open.value
                if (o > 0f) {
                    val ownW = size.width / 3.4f
                    val span = ownW * 1.05f
                    val shoulderY = size.height * shoulder
                    val cx = size.width / 2f
                    drawOwlWing(Offset(cx + ownW * 0.30f, shoulderY), span, 1f, flap.value, o, wingFill, wingDark)
                    drawOwlWing(Offset(cx - ownW * 0.30f, shoulderY), span, -1f, flap.value, o, wingFill, wingDark)
                }
            }
            Image(
                painter = painterResource(body),
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Ala desplegada con borde tipo sticker; [dir] 1 = derecha, -1 = izquierda (espejada). */
private fun DrawScope.drawOwlWing(
    shoulder: Offset,
    span: Float,
    dir: Float,
    angle: Float,
    open: Float,
    fill: Color,
    dark: Color,
) {
    val s = span
    val wing = Path().apply {
        moveTo(shoulder.x, shoulder.y - 0.10f * s)
        cubicTo(
            shoulder.x + 0.35f * s, shoulder.y - 0.45f * s,
            shoulder.x + 0.85f * s, shoulder.y - 0.50f * s,
            shoulder.x + 1.00f * s, shoulder.y - 0.30f * s,
        )
        quadraticTo(shoulder.x + 0.92f * s, shoulder.y - 0.05f * s, shoulder.x + 0.80f * s, shoulder.y - 0.12f * s)
        quadraticTo(shoulder.x + 0.72f * s, shoulder.y + 0.08f * s, shoulder.x + 0.58f * s, shoulder.y - 0.02f * s)
        quadraticTo(shoulder.x + 0.48f * s, shoulder.y + 0.16f * s, shoulder.x + 0.34f * s, shoulder.y + 0.06f * s)
        quadraticTo(shoulder.x + 0.22f * s, shoulder.y + 0.22f * s, shoulder.x + 0.05f * s, shoulder.y + 0.15f * s)
        close()
    }
    withTransform({
        rotate(-angle * dir, pivot = shoulder)
        scale(scaleX = dir * open, scaleY = open, pivot = shoulder)
    }) {
        drawPath(wing, Color(0xFFF4F0E6), style = Stroke(width = 0.10f * s, join = StrokeJoin.Round))
        drawPath(wing, fill)
        // Plumas
        for (i in 0..2) {
            val t = 0.38f + i * 0.20f
            drawLine(
                dark,
                Offset(shoulder.x + (t - 0.22f) * s, shoulder.y - 0.24f * s),
                Offset(shoulder.x + t * s, shoulder.y - 0.02f * s),
                strokeWidth = 0.035f * s,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Pudú (ilustración del Figma) armado por capas para animarlo: patas sueltas que se mueven
 * en diagonal al caminar y cabeza que baja al pasto para comer. Al tocarlo sale corriendo.
 * Las capas comparten el mismo recorte (533x440 del frame del Figma).
 */
@Composable
fun PuduCritter(modifier: Modifier = Modifier, animated: Boolean = true) {
    val walk = remember { Animatable(0f) }   // desplazamiento horizontal (dp)
    val hop = remember { Animatable(0f) }    // saltito de cada paso (dp, negativo = arriba)
    val stride = remember { Animatable(0f) } // -1..1: posición del paso
    val graze = remember { Animatable(0f) }  // 0..1: cabeza abajo comiendo
    val flee = remember { Animatable(0f) }
    var facingLeft by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    suspend fun gait(steps: Int, stepMs: Int) {
        repeat(steps) { i ->
            val target = if (i % 2 == 0) 1f else -1f
            coroutineScope {
                launch { stride.animateTo(target, tween(stepMs, easing = FastOutSlowInEasing)) }
                launch {
                    hop.animateTo(-2.5f, tween(stepMs / 2))
                    hop.animateTo(0f, tween(stepMs / 2))
                }
            }
        }
        stride.animateTo(0f, tween(stepMs))
    }

    suspend fun walkTo(target: Float) {
        facingLeft = target < walk.value
        coroutineScope {
            launch { walk.animateTo(target, tween(1700, easing = LinearEasing)) }
            launch { gait(steps = 6, stepMs = 270) }
        }
    }

    suspend fun eat() {
        facingLeft = true
        graze.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        repeat(5) { // mordisquea
            graze.animateTo(0.82f, tween(170))
            graze.animateTo(1f, tween(170))
        }
        graze.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
    }

    if (animated) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(1500)
                eat()
                delay(1000)
                walkTo(-36f)
                delay(800)
                eat()
                delay(900)
                walkTo(0f)
            }
        }
    }

    val legSwing = 18f
    val diagonalA = stride.value * legSwing   // pata delantera cercana + trasera lejana
    val diagonalB = -stride.value * legSwing  // pata delantera lejana + trasera cercana
    val headAngle = -24f * graze.value        // negativo = baja la cabeza (mira a la izquierda)
    val bodyTilt = -5f * graze.value

    Box(
        modifier
            .offset(x = (walk.value + flee.value).dp, y = hop.value.dp)
            .width(112.dp)
            .aspectRatio(533f / 440f)
            .graphicsLayer {
                // La ilustración mira a la izquierda; al caminar a la derecha se da vuelta
                scaleX = if (facingLeft) 1f else -1f
                rotationZ = bodyTilt
                transformOrigin = TransformOrigin(0.4f, 0.93f)
            }
            .clickable {
                if (animated) {
                    scope.launch {
                        launch { gait(steps = 8, stepMs = 120) }
                        flee.animateTo(190f, tween(560))
                        flee.animateTo(0f, tween(900))
                    }
                }
            },
    ) {
        // Contornos (detrás de todo; los de patas y cabeza se mueven con su pieza)
        PuduLayer(R.drawable.pudu_outline_body)
        PuduLayer(R.drawable.pudu_outline_leg_ff, diagonalB, PUDU_HIP_FF)
        PuduLayer(R.drawable.pudu_outline_leg_fb, diagonalA, PUDU_HIP_FB)
        PuduLayer(R.drawable.pudu_outline_leg_nf, diagonalA, PUDU_HIP_NF)
        PuduLayer(R.drawable.pudu_outline_leg_nb, diagonalB, PUDU_HIP_NB)
        PuduLayer(R.drawable.pudu_outline_head, headAngle, PUDU_NECK)
        // Patas lejanas, cuerpo, patas cercanas y cabeza
        PuduLayer(R.drawable.pudu_leg_ff, diagonalB, PUDU_HIP_FF)
        PuduLayer(R.drawable.pudu_leg_fb, diagonalA, PUDU_HIP_FB)
        PuduLayer(R.drawable.pudu_body)
        PuduLayer(R.drawable.pudu_leg_nf, diagonalA, PUDU_HIP_NF)
        PuduLayer(R.drawable.pudu_leg_nb, diagonalB, PUDU_HIP_NB)
        PuduLayer(R.drawable.pudu_head, headAngle, PUDU_NECK)
    }
}

// Pivotes (fracción del recorte) medidos sobre las capas exportadas
private val PUDU_HIP_FF = TransformOrigin(0.472f, 0.68f)
private val PUDU_HIP_FB = TransformOrigin(0.715f, 0.68f)
private val PUDU_HIP_NF = TransformOrigin(0.392f, 0.66f)
private val PUDU_HIP_NB = TransformOrigin(0.80f, 0.52f)
private val PUDU_NECK = TransformOrigin(0.36f, 0.42f)

@Composable
private fun PuduLayer(@DrawableRes drawable: Int, angle: Float = 0f, pivot: TransformOrigin = TransformOrigin.Center) {
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = angle
                transformOrigin = pivot
            },
    )
}
