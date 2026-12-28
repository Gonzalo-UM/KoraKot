package com.kora.app.ui.screens


import com.kora.app.data.shownIcon
import com.kora.app.data.DEFAULT_SUBCATEGORY_ID
import com.kora.app.data.subcategoryIn
import com.kora.app.data.subcategoriesOf
import com.kora.app.data.Subcategory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.AppRepository
import com.kora.app.data.AppSettings
import com.kora.app.data.Card
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.data.DEFAULT_CATEGORY_NAME
import com.kora.app.data.SettingsStore
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.ErrorBox
import com.kora.app.ui.components.KoraCard
import com.kora.app.ui.components.LoadingBox
import com.kora.app.ui.components.PillButton
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Ink
import kotlinx.coroutines.launch

@Composable
fun CardsScreen(
    categoryId: String,
    categoryName: String,
    initialSubcategory: String?,
    repository: AppRepository,
    settings: AppSettings,
    settingsStore: SettingsStore,
    onMenu: () -> Unit,
    onCategoryEntered: (String) -> Unit,
    onEdit: (String) -> Unit,
    onAdd: (String?) -> Unit,
    onCardTap: (Card) -> Unit = { KoraTts.speak(it.title) },
    favorites: List<String> = emptyList(),
    onToggleFavorite: (String) -> Unit = {},
    onOpenCategory: (Category) -> Unit = {},
    knownCategories: List<Category> = emptyList(),
    knownSubcategories: List<Subcategory> = emptyList(),
) {
    val showAll = categoryId == DEFAULT_CATEGORY_ID
    // Subcategoría elegida (null = todas las de la categoría)
    var selectedSub by remember(categoryId, initialSubcategory) { mutableStateOf(initialSubcategory) }
    // Parten con lo que la app ya conoce, para que las filas de arriba no desaparezcan mientras se consulta
    var categories by remember { mutableStateOf(knownCategories) }
    var subcategories by remember { mutableStateOf(knownSubcategories) }
    var cards by remember { mutableStateOf<List<Card>?>(null) }
    var layout by remember(categoryId) { mutableStateOf(settingsStore.getCategoryLayout(categoryId)) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var cardToDelete by remember { mutableStateOf<Card?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        onCategoryEntered(categoryId)
        error = null
        try {
            cards = repository.getCards()
            categories = repository.getCategories()
            subcategories = repository.getSubcategories()
            // Si la subcategoría elegida desapareció (p. ej. "Otras" al borrar su última tarjeta), volver a "Todas"
            val subs = subcategoriesOf(categoryId, subcategories, cards)
            if (selectedSub != null && subs.none { it.id == selectedSub }) selectedSub = null
        } catch (e: Exception) {
            error = e.message ?: "No se pudieron cargar las tarjetas"
        }
    }

    val visibleSubs = subcategoriesOf(categoryId, subcategories, cards)
    val categoryCards = cards
        ?.filter { showAll || (it.categoryId.ifBlank { DEFAULT_CATEGORY_ID }) == categoryId }
        ?.filter { selectedSub == null || it.subcategoryIn(subcategories) == selectedSub }
        .orEmpty()
    val subName = visibleSubs.firstOrNull { it.id == selectedSub }?.name
    val categoryNames = categories.associate { it.id to it.name }

    val allCategories = listOf(Category(DEFAULT_CATEGORY_ID, DEFAULT_CATEGORY_NAME)) + categories
    val current = allCategories.firstOrNull { it.id == categoryId }
    ScreenScaffold(
        title = "${current?.shownIcon ?: "📁"} ${current?.name ?: categoryName}",
        onMenu = onMenu,
        actions = {
            IconButton(onClick = { onAdd(selectedSub) }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva tarjeta", tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = {
                val next = if (layout == "cuadricula") "lista" else "cuadricula"
                layout = next
                settingsStore.setCategoryLayout(categoryId, next)
            }) {
                LayoutToggleIcon(grid = layout != "cuadricula")
            }
        },
    ) {
        // Categorías arriba (Todo + cada una) para cambiar rápido, y debajo sus subcategorías
        ChipRow(
            selectedIndex = allCategories.indexOfFirst { it.id == categoryId },
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.padding(top = 10.dp),
        ) {
            items(allCategories, key = { "cat-" + it.id }) { category ->
                CategoryChip("${category.shownIcon} ${category.name}", selected = category.id == categoryId) {
                    if (category.id != categoryId) onOpenCategory(category)
                }
            }
        }
        // Subcategorías de la categoría: se cambia de una a otra sin volver al menú
        if (!showAll && (visibleSubs.size > 1 || (visibleSubs.size == 1 && visibleSubs[0].id != DEFAULT_SUBCATEGORY_ID))) {
            ChipRow(
                selectedIndex = visibleSubs.indexOfFirst { it.id == selectedSub } + 1, // la 0 es "Todas"
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                item { CategoryChip("Todas", selected = selectedSub == null) { selectedSub = null } }
                items(visibleSubs, key = { it.id }) { sub ->
                    CategoryChip("${sub.shownIcon} ${sub.name}", selected = selectedSub == sub.id) { selectedSub = sub.id }
                }
            }
        }

        val list = cards
        when {
            error != null -> ErrorBox(error!!) { reload++ }
            list == null -> LoadingBox()
            categoryCards.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Todavía no hay tarjetas aquí.\n¡Crea la primera! ✨",
                        color = Ink.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
            layout == "cuadricula" -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 150.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                gridItems(categoryCards, key = { it.id }) { card ->
                    KoraCard(
                        card = card,
                        categoryName = categoryNames[card.categoryId] ?: DEFAULT_CATEGORY_NAME,
                        settings = settings,
                        onTap = { onCardTap(card) },
                        onEdit = { onEdit(card.id) },
                        onDelete = { cardToDelete = card },
                        favorite = card.id in favorites,
                        onToggleFavorite = { onToggleFavorite(card.id) },
                        designOverride = "cuadrado",
                    )
                }
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(top = 8.dp),
                contentPadding = PaddingValues(bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(categoryCards, key = { it.id }) { card ->
                    KoraCard(
                        card = card,
                        categoryName = categoryNames[card.categoryId] ?: DEFAULT_CATEGORY_NAME,
                        settings = settings,
                        onTap = { onCardTap(card) },
                        onEdit = { onEdit(card.id) },
                        onDelete = { cardToDelete = card },
                        favorite = card.id in favorites,
                        onToggleFavorite = { onToggleFavorite(card.id) },
                        squareFill = 0.5f,
                    )
                }
            }
        }
    }

    cardToDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            title = { Text("¿Eliminar la tarjeta?") },
            text = { Text("¿Seguro que quieres eliminar “${card.title}”? Esta acción no se puede deshacer. 🧹") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { repository.deleteCard(card.id) }
                        cardToDelete = null
                        reload++
                    }
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

/** Icono del botón que alterna lista / cuadrícula (dibujado, sin depender de iconos extra). */
@Composable
private fun LayoutToggleIcon(grid: Boolean) {
    val white = androidx.compose.ui.graphics.Color.White
    Canvas(Modifier.size(22.dp)) {
        val side = size.minDimension
        if (grid) {
            val gap = side * 0.18f
            val cell = (side - gap) / 2f
            for (row in 0..1) {
                for (col in 0..1) {
                    drawRoundRect(
                        color = white,
                        topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(cell * 0.22f),
                    )
                }
            }
        } else {
            val barHeight = side * 0.17f
            val bullet = side * 0.17f
            for (row in 0..2) {
                val y = row * (side - barHeight) / 2f
                drawRoundRect(
                    color = white,
                    topLeft = Offset(0f, y),
                    size = Size(bullet, barHeight),
                    cornerRadius = CornerRadius(barHeight * 0.3f),
                )
                drawRoundRect(
                    color = white,
                    topLeft = Offset(bullet + side * 0.14f, y),
                    size = Size(side - bullet - side * 0.14f, barHeight),
                    cornerRadius = CornerRadius(barHeight * 0.3f),
                )
            }
        }
    }
}
