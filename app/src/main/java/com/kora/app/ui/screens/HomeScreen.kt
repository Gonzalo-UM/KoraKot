package com.kora.app.ui.screens

import com.kora.app.ui.components.CrabCritter
import com.kora.app.ui.components.PerchPairCritter
import com.kora.app.ui.components.WalkerCritter
import com.kora.app.ui.components.SeahorseCritter
import com.kora.app.ui.theme.KoraThemes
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kora.app.R
import com.kora.app.data.AppSettings
import com.kora.app.data.Card
import com.kora.app.ui.components.QuickCardsRow
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.CategoryBadge
import com.kora.app.ui.components.LogoHeart
import com.kora.app.ui.components.KoraDecor
import com.kora.app.ui.components.OwlCritter
import com.kora.app.ui.components.PuduCritter
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.components.SpeakerDot
import com.kora.app.ui.components.ToyButton
import com.kora.app.ui.components.WoodButton
import com.kora.app.ui.components.WoodButtonShadow
import com.kora.app.ui.components.resolveLogoColor
import com.kora.app.ui.theme.CardBody
import kotlin.math.min
import com.kora.app.ui.theme.CardInk
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Panel
import com.kora.app.ui.theme.Orange

@Composable
fun HomeScreen(
    onStart: () -> Unit,
    onCreate: () -> Unit,
    onMenu: () -> Unit,
    settings: AppSettings,
    favorites: List<Card> = emptyList(),
    recents: List<Card> = emptyList(),
    onCardTap: (Card) -> Unit = {},
) {
    // Las recientes quedan en el orden con que se abrió el Inicio: si se reordenaran al tocar,
    // el siguiente toque caería en otra tarjeta
    var shownRecents by remember { mutableStateOf<List<Card>>(emptyList()) }
    if (shownRecents.isEmpty() && recents.isNotEmpty()) shownRecents = recents
    val name = settings.userName.trim()
    val logoColor = resolveLogoColor(settings.logoColor, Grape)

    // Cada vez que se empieza a desplazar (hacia arriba o hacia abajo) los búhos alzan el vuelo
    val scroll = rememberScrollState()
    var scrollFlights by remember { mutableIntStateOf(0) }
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.isScrollInProgress }.collect { moving -> if (moving) scrollFlights++ }
    }

    var headerPx by remember { mutableIntStateOf(0) }
    val headerH = with(LocalDensity.current) { headerPx.toDp() }

    ScreenScaffold(title = "Inicio", onMenu = onMenu) {
        Box(Modifier.fillMaxSize()) {
        // Capa fija: el tronco con el logo es parte del fondo y no se desplaza
        StumpStage(
            animated = settings.animationsEnabled,
            logoColor = logoColor,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp),
        )
        // Capa fija: la rama del gran árbol, el saludo y KORA acompañan la vista (no se desplazan)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp)
                .onSizeChanged { headerPx = it.height },
        ) {
            TitleBranch(animated = settings.animationsEnabled, flyTrigger = scrollFlights, showBranch = true, showOwls = false)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Chip de saludo
                Row(
                    Modifier
                        .background(Panel, RoundedCornerShape(50))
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
                    // Hueco donde se posan los búhos sobre la rama
                    Spacer(Modifier.width(TITLE_OWLS_GAP))
                }
            }
        }
        // Capa desplazable: el contenido sube por encima del tronco
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hueco de la cabecera fija; el texto y las tarjetas suben por encima de ella
            Spacer(Modifier.height(headerH))
            // Card translúcido (como el botón Crear tarjeta) para leer bien el texto sobre las hojas
            Column(
                Modifier
                    .padding(top = 8.dp)
                    .background(Panel, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Juega, escucha y aprende palabras",
                    color = Ink,
                style = TextStyle(shadow = Shadow(color = Color(0xCC0E0A24), offset = Offset(0f, 3f), blurRadius = 10f)),
                    fontFamily = FredokaOne,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    (when { KoraThemes.current.isOcean -> "Un océano mágico lleno"; KoraThemes.current.isDesert -> "Un desierto mágico lleno"; KoraThemes.current.isAmazon -> "Una selva mágica llena"; else -> "Un bosque mágico lleno" }) + " de palabras. Toca una tarjeta y escúchala en voz alta. 🎧",
                    color = Ink.copy(alpha = 0.9f),
                style = TextStyle(shadow = Shadow(color = Color(0xE60E0A24), offset = Offset(0f, 2f), blurRadius = 10f)),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            ToyButton(text = "¡A jugar!", onClick = onStart, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            ToyButton(
                text = "Crear tarjeta",
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                containerColor = WoodButton,
                shadowColor = WoodButtonShadow,
            )
            // Accesos rápidos: tocar = decir la palabra y sumarla a la barra de frases
            if (favorites.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                QuickCardsRow("⭐ Favoritas", favorites, onCardTap)
            }
            if (shownRecents.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                QuickCardsRow("🕘 Recientes", shownRecents, onCardTap)
            }

            // Hueco para ver el tronco fijo del fondo; al desplazar, la tarjeta pasa por encima
            Spacer(Modifier.height(300.dp))

            // Tarjeta de muestra
            Column(
                Modifier
                    .fillMaxWidth()
                    // Panel casi opaco para que la tarjeta se lea por encima del tronco
                    .background(Color(0xF0241B45), RoundedCornerShape(24.dp))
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
            // Espacio para que la tarjeta quede por encima de las hojas del frente y del pudú
            Spacer(Modifier.height(112.dp))
        }
            // Búhos por delante del contenido (posados en la rama fija); se pueden tocar
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp)
                    .height(120.dp),
            ) {
                TitleBranch(animated = settings.animationsEnabled, flyTrigger = scrollFlights, showBranch = false, showOwls = true)
            }
            if (KoraThemes.current.isOcean) CrabCritter(
                Modifier.align(Alignment.BottomEnd).padding(end = 96.dp, bottom = 18.dp),
                animated = settings.animationsEnabled,
            ) else if (KoraThemes.current.isAmazon) WalkerCritter(
                drawable = R.drawable.am_capibara,
                aspect = 400f / 302f,
                width = 96.dp,
                facesLeft = true,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 88.dp, bottom = 16.dp),
                animated = settings.animationsEnabled,
            ) else if (KoraThemes.current.isDesert) WalkerCritter(
                drawable = R.drawable.de_zorro,
                aspect = 400f / 305f,
                width = 92.dp,
                facesLeft = true,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 90.dp, bottom = 16.dp),
                animated = settings.animationsEnabled,
            ) else PuduCritter(
                // Junto a las hojas de la esquina (que pasan por delante) para dar profundidad
                Modifier.align(Alignment.BottomEnd).padding(end = 84.dp, bottom = 10.dp),
                animated = settings.animationsEnabled,
            )
        }
    }
}

private val TITLE_OWLS_GAP = 80.dp

/**
 * Rama frondosa (frame 44:4) que entra desde el borde izquierdo por detrás del título, con los
 * búhos posados en su parte despejada. Medidas en fracción de la imagen recortada (1000x587):
 * zona sin hojas entre 0.62 y 0.77 del ancho, borde superior de la corteza en 0.50 del alto.
 */
@Composable
private fun BoxScope.TitleBranch(animated: Boolean, flyTrigger: Int, showBranch: Boolean, showOwls: Boolean) {
    BoxWithConstraints(Modifier.matchParentSize()) {
        val screen = maxWidth + 40.dp // la columna tiene 20dp de margen a cada lado
        val branchW = (screen * 1.3f).coerceIn(470.dp, 620.dp)
        val branchH = branchW * 0.587f
        // Los búhos quedan justo a la derecha de KORA (ver TITLE_OWLS_GAP)
        val perchX = maxWidth / 2 + 46.dp
        val feetY = 114.dp
        val theme = KoraThemes.current
        val branchH2 = branchW * theme.branchAspect
        if (showBranch) Image(
            painter = painterResource(theme.branch),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = perchX - branchW * theme.perchX, y = feetY - branchH2 * theme.perchY)
                .size(branchW, branchH2),
        )
        if (showOwls && theme.isDesert) PerchPairCritter(
            big = R.drawable.de_lechuza, bigAspect = 183f / 400f, bigHeight = 62.dp,
            baby = R.drawable.de_lechuza_bebe, babyAspect = 192f / 300f, babyHeight = 40.dp,
            spin = false,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = perchX + 4.dp, y = feetY - 62.dp),
            animated = animated,
            trigger = if (animated) flyTrigger else 0,
        )
        // Dos tucanes mirándose en la rama de la selva
        if (showOwls && theme.isAmazon) PerchPairCritter(
            big = R.drawable.am_tucan, bigAspect = 315f / 400f, bigHeight = 60.dp,
            baby = R.drawable.am_tucan_joven, babyAspect = 258f / 320f, babyHeight = 50.dp,
            spin = false,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = perchX - 6.dp, y = feetY - 60.dp),
            animated = animated,
            trigger = if (animated) flyTrigger else 0,
        )
        if (showOwls && theme.isOcean) SeahorseCritter(
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = perchX + 4.dp, y = feetY - 66.dp),
            animated = animated,
            swimTrigger = if (animated) flyTrigger else 0,
        )
        if (showOwls && theme.key == "bosque") OwlCritter(
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = perchX + 4.dp, y = feetY - 59.dp),
            animated = animated,
            flyTrigger = if (animated) flyTrigger else 0,
        )
    }
}

@Composable
private fun StumpStage(animated: Boolean, logoColor: Color, modifier: Modifier = Modifier) {
    // La burbuja del logo flota: sube y baja, se mece de lado y "respira" deformándose apenas
    var bob = 0f
    var drift = 0f
    var wobble = 0f
    if (animated) {
        val t = rememberInfiniteTransition(label = "bubble")
        bob = t.animateFloat(0f, -9f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob").value
        drift = t.animateFloat(-4f, 4f, infiniteRepeatable(tween(3700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift").value
        wobble = t.animateFloat(-1f, 1f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble").value
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(260.dp)) {
        // Escenario en estilo sticker (ver KoraDecor para cambiar de diseño)
        val stage = KoraThemes.current.stage
        // Las piezas altas (la roca con concha) van más angostas para no tapar los botones
        val stageWidth = minOf(maxWidth * 0.8f, 260.dp) * (if (stage.aspect < 1.2f) 0.8f else 1f)
        val stageHeight = stageWidth / stage.aspect
        Image(
            painter = painterResource(stage.drawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.align(Alignment.BottomCenter).size(stageWidth, stageHeight),
        )

        // El logo va dentro de una burbuja difuminada que flota justo sobre los anillos del tronco
        val bubble = 132.dp
        val surfaceY = maxHeight - stageHeight + stageHeight * stage.topFraction
        Box(
            Modifier
                .offset(x = maxWidth * 0.5f - bubble / 2 + drift.dp, y = surfaceY - bubble * 0.78f + bob.dp)
                .size(bubble)
                .graphicsLayer {
                    scaleX = 1f + 0.035f * wobble
                    scaleY = 1f - 0.035f * wobble
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                // Cuerpo de la burbuja: centro claro que se difumina hacia el borde
                drawCircle(
                    Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.26f),
                        0.6f to KoraThemes.current.bubbleTint.copy(alpha = 0.22f),
                        0.86f to Color(0xFFE7DEFF).copy(alpha = 0.38f),
                        0.94f to Color(0xFFE7DEFF).copy(alpha = 0.18f),
                        1f to Color.Transparent,
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                )
                // Brillo de burbuja arriba a la izquierda
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(center.x - r * 0.42f, center.y - r * 0.45f),
                        radius = r * 0.22f,
                    ),
                    radius = r * 0.22f,
                    center = Offset(center.x - r * 0.42f, center.y - r * 0.45f),
                )
            }
            LogoHeart(
                color = logoColor,
                animated = animated,
                modifier = Modifier.size(if (animated) bubble * 0.82f else bubble * 0.66f),
            )
        }
    }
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
            Image(
                painter = painterResource(R.drawable.animal_gatita_durmiendo),
                contentDescription = "Gatita durmiendo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.width(76.dp).aspectRatio(583f / 522f),
            )
            Spacer(Modifier.width(12.dp))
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
