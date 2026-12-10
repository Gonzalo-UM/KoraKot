package com.kora.app.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.Category
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.GrapeDark
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night

/** Menú lateral (drawer), como el menú de la app web. */
@Composable
fun MenuDrawer(
    categories: List<Category>,
    onNavigate: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Night)) {
        Text(
            "Kora",
            color = GrapeDark,
            fontFamily = FredokaOne,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 24.dp, top = 32.dp, bottom = 16.dp),
        )

        MenuItem("🏠  Inicio") { onNavigate("home") }
        MenuItem("➕  Crear Card") { onNavigate("edit?categoryId=default") }
        MenuItem("⚙️  Configuración") { onNavigate("settings") }

        Text(
            "Cards",
            color = Ink.copy(alpha = 0.55f),
            fontFamily = FredokaOne,
            fontSize = 16.sp,
            modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
        )
        MenuItem("📁  Default") { onNavigate("cards/default?name=Default") }
        categories.forEach { category ->
            MenuItem("📁  ${category.name}") {
                onNavigate("cards/${category.id}?name=${Uri.encode(category.name)}")
            }
        }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Ink,
        fontFamily = FredokaOne,
        fontSize = 19.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp),
    )
}
