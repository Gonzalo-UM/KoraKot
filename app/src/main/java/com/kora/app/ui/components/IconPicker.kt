package com.kora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night

/** Íconos que se pueden elegir para categorías y subcategorías, agrupados por tema. */
val ICON_GROUPS: List<Pair<String, List<String>>> = listOf(
    "Generales" to listOf("📁", "📂", "🗂️", "⭐", "❤️", "🌈", "✨", "🎯", "🏷️", "📌"),
    "Animales" to listOf("🐶", "🐱", "🐭", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🦉", "🦋", "🐝", "🐢", "🐍", "🐠", "🐬", "🐳", "🦕", "🦄", "🐴", "🐘", "🦒"),
    "Comida" to listOf("🍎", "🍌", "🍇", "🍓", "🍉", "🍊", "🍍", "🥕", "🌽", "🥦", "🍞", "🧀", "🥚", "🥛", "🍕", "🍔", "🍟", "🌭", "🍝", "🍚", "🍜", "🥟", "🧇", "🍪", "🍰", "🍦", "🍫", "🥤", "🍽️", "🥣"),
    "Personas" to listOf("👨", "👩", "👧", "👦", "👶", "👵", "👴", "👨‍👩‍👧", "🧑‍🏫", "🧑‍⚕️", "👮", "🤝"),
    "Emociones" to listOf("😀", "😢", "😡", "😴", "😱", "🤒", "😋", "🥰", "😎", "🤔", "😳", "🙏", "👍", "👎", "✋"),
    "Casa" to listOf("🏠", "🛏️", "🚿", "🚽", "🛁", "🧸", "📺", "🛋️", "🪑", "🧺", "💡", "🔑"),
    "Lugares" to listOf("🏫", "🏥", "🏞️", "🏖️", "🛒", "🏪", "⛪", "🎡", "🏟️", "🌳"),
    "Juegos" to listOf("⚽", "🏀", "🎨", "🧩", "🎮", "🎲", "🎵", "🎤", "📚", "✏️", "🎈", "🎁", "🪁", "🎬"),
    "Transporte" to listOf("🚗", "🚌", "🚲", "✈️", "🚂", "🚀", "🚒", "🚑", "⛵", "🛴"),
    "Ropa" to listOf("👕", "👖", "👗", "👟", "🧢", "🧦", "🧥", "🩳"),
    "Naturaleza" to listOf("☀️", "🌙", "☁️", "🌧️", "❄️", "🌸", "🍂", "🔥", "💧", "🌍"),
    "Cuerpo y salud" to listOf("👀", "👂", "👃", "👄", "🦷", "🦶", "💊", "🩹", "🧼", "🪥"),
    "Rutina" to listOf("⏰", "📅", "🌅", "🌃", "🗣️", "💬", "❓", "✅", "❌", "🔢"),
)

/** Ícono dentro de un cuadrito redondeado. Si [onClick] no es nulo, se puede tocar para cambiarlo. */
@Composable
fun IconBadge(icon: String, size: Dp = 36.dp, onClick: (() -> Unit)? = null) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(Ink.copy(alpha = if (onClick != null) 0.12f else 0.06f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, fontSize = (size.value * 0.55f).sp)
    }
}

/** Modal con el listado de íconos para elegir. */
@Composable
fun IconPickerDialog(title: String, current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Night,
        titleContentColor = Ink,
        title = { Text(title, fontFamily = FredokaOne, fontSize = 21.sp) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(48.dp),
                modifier = Modifier.heightIn(max = 440.dp),
            ) {
                ICON_GROUPS.forEach { (group, icons) ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            group,
                            color = Ink.copy(alpha = 0.6f),
                            fontFamily = FredokaOne,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                    }
                    items(icons) { icon ->
                        val selected = icon == current
                        Box(
                            Modifier
                                .padding(3.dp)
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Grape.copy(alpha = 0.45f) else Color.Transparent)
                                .border(if (selected) 2.dp else 0.dp, if (selected) Grape else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { onPick(icon) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(icon, fontSize = 24.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Ink) }
        },
    )
}
