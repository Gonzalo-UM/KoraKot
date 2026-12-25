package com.kora.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.kora.app.data.AppSettings
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.KoraThemeSpec
import com.kora.app.ui.theme.KoraThemes
import com.kora.app.ui.theme.Night
import kotlinx.coroutines.launch

/** Cambia el tema y lleva a él la escena y la apariencia de las tarjetas nuevas. */
fun AppSettings.withTheme(theme: KoraThemeSpec): AppSettings = copy(
    theme = theme.key,
    appScene = theme.scenes.lastIndex,
    cardFrame = theme.frame(cardFrame),
    cardBackground = theme.background(cardBackground),
)

/** Botón de la barra de arriba que abre la galería de temas; muestra el dibujo del que está puesto. */
@Composable
fun ThemesButton(onClick: () -> Unit) {
    Row(
        Modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = artPainter(KoraThemes.current.preview),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape),
        )
        Text("Temas", color = Color.White, fontFamily = FredokaOne, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** Galería con el dibujo de cada tema: tocar uno lo pone y cierra la galería. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeGallery(onPick: (KoraThemeSpec) -> Unit, onClose: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        sheetMaxWidth = 880.dp,
        containerColor = Night,
        contentColor = Ink,
    ) {
        // La hoja es una ventana aparte, que por sí sola pone la hora y la batería en negro
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
        Text(
            "Elige un tema",
            fontFamily = FredokaOne,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Tres por fila en el teléfono y hasta siete a lo ancho: así se ven todos sin deslizar
            val columns = (maxWidth / 110.dp).toInt().coerceIn(3, 7)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(KoraThemes.all, key = { it.key }) { theme ->
                    ThemeSwatch(theme, isSelected = theme.key == KoraThemes.current.key) {
                        onPick(theme)
                        scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatch(theme: KoraThemeSpec, isSelected: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.clip(shape).selectable(isSelected, role = Role.RadioButton, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = artPainter(theme.preview),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.4f)
                .clip(shape)
                .border(
                    if (isSelected) 4.dp else 1.dp,
                    if (isSelected) theme.accent else Color.White.copy(alpha = 0.2f),
                    shape,
                ),
        )
        Text(
            theme.label,
            color = if (isSelected) theme.accentSoft else Ink.copy(alpha = 0.8f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 5.dp),
        )
    }
}
