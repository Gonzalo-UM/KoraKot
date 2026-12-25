package com.kora.app.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.Card
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.data.DEFAULT_CATEGORY_NAME
import com.kora.app.data.DEFAULT_SUBCATEGORY_ID
import com.kora.app.data.Subcategory
import com.kora.app.data.shownIcon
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
 * las tarjetas viven en las subcategorías. Tocando el ícono se elige otro.
 *
 * Es una lista perezosa (LazyColumn) dentro de un panel de ancho fijo, así se desplaza bien
 * aunque haya muchas categorías abiertas, y deja espacio para la barra de gestos.
 */
@Composable
fun MenuDrawer(
    accountName: String,
    accountEmail: String,
    onSignOut: () -> Unit,
    categories: List<Category>,
    subcategories: List<Subcategory>,
    cards: List<Card>?,
    onThemes: () -> Unit,
    onNavigate: (String) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onDeleteSubcategory: (Category, Subcategory) -> Unit,
    onCategoryIcon: (Category, String) -> Unit,
    onSubcategoryIcon: (Category, Subcategory, String) -> Unit,
) {
    // Qué categorías están abiertas (se recuerda mientras la app está abierta)
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    // Lo que se quiere eliminar, a la espera de confirmación
    var pendingCategory by remember { mutableStateOf<Category?>(null) }
    var pendingSub by remember { mutableStateOf<Pair<Category, Subcategory>?>(null) }
    // A qué se le está cambiando el ícono
    var iconForCategory by remember { mutableStateOf<Category?>(null) }
    var iconForSub by remember { mutableStateOf<Pair<Category, Subcategory>?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    ModalDrawerSheet(
        drawerContainerColor = Night,
        modifier = Modifier.width(320.dp),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item(key = "logo") {
                Text(
                    "Kora",
                    color = GrapeDark,
                    fontFamily = FredokaOne,
                    fontSize = 34.sp,
                    modifier = Modifier.padding(start = 24.dp, top = 32.dp),
                )
                Text(
                    "👤 $accountName",
                    color = Ink,
                    fontFamily = FredokaOne,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 4.dp),
                )
                Text(
                    accountEmail,
                    color = Ink.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 16.dp, bottom = 16.dp),
                )
            }
            item(key = "home") { MenuItem("🏠  Inicio") { onNavigate("home") } }
            item(key = "create") { MenuItem("➕  Crear Card") { onNavigate("edit?categoryId=default") } }
            item(key = "themes") { MenuItem("🎨  Temas", onThemes) }
            item(key = "settings") { MenuItem("⚙️  Configuración") { onNavigate("settings") } }
            item(key = "signout") { MenuItem("🚪  Cerrar sesión") { confirmSignOut = true } }
            item(key = "cards-header") {
                Text(
                    "Cards",
                    color = Ink.copy(alpha = 0.55f),
                    fontFamily = FredokaOne,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
                )
            }

            val all = listOf(Category(DEFAULT_CATEGORY_ID, DEFAULT_CATEGORY_NAME)) + categories
            all.forEach { category ->
                val open = expanded[category.id] == true
                val editable = category.id != DEFAULT_CATEGORY_ID
                item(key = "c-${category.id}") {
                    val arrow by animateFloatAsState(if (open) 90f else 0f, label = "arrow")
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                // "Todo" no tiene subcategorías: abre directo todas las tarjetas
                                if (editable) expanded[category.id] = !open
                                else onNavigate("cards/${category.id}?name=${Uri.encode(category.name)}")
                            }
                            .padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            category.shownIcon,
                            size = 38.dp,
                            onClick = if (editable) ({ iconForCategory = category }) else null,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            category.name,
                            color = Ink,
                            fontFamily = FredokaOne,
                            fontSize = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (editable) {
                            DeleteButton("Eliminar categoría ${category.name}") { pendingCategory = category }
                        }
                        Text("›", color = Ink.copy(alpha = 0.7f), fontSize = 24.sp, modifier = Modifier.padding(start = 4.dp).rotate(if (editable) arrow else 0f))
                    }
                }
                if (open && editable) {
                    items(subcategoriesOf(category.id, subcategories, cards), key = { "s-${category.id}-${it.id}" }) { sub ->
                        val subEditable = editable && sub.id != DEFAULT_SUBCATEGORY_ID
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(subcategoryRoute(category, sub)) }
                                .padding(start = 48.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(
                                sub.shownIcon,
                                size = 32.dp,
                                onClick = if (subEditable) ({ iconForSub = category to sub }) else null,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                sub.name,
                                color = Ink.copy(alpha = 0.85f),
                                fontFamily = FredokaOne,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            )
                            // La "Default" es automática: no se elimina
                            if (subEditable) {
                                DeleteButton("Eliminar subcategoría ${sub.name}") { pendingSub = category to sub }
                            }
                        }
                    }
                }
            }
        }
    }

    iconForCategory?.let { category ->
        IconPickerDialog(
            title = "Ícono de ${category.name}",
            current = category.shownIcon,
            onPick = {
                iconForCategory = null
                onCategoryIcon(category, it)
            },
            onDismiss = { iconForCategory = null },
        )
    }
    iconForSub?.let { (category, sub) ->
        IconPickerDialog(
            title = "Ícono de ${sub.name}",
            current = sub.shownIcon,
            onPick = {
                iconForSub = null
                onSubcategoryIcon(category, sub, it)
            },
            onDismiss = { iconForSub = null },
        )
    }

    pendingCategory?.let { category ->
        val count = cards.orEmpty().count { it.categoryId == category.id }
        ConfirmDeleteDialog(
            title = "¿Eliminar categoría?",
            message = "¿Estás seguro de que deseas eliminar la categoría \"${category.name}\"?" +
                (if (count > 0) "\n\nSus $count tarjetas no se borran: seguirán en «Todo»." else ""),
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
                (if (count > 0) "\n\nSus $count tarjetas no se borran: quedarán en «Otras» dentro de ${category.name}." else ""),
            onConfirm = {
                pendingSub = null
                onDeleteSubcategory(category, sub)
            },
            onDismiss = { pendingSub = null },
        )
    }
    if (confirmSignOut) {
        ConfirmDeleteDialog(
            title = "¿Cerrar sesión?",
            message = "Saldrás de la cuenta de $accountName. Tus tarjetas quedan guardadas y vuelven al entrar de nuevo.",
            confirmLabel = "Sí, salir",
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false },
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
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Sí, eliminar",
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Night,
        titleContentColor = Ink,
        textContentColor = Ink.copy(alpha = 0.85f),
        title = { Text(title, fontFamily = FredokaOne, fontSize = 21.sp) },
        text = { Text(message, fontSize = 16.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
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
