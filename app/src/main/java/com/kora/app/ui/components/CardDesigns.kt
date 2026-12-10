package com.kora.app.ui.components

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

val BACKGROUND_LABELS = linkedMapOf(
    "ninguno" to "Sin fondo",
    "brillo" to "Brillo",
    "lunares" to "Lunares",
    "rayas" to "Rayas",
    "cuadros" to "Cuadros",
    "nubes" to "Nubes",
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
) {
    val design = designOverride ?: card.design ?: settings.cardDesign
    val backgroundKey = card.background ?: settings.cardBackground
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
                .border(4.dp, Color.White, RoundedCornerShape(28.dp))
                .clickable(onClick = onTap),
        ) {
            if (backgroundKey.startsWith("data:") || backgroundKey.startsWith("http")) {
                CardBackgroundImage(backgroundKey, Modifier.matchParentSize())
            } else {
                PatternOverlay(backgroundKey, modifier = Modifier.matchParentSize())
            }

            when (design) {
                "vertical" -> VerticalCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
                "compacto" -> CompactCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
                "destacado" -> FeaturedCard(card, onEdit, onDelete, showActions)
                "cuadrado" -> SquareCard(card, titleColor, font, onEdit, onDelete, showActions)
                else -> ClassicCard(card, titleColor, bodyColor, font, onEdit, onDelete, showActions)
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
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(card.title, color = titleColor, fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.description, color = bodyColor, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardImage(card, 40.dp, shape = CircleShape)
            Spacer(Modifier.width(8.dp))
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
            OutlinedIcon(
                painter = painterResource(R.drawable.ic_volume_up),
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 9.dp).size(26.dp),
            )
            Row(
                Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showActions) {
                    PlainIconButton(Icons.Filled.Edit, "Editar", onEdit)
                    PlainIconButton(Icons.Filled.Delete, "Eliminar", onDelete)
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
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        OutlinedIcon(icon = icon, contentDescription = contentDescription, modifier = Modifier.size(21.dp))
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
