package com.kora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.Card
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink

/**
 * Barra de frases: las tarjetas que se van tocando se juntan aquí ("Yo" + "quiero" + "agua")
 * y con ▶ se dicen todas seguidas. Tocar una palabra de la barra la quita.
 */
@Composable
fun PhraseBar(
    words: List<Card>,
    onSpeak: () -> Unit,
    onRemoveAt: (Int) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // Siempre a la vista la última palabra agregada
    LaunchedEffect(words.size) { if (words.isNotEmpty()) listState.animateScrollToItem(words.lastIndex) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .background(Color(0xF2241B45), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundAction("▶", Color(0xFF3FA34D), "Decir la frase", size = 56, onClick = onSpeak)
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            itemsIndexed(words) { index, card ->
                Column(
                    Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable { onRemoveAt(index) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CardImage(card, 40.dp, shape = RoundedCornerShape(10.dp))
                    Text(
                        card.title,
                        color = Color(0xFF2D1B4E),
                        fontFamily = FredokaOne,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RoundAction("⌫", Color(0xFFE07A3F), "Borrar la última", size = 40, onClick = onBackspace)
            RoundAction("✕", Color(0xFF8E7FAE), "Borrar la frase", size = 40, onClick = onClear)
        }
    }
}

/** Fila de accesos rápidos del Inicio (favoritas o recientes): tocar = decir y sumar a la frase. */
@Composable
fun QuickCardsRow(title: String, cards: List<Card>, onTap: (Card) -> Unit, modifier: Modifier = Modifier) {
    if (cards.isEmpty()) return
    Column(
        modifier
            .fillMaxWidth()
            .background(Color(0xE6241B45), RoundedCornerShape(22.dp))
            .padding(vertical = 12.dp),
    ) {
        Text(
            title,
            color = Ink,
            fontFamily = FredokaOne,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        LazyRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            items(cards, key = { it.id }) { card ->
                Column(
                    Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.94f))
                        .clickable { onTap(card) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CardImage(card, 72.dp, shape = RoundedCornerShape(14.dp))
                    Text(
                        card.title,
                        color = Color(0xFF2D1B4E),
                        fontFamily = FredokaOne,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundAction(symbol: String, color: Color, description: String, size: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size.dp)
            .background(color, CircleShape)
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = Color.White, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Bold)
    }
}
