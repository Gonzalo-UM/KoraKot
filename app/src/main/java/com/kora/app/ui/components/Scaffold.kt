package com.kora.app.ui.components

import androidx.compose.ui.draw.clipToBounds
import com.kora.app.ui.theme.KoraThemes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink

/** Alto de la barra superior; las capas decorativas empiezan bajo ella. */
const val TOP_BAR_HEIGHT_DP = 58

/** Deja libres los lados que tapa la muesca del teléfono en horizontal (en vertical no hace nada). */
@Composable
fun Modifier.sideCutoutPadding(): Modifier =
    windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))

/** Barra superior translúcida + área de contenido, igual en todas las pantallas. */
@Composable
fun ScreenScaffold(
    title: String,
    onMenu: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(TOP_BAR_HEIGHT_DP.dp)
                .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
                .background(
                    Brush.horizontalGradient(KoraThemes.current.topBar)
                )
                .sideCutoutPadding()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onMenu != null) {
                IconButton(onClick = onMenu) {
                    Icon(Icons.Filled.Menu, contentDescription = "Abrir menú", tint = Color.White)
                }
            }
            Text(
                title,
                color = Color.White,
                fontFamily = FredokaOne,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
        // El contenido se recorta bajo la barra: nada (ramas, aves, tarjetas al desplazar) la tapa
        Column(Modifier.fillMaxWidth().weight(1f).clipToBounds().sideCutoutPadding()) {
            content()
        }
    }
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text("📡", fontSize = 40.sp)
        Text(message, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Toca para reintentar", color = Ink.copy(alpha = 0.6f), fontSize = 13.sp)
        Box(Modifier.padding(top = 12.dp)) {
            androidx.compose.material3.Button(onClick = onRetry) {
                Text("Reintentar")
            }
        }
    }
}
