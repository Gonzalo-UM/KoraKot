package com.kora.app.ui.components

import com.kora.app.data.DEFAULT_SUBCATEGORY_ID
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.Icons
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.Card
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.data.DEFAULT_CATEGORY_NAME
import com.kora.app.data.Subcategory
import com.kora.app.data.subcategoriesOf
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.GrapeDark
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Night

/** Ruta a las tarjetas de una subcategoría. */
fun subcategoryRoute(category: Category, sub: Subcategory): String =
    "cards/${category.id}?name=${Uri.encode(category.name)}&sub=${sub.id}"

/**
 * Menú lateral (drawer). Cada categoría es un desplegable que muestra sus subcategorías;
 * las tarjetas viven en las subcategorías.
 */
@Composable
fun MenuDrawer(
    categories: List<Category>,
    subcategories: List<Subcategory>,
    cards: List<Card>?,
    onNavigate: (String) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onDeleteSubcategory: (Category, Subcategory) -> Unit,
) {
    // Qué categorías están abiertas (se recuerda mientras la app está abierta)
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    // Lo que se quiere eliminar, a la espera de confirmación
    var pendingCategory by remember { mutableStateOf<Category?>(null) }
    var pendingSub by remember { mutableStateOf<Pair<Category, Subcategory>?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Night)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            "Kora",
            color = GrapeDark,
            fontFamily = FredokaOne,
            fontSize = 34.sp,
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
        val all = listOf(Category(DEFAULT_CATEGORY_ID, DEFAULT_CATEGORY_NAME)) + categories
        all.forEach { category ->
            val open = expanded[category.id] == true
            val arrow by animateFloatAsState(if (open) 90f else 0f, label = "arrow")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded[category.id] = !open }
                    .padding(start = 24.dp, end = 20.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "📁  ${category.name}",
                    color = Ink,
                    fontFamily = FredokaOne,
                    fontSize = 19.sp,
                    modifier = Modifier.weight(1f),
                )
                if (category.id != DEFAULT_CATEGORY_ID) {
                    DeleteButton("Eliminar categoría ${category.name}") { pendingCategory = category }
                }
                Text("›", color = Ink.copy(alpha = 0.7f), fontSize = 24.sp, modifier = Modifier.rotate(arrow))
            }
            AnimatedVisibility(open) {
                Column {
                    subcategoriesOf(category.id, subcategories, cards).forEach { sub ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(subcategoryRoute(category, sub)) }
                                .padding(start = 56.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "•  ${sub.name}",
                                color = Ink.copy(alpha = 0.85f),
                                fontFamily = FredokaOne,
                                fontSize = 17.sp,
                                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            )
                            // La "Default" es automática: no se elimina
                            if (sub.id != DEFAULT_SUBCATEGORY_ID) {
                                DeleteButton("Eliminar subcategoría ${sub.name}") { pendingSub = category to sub }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCategory?.let { category ->
        val count = cards.orEmpty().count { it.categoryId == category.id }
        ConfirmDeleteDialog(
            title = "¿Eliminar categoría?",
            message = "¿Estás seguro de que deseas eliminar la categoría \"${category.name}\"?" +
                (if (count > 0) "\n\nSus $count tarjetas no se borran: pasarán a Default." else ""),
            onConfirm = {
                pendingCategory = null
                onDeleteCategory(category)
            },
            onDismiss = { pendingCategory = null },
        )
    }
    pendingSub?.let { (category, sub) ->
        val count = cards.orEmpty().count { it.categoryId == category.id && it.subcategoryId == sub.id }
        ConfirmDeleteDialog(
            title = "¿Eliminar subcategoría?",
            message = "¿Estás seguro de que deseas eliminar la subcategoría \"${sub.name}\" de ${category.name}?" +
                (if (count > 0) "\n\nSus $count tarjetas no se borran: pasarán a Default dentro de ${category.name}." else ""),
            onConfirm = {
                pendingSub = null
                onDeleteSubcategory(category, sub)
            },
            onDismiss = { pendingSub = null },
        )
    }
}

@Composable
private fun DeleteButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            Icons.Filled.Delete,
            contentDescription = description,
            tint = Ink.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Modal de confirmación que queda sobre toda la app. */
@Composable
private fun ConfirmDeleteDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Night,
        titleContentColor = Ink,
        textContentColor = Ink.copy(alpha = 0.85f),
        title = { Text(title, fontFamily = FredokaOne, fontSize = 21.sp) },
        text = { Text(message, fontSize = 16.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Sí, eliminar", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Ink) }
        },
    )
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
