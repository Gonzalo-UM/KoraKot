package com.kora.app.ui.components

import com.kora.app.ui.theme.KoraThemes
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.R
import com.kora.app.data.AppSettings
import com.kora.app.data.Card
import com.kora.app.ui.theme.CardBody
import com.kora.app.ui.theme.CardInk
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Mint
import com.kora.app.ui.theme.Nunito
import com.kora.app.ui.theme.Sunny
import com.kora.app.util.decodeDataUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val CARD_COLORS = mapOf(
    "blanco" to Color(0xFFFFFFFF),
    "amarillo" to Color(0xFFFFFBE6),
    "morado" to Color(0xFFF3E6FF),
    "azul" to Color(0xFFE6F7FA),
    "verde" to Color(0xFFF3FDF6),
    "rosa" to Color(0xFFFFE6F0),
    "naranja" to Color(0xFFFFF3E6),
)

/** Versión más viva de cada color para los circulitos de la paleta (igual que la web, escala 300). */
val SWATCH_COLORS = mapOf(
    "blanco" to Color(0xFFFFFFFF),
    "amarillo" to Color(0xFFFFF1B3),
    "morado" to Color(0xFFDAB3FF),
    "azul" to Color(0xFFB3E0F2),
    "verde" to Color(0xFF8EE6B7),
    "rosa" to Color(0xFFFFB3CF),
    "naranja" to Color(0xFFFFCCB3),
)

val DESIGN_LABELS = linkedMapOf(
    "clasico" to "Clásico",
    "vertical" to "Vertical",
    "compacto" to "Compacto",
    "destacado" to "Destacado",
    "cuadrado" to "Cuadrado",
)

val DESIGN_DESCRIPTIONS = mapOf(
    "clasico" to "Imagen a la izquierda y texto a la derecha",
    "vertical" to "Foto redonda pequeña arriba y texto centrado debajo",
    "compacto" to "Miniatura sin imagen grande, ideal para listas largas",
    "destacado" to "Fondo a la vista con la información en una barra flotante",
    "cuadrado" to "Foto cuadrada grande; ideal para 2 por hilera",
)

val FONT_LABELS = linkedMapOf(
    "kids" to "Divertida",
    "sans" to "Sencilla",
    "serif" to "Clásica",
    "mono" to "Máquina",
)

/**
 * Fondos del card. Son capas transparentes que se dibujan suaves sobre el color del card. Los patrones antiguos (brillo, lunares, rayas, cuadros, nubes)
 * siguen funcionando para las tarjetas que ya los usan.
 */
val BACKGROUND_LABELS = linkedMapOf(
    "ninguno" to "Sin fondo",
    "hojas" to "Hojitas",
    "bosque" to "Bosque",
    "noche" to "Noche",
    "suelo" to "Suelo",
    "burbujas" to "Burbujas",
    "arena" to "Arena",
    "estrellas" to "Estrellas",
    "dunas" to "Dunas",
    "tropical" to "Tropical",
    "selva" to "Selva",
    "copos" to "Copos",
    "nieve" to "Nieve",
    "petalos" to "Pétalos",
    "jardin" to "Jardín",
    "lirios" to "Lirios",
    "charca" to "Charca",
    "huellas" to "Huellas",
    "pastizal" to "Pastizal",
    "florecitas" to "Florecitas",
    "prado" to "Prado",
    "nubecitas" to "Nubecitas",
    "cordillera" to "Cordillera",
    "gemas" to "Gemas",
    "gruta" to "Gruta",
    "chispas" to "Chispas",
    "volcanes" to "Volcanes",
    "coralitos" to "Coralitos",
    "arrecife" to "Arrecife",
    "gotitas" to "Gotitas",
    "orilla" to "Orilla",
)

/** Fondos que ofrece el tema en uso (más "Sin fondo"). */
fun themeBackgroundLabels() = BACKGROUND_LABELS.entries.filter { it.key == "ninguno" || it.key in KoraThemes.current.backgrounds }

/** Bordes que ofrece el tema en uso (más "Sin borde"). */
fun themeFrameLabels() = FRAME_LABELS.entries.filter { it.key == "ninguno" || it.key in KoraThemes.current.frames }

/** Dibujo del fondo del card: un patrón que lo cubre entero o, con [atBottom], un paisaje pegado abajo. */
private data class CardBackground(val image: Int, val atBottom: Boolean = false)

private val CARD_BACKGROUNDS = mapOf(
    "hojas" to CardBackground(R.drawable.fondo_card_hojas),
    "bosque" to CardBackground(R.drawable.fondo_card_bosque, atBottom = true),
    "noche" to CardBackground(R.drawable.fondo_card_noche),
    "suelo" to CardBackground(R.drawable.fondo_card_suelo),
    "burbujas" to CardBackground(R.drawable.fondo_card_burbujas),
    "arena" to CardBackground(R.drawable.fondo_card_arena),
    "estrellas" to CardBackground(R.drawable.fondo_card_estrellas),
    "dunas" to CardBackground(R.drawable.fondo_card_dunas),
    "tropical" to CardBackground(R.drawable.fondo_card_tropical),
    "selva" to CardBackground(R.drawable.fondo_card_selva),
    "copos" to CardBackground(R.drawable.fondo_card_copos),
    "nieve" to CardBackground(R.drawable.fondo_card_nieve, atBottom = true),
    "petalos" to CardBackground(R.drawable.fondo_card_petalos),
    "jardin" to CardBackground(R.drawable.fondo_card_jardin, atBottom = true),
    "lirios" to CardBackground(R.drawable.fondo_card_lirios),
    "charca" to CardBackground(R.drawable.fondo_card_charca, atBottom = true),
    "huellas" to CardBackground(R.drawable.fondo_card_huellas),
    "pastizal" to CardBackground(R.drawable.fondo_card_pastizal, atBottom = true),
    "florecitas" to CardBackground(R.drawable.fondo_card_florecitas),
    "prado" to CardBackground(R.drawable.fondo_card_prado, atBottom = true),
    "nubecitas" to CardBackground(R.drawable.fondo_card_nubecitas),
    "cordillera" to CardBackground(R.drawable.fondo_card_cordillera, atBottom = true),
    "gemas" to CardBackground(R.drawable.fondo_card_gemas),
    "gruta" to CardBackground(R.drawable.fondo_card_gruta, atBottom = true),
    "chispas" to CardBackground(R.drawable.fondo_card_chispas),
    "volcanes" to CardBackground(R.drawable.fondo_card_volcanes, atBottom = true),
    "coralitos" to CardBackground(R.drawable.fondo_card_coralitos),
    "arrecife" to CardBackground(R.drawable.fondo_card_arrecife, atBottom = true),
    "gotitas" to CardBackground(R.drawable.fondo_card_gotitas),
    "orilla" to CardBackground(R.drawable.fondo_card_orilla, atBottom = true),
)

/** Borde decorado: marco completo alrededor del card (se dibuja en 9 partes, ver FrameOverlay). */
data class CardFrame(
    val border: Color,
    val image: Int,
)

/** Marcos completos con cosas del bosque (Figma 52:2 a 52:6). */
val FRAME_LABELS = linkedMapOf(
    "ninguno" to "Sin borde",
    "ramitas" to "Ramitas",
    "hongos" to "Hongos",
    "helechos" to "Helechos",
    "bellotas" to "Bellotas",
    "noche" to "Noche",
    "conchas" to "Conchas",
    "olas" to "Olas",
    "cactus" to "Cactus",
    "dunas" to "Dunas",
    "lianas" to "Lianas",
    "tropical" to "Tropical",
    "hielo" to "Hielo",
    "aurora" to "Aurora",
    "sakura" to "Sakura",
    "bambu" to "Bambú",
    "juncos" to "Juncos",
    "nenufares" to "Nenúfares",
    "acacias" to "Acacias",
    "cebra" to "Cebra",
    "margaritas" to "Margaritas",
    "amapolas" to "Amapolas",
    "cumbres" to "Cumbres",
    "lupinos" to "Lupinos",
    "cristales" to "Cristales",
    "setas" to "Setas de luz",
    "lava" to "Lava",
    "fuego" to "Flores de fuego",
    "corales" to "Corales",
    "anemonas" to "Anémonas",
    "sauce" to "Sauce",
    "guijarros" to "Guijarros",
)

val CARD_FRAMES = mapOf(
    "ramitas" to CardFrame(Color(0xFF7FA36B), R.drawable.marco_ramitas),
    "hongos" to CardFrame(Color(0xFF7E9A45), R.drawable.marco_hongos),
    "helechos" to CardFrame(Color(0xFF6FA46F), R.drawable.marco_helechos),
    "bellotas" to CardFrame(Color(0xFFC99A5B), R.drawable.marco_bellotas),
    "noche" to CardFrame(Color(0xFFB9A3F0), R.drawable.marco_noche),
    "conchas" to CardFrame(Color(0xFFE9A07A), R.drawable.marco_conchas),
    "olas" to CardFrame(Color(0xFF3FC1C9), R.drawable.marco_olas),
    "cactus" to CardFrame(Color(0xFF6FA35A), R.drawable.marco_cactus),
    "dunas" to CardFrame(Color(0xFF3B3A7A), R.drawable.marco_dunas),
    "lianas" to CardFrame(Color(0xFF4E9A3E), R.drawable.marco_lianas),
    "tropical" to CardFrame(Color(0xFF2F8F4E), R.drawable.marco_tropical),
    "hielo" to CardFrame(Color(0xFF7FC4E8), R.drawable.marco_hielo),
    "aurora" to CardFrame(Color(0xFF2E5C8A), R.drawable.marco_aurora),
    "sakura" to CardFrame(Color(0xFFE88FB0), R.drawable.marco_sakura),
    "bambu" to CardFrame(Color(0xFF6FA84B), R.drawable.marco_bambu),
    "juncos" to CardFrame(Color(0xFF7A8F3C), R.drawable.marco_juncos),
    "nenufares" to CardFrame(Color(0xFF3F9C7A), R.drawable.marco_nenufares),
    "acacias" to CardFrame(Color(0xFFC9952F), R.drawable.marco_acacias),
    "cebra" to CardFrame(Color(0xFF5A4636), R.drawable.marco_cebra),
    "margaritas" to CardFrame(Color(0xFF8CB84A), R.drawable.marco_margaritas),
    "amapolas" to CardFrame(Color(0xFFD9534A), R.drawable.marco_amapolas),
    "cumbres" to CardFrame(Color(0xFF6C8FC7), R.drawable.marco_cumbres),
    "lupinos" to CardFrame(Color(0xFF8E6FC2), R.drawable.marco_lupinos),
    "cristales" to CardFrame(Color(0xFF8B6CE0), R.drawable.marco_cristales),
    "setas" to CardFrame(Color(0xFF2FA9A0), R.drawable.marco_setas),
    "lava" to CardFrame(Color(0xFFE0632F), R.drawable.marco_lava),
    "fuego" to CardFrame(Color(0xFFEF8A3C), R.drawable.marco_fuego),
    "corales" to CardFrame(Color(0xFFE8609A), R.drawable.marco_corales),
    "anemonas" to CardFrame(Color(0xFF7E6BD6), R.drawable.marco_anemonas),
    "sauce" to CardFrame(Color(0xFF6DAE5A), R.drawable.marco_sauce),
    "guijarros" to CardFrame(Color(0xFF5B9DB8), R.drawable.marco_guijarros),
)

fun parseColor(hex: String?): Color? = try {
    Color(AndroidColor.parseColor(hex))
} catch (_: Exception) {
    null
}

/** Acepta tanto una clave de la paleta ("rosa") como un #hexadecimal. */
fun resolveColor(value: String?, fallback: Color): Color =
    parseColor(value) ?: CARD_COLORS[value ?: ""] ?: fallback

/**
 * Color del logo: para las claves de la paleta usa el tono vivo (el logo va sobre fondo oscuro
 * y los colores del card son casi blancos).
 */
fun resolveLogoColor(value: String?, fallback: Color): Color =
    parseColor(value) ?: SWATCH_COLORS[value ?: ""] ?: CARD_COLORS[value ?: ""] ?: fallback

fun cardBackgroundColor(card: Card, settings: AppSettings): Color =
    resolveColor(card.color ?: settings.cardColor, Color.White)

fun isDarkColor(color: Color): Boolean {
    val luminance = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return luminance < 0.45f
}

fun fontOf(key: String?): FontFamily = when (key) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "kids" -> FredokaOne
    else -> Nunito
}

@Composable
fun KoraCard(
    card: Card,
    categoryName: String,
    settings: AppSettings,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    designOverride: String? = null,
    squareFill: Float = 1f,
    showActions: Boolean = true,
    favorite: Boolean? = null,
    onToggleFavorite: () -> Unit = {},
) {
    val design = designOverride ?: card.design ?: settings.cardDesign
    // Las claves del otro tema se traducen a su equivalente del tema en uso
    val theme = KoraThemes.current
    val backgroundKey = theme.background(card.background ?: settings.cardBackground)
    val frame = CARD_FRAMES[theme.frame(card.frame ?: settings.cardFrame)]
    val bgColor = cardBackgroundColor(card, settings)
    val dark = isDarkColor(bgColor)
    val titleColor = if (dark) Color.White else CardInk
    val bodyColor = if (dark) Color.White.copy(alpha = 0.85f) else CardBody
    val font = fontOf(card.fontFamily ?: settings.fontFamily)
    // El card cuadrado nunca ocupa todo el ancho: en la lista se queda en medio
    val widthFraction = if (design == "cuadrado") squareFill else 1f

    Box(modifier = modifier.fillMaxWidth(widthFraction)) {
        // Sombra dura de juguete, como el box-shadow "0 10px 0" de la web
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 6.dp)
                .background(Color(0x3D000000), RoundedCornerShape(28.dp))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(bgColor)
                .border(if (frame != null) 5.dp else 4.dp, frame?.border ?: Color.White, RoundedCornerShape(28.dp))
                .clickable(onClick = onTap),
        ) {
            if (backgroundKey.startsWith("data:") || backgroundKey.startsWith("http")) {
                CardBackgroundImage(backgroundKey, Modifier.matchParentSize())
            } else {
                PatternOverlay(backgroundKey, modifier = Modifier.matchParentSize())
            }

            // Con marco, el contenido se mete hacia adentro para que las hojas no tapen el nombre.
            // El compacto es tan bajo que además deja lugar a la estrella, para que no tape el basurero
            val inset = if (frame != null) 10.dp else 0.dp
            val starRoom = if (design == "compacto" && favorite != null) 34.dp else 0.dp
            Box(Modifier.padding(start = inset, top = inset, end = inset + starRoom, bottom = inset)) {
                when (design) {
                    "vertical" -> VerticalCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
                    "compacto" -> CompactCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
                    "destacado" -> FeaturedCard(card, onEdit, onDelete, showActions)
                    "cuadrado" -> SquareCard(card, titleColor, font, onEdit, onDelete, showActions)
                    else -> ClassicCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
                }
            }
        }
        if (frame != null) {
            // El marco va por encima del card (fuera del recorte); más fino y corrido hacia afuera
            FrameOverlay(frame, Modifier.matchParentSize().padding(bottom = 6.dp), corner = 30.dp, outset = 6.dp)
        }
        // Estrella de favorita (arriba a la derecha, por encima del marco)
        if (favorite != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.88f))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (favorite) "★" else "☆",
                    color = if (favorite) Color(0xFFF2A900) else Color(0xFF8E7FAE),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * Dibuja el marco en 9 partes: las esquinas a tamaño fijo y los lados repetidos en espejo (o
 * recortados) a la misma escala, para que las hojas no se estiren en cards de cualquier forma.
 */
@Composable
fun FrameOverlay(frame: CardFrame, modifier: Modifier = Modifier, corner: Dp = 38.dp, outset: Dp = 0.dp) {
    val image = artImage(frame.image)
    Canvas(modifier) {
        val o = outset.toPx()
        val left = -o
        val top = -o
        val w = size.width + 2 * o
        val h = size.height + 2 * o
        val srcW = image.width
        val srcH = image.height
        val c = (minOf(srcW, srcH) * 0.2f).toInt() // esquina en la imagen fuente
        val dc = minOf(corner.toPx(), w / 2f, h / 2f) // esquina en pantalla
        val scale = dc / c

        fun piece(sx: Int, sy: Int, sw: Int, sh: Int, dx: Float, dy: Float, dw: Float, dh: Float, flipX: Boolean = false, flipY: Boolean = false) {
            if (sw <= 0 || sh <= 0 || dw <= 0.5f || dh <= 0.5f) return
            withTransform({
                scale(if (flipX) -1f else 1f, if (flipY) -1f else 1f, pivot = Offset(dx + dw / 2f, dy + dh / 2f))
            }) {
                drawImage(
                    image,
                    srcOffset = IntOffset(sx, sy),
                    srcSize = IntSize(sw, sh),
                    dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()),
                    dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1)),
                )
            }
        }

        // Lado horizontal o vertical: se repite en espejo a la escala de las esquinas
        fun edge(horizontal: Boolean, fixedSrc: Int, dFixed: Float) {
            val srcLen = if (horizontal) srcW - 2 * c else srcH - 2 * c
            val tileLen = srcLen * scale
            val start = if (horizontal) left + dc else top + dc
            val total = (if (horizontal) w else h) - 2 * dc
            var pos = 0f
            var i = 0
            while (pos < total - 0.5f) {
                val len = minOf(tileLen, total - pos)
                val srcPart = (len / scale).toInt().coerceAtMost(srcLen)
                val flip = i % 2 == 1
                // En los tramos en espejo se toma el final del lado para que la unión sea continua
                val srcStart = c + if (flip) srcLen - srcPart else 0
                if (horizontal) {
                    piece(srcStart, fixedSrc, srcPart, c, start + pos, dFixed, len, dc, flipX = flip)
                } else {
                    piece(fixedSrc, srcStart, c, srcPart, dFixed, start + pos, dc, len, flipY = flip)
                }
                pos += len
                i++
            }
        }

        // Esquinas
        piece(0, 0, c, c, left, top, dc, dc)
        piece(srcW - c, 0, c, c, left + w - dc, top, dc, dc)
        piece(0, srcH - c, c, c, left, top + h - dc, dc, dc)
        piece(srcW - c, srcH - c, c, c, left + w - dc, top + h - dc, dc, dc)
        // Lados
        edge(horizontal = true, fixedSrc = 0, dFixed = top)
        edge(horizontal = true, fixedSrc = srcH - c, dFixed = top + h - dc)
        edge(horizontal = false, fixedSrc = 0, dFixed = left)
        edge(horizontal = false, fixedSrc = srcW - c, dFixed = left + w - dc)
    }
}

/** Miniaturas para elegir el borde (Parámetros y editar tarjeta). */
@Composable
fun FrameSwatches(selected: String, labelColor: Color, onSelect: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 4.dp, start = 2.dp, end = 2.dp),
    ) {
        items(themeFrameLabels(), key = { it.key }) { entry ->
            val frame = CARD_FRAMES[entry.key]
            val isSelected = selected == entry.key
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(70.dp, 50.dp).clickable { onSelect(entry.key) }) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) Grape else frame?.border ?: Color.White.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (frame == null) Text("—", color = CardBody, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    if (frame != null) FrameOverlay(frame, Modifier.matchParentSize(), corner = 16.dp, outset = 1.dp)
                }
                Text(entry.value, color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Miniaturas para elegir el fondo del card (sin imagen propia). */
@Composable
fun BackgroundSwatches(selected: String, labelColor: Color, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(themeBackgroundLabels(), key = { it.key }) { entry ->
            val isSelected = selected == entry.key
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier
                        .size(66.dp, 46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = if (isSelected) Grape else Color.White.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelect(entry.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry.key == "ninguno") {
                        Text("—", color = CardBody, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    } else {
                        PatternOverlay(entry.key, Modifier.matchParentSize())
                    }
                }
                Text(entry.value, color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ClassicCard(
    card: Card,
    titleColor: Color,
    bodyColor: Color,
    font: FontFamily,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean,
) {
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            CardImage(card, 80.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(card.title, color = titleColor, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(card.description, color = bodyColor, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SpeakerDot()
            if (showActions) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardIconButton(Icons.Filled.Edit, "Editar", onEdit)
                    CardIconButton(Icons.Filled.Delete, "Eliminar", onDelete)
                }
            }
        }
    }
}

@Composable
private fun VerticalCard(
    card: Card,
    titleColor: Color,
    bodyColor: Color,
    font: FontFamily,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CardImage(card, 96.dp, shape = CircleShape)
        Text(card.title, color = titleColor, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        Text(card.description, color = bodyColor, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SpeakerDot(36.dp)
            if (showActions) {
                CardIconButton(Icons.Filled.Edit, "Editar", onEdit)
                CardIconButton(Icons.Filled.Delete, "Eliminar", onDelete)
            }
        }
    }
}

@Composable
private fun CompactCard(
    card: Card,
    titleColor: Color,
    bodyColor: Color,
    font: FontFamily,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(card.title, color = titleColor, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.description, color = bodyColor, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SpeakerDot(34.dp)
        if (showActions) {
            CardIconButton(Icons.Filled.Edit, "Editar", onEdit, size = 32.dp)
            CardIconButton(Icons.Filled.Delete, "Eliminar", onDelete, size = 32.dp)
        }
    }
}

@Composable
private fun FeaturedCard(
    card: Card,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean,
) {
    Column(Modifier.fillMaxWidth().height(140.dp)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                card.title,
                color = CardInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.9f)).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardImage(card, 40.dp, shape = CircleShape)
            Text(card.description, color = CardBody, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            SpeakerDot(36.dp)
            if (showActions) {
                CardIconButton(Icons.Filled.Edit, "Editar", onEdit, size = 32.dp)
                CardIconButton(Icons.Filled.Delete, "Eliminar", onDelete, size = 32.dp)
            }
        }
    }
}

@Composable
private fun SquareCard(
    card: Card,
    titleColor: Color,
    font: FontFamily,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            CardImageFill(card, Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.5f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f),
                    ),
                ),
            )
            // Una sola fila: el parlante a la izquierda y las acciones a la derecha, sin encimarse
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 8.dp, end = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedIcon(painter = painterResource(R.drawable.ic_volume_up), modifier = Modifier.size(24.dp))
                if (showActions) {
                    Row {
                        PlainIconButton(Icons.Filled.Edit, "Editar", onEdit)
                        PlainIconButton(Icons.Filled.Delete, "Eliminar", onDelete)
                    }
                }
            }
        }
        Text(
            card.title,
            color = titleColor,
            fontFamily = font,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp),
        )
    }
}

/** Imagen que ocupa todo el espacio disponible (para el card cuadrado). */
@Composable
private fun CardImageFill(card: Card, modifier: Modifier = Modifier) {    val bitmap by produceState<ImageBitmap?>(initialValue = null, card.image) {
        value = withContext(Dispatchers.Default) { decodeDataUrl(card.image) }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = card.title,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(18.dp)),
        )
    } else {
        Box(
            modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFF3E6FF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                card.title.take(1).uppercase(),
                color = CardInk,
                fontFamily = FredokaOne,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 40.sp,
            )
        }
    }
}

/** Fondo propio del card: imagen subida por el usuario (data URL o http). */
@Composable
private fun CardBackgroundImage(url: String, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.Default) { decodeDataUrl(url) }
    }
    bitmap?.let {
        Image(
            bitmap = it,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
fun CardImage(card: Card, size: Dp, shape: Shape = RoundedCornerShape(16.dp)) {
    // Decodificar fuera del hilo principal para no trabar el scroll
    val bitmap by produceState<ImageBitmap?>(initialValue = null, card.image) {
        value = withContext(Dispatchers.Default) { decodeDataUrl(card.image) }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = card.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(shape).background(Color.White.copy(alpha = 0.6f)),
        )
    }
}

@Composable
fun CategoryBadge(name: String, modifier: Modifier = Modifier) {
    Text(
        name,
        color = Color(0xFF3B2A52),
        fontFamily = FredokaOne,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        modifier = modifier.background(Sunny, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

@Composable
fun SpeakerDot(size: Dp = 40.dp) {
    Box(Modifier.size(size).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_volume_up),
            contentDescription = "Escuchar",
            tint = Color.White,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

/** Icono suelto sobre la foto: sin círculo de fondo, con contorno para que se lea. */
@Composable
private fun PlainIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
        OutlinedIcon(icon = icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun OutlinedIcon(painter: androidx.compose.ui.graphics.painter.Painter, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Box(modifier) {
        Icon(painter, contentDescription = null, tint = Color.Black.copy(alpha = 0.5f), modifier = Modifier.matchParentSize().offset(0.8.dp, 0.8.dp))
        Icon(painter, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun OutlinedIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, modifier: Modifier = Modifier) {
    Box(modifier) {
        Icon(icon, contentDescription = null, tint = Color.Black.copy(alpha = 0.5f), modifier = Modifier.matchParentSize().offset(0.8.dp, 0.8.dp))
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.matchParentSize())
    }
}

@Composable
fun CardIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, onClick: () -> Unit, size: Dp = 36.dp, iconSize: Dp = 24.dp) {
    IconButton(onClick = onClick, modifier = Modifier.size(size).background(Color.White.copy(alpha = 0.85f), CircleShape)) {
        Icon(icon, contentDescription = contentDescription, tint = Color(0xFF4B3A6B), modifier = Modifier.size(iconSize))
    }
}

@Composable
fun PatternOverlay(kind: String, modifier: Modifier = Modifier) {
    val background = CARD_BACKGROUNDS[kind]
    if (background != null) {
        Image(
            painter = artPainter(background.image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = if (background.atBottom) Alignment.BottomCenter else Alignment.Center,
            alpha = 0.55f,
            modifier = modifier,
        )
        return
    }
    when (kind) {
        "brillo" -> Box(modifier.background(Brush.linearGradient(listOf(Grape.copy(alpha = 0.28f), Color.Transparent))))
        "lunares", "rayas", "cuadros", "nubes" -> Canvas(modifier) {
            // Todo se escala con el tamaño del card para que se note igual en la vista previa y en la lista
            val unit = size.minDimension
            val line = Color(0xFF64748B).copy(alpha = 0.30f)
            when (kind) {
                "lunares" -> {
                    val step = (unit * 0.16f).coerceAtLeast(10f)
                    val radius = step * 0.18f
                    var x = step / 2f
                    while (x < size.width) {
                        var y = step / 2f
                        while (y < size.height) {
                            drawCircle(Color(0xFF64748B).copy(alpha = 0.32f), radius = radius, center = Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
                "rayas" -> {
                    val step = (unit * 0.14f).coerceAtLeast(8f)
                    val stroke = (unit * 0.035f).coerceAtLeast(2f)
                    var x = -size.height
                    while (x < size.width) {
                        drawLine(line, start = Offset(x, size.height), end = Offset(x + size.height, 0f), strokeWidth = stroke)
                        x += step
                    }
                }
                "cuadros" -> {
                    val step = (unit * 0.14f).coerceAtLeast(8f)
                    val stroke = (unit * 0.012f).coerceAtLeast(1.2f)
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
                        y += step
                    }
                }
                "nubes" -> {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Grape.copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.25f),
                            radius = size.width * 0.6f,
                        ),
                        radius = size.width * 0.6f,
                        center = Offset(size.width * 0.2f, size.height * 0.25f),
                    )
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFF80CCE9).copy(alpha = 0.4f), Color.Transparent),
                            center = Offset(size.width * 0.75f, size.height * 0.7f),
                            radius = size.width * 0.6f,
                        ),
                        radius = size.width * 0.6f,
                        center = Offset(size.width * 0.75f, size.height * 0.7f),
                    )
                }
            }
        }
    }
}
