package com.kora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kora.app.data.AppRepository
import com.kora.app.data.Card
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.ui.components.ErrorBox
import com.kora.app.ui.components.LoadingBox
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Orange
import kotlinx.coroutines.launch

@Composable
fun CategoriesScreen(
    repository: AppRepository,
    onOpenCategory: (String, String) -> Unit,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onSettings: () -> Unit,
) {
    var categories by remember { mutableStateOf<List<Category>?>(null) }
    var cards by remember { mutableStateOf<List<Card>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        error = null
        try {
            categories = repository.getCategories()
            cards = repository.getCards()
        } catch (e: Exception) {
            error = e.message ?: "No se pudieron cargar las categorías"
        }
    }

    ScreenScaffold(
        title = "Categorías",
        onMenu = onMenu,
        actions = {
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Configuración", tint = Color.White)
            }
        },
    ) {
        val list = categories
        val all = cards.orEmpty()
        when {
            error != null -> ErrorBox(error!!) { reload++ }
            list == null -> LoadingBox()
            else -> Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(top = 8.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(list, key = { it.id }) { category ->
                        val count = all.count { (it.categoryId.ifBlank { DEFAULT_CATEGORY_ID }) == category.id }
                        CategoryRow(category, count) { onOpenCategory(category.id, category.name) }
                    }
                }
                FloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = Orange,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nueva categoría")
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Nueva categoría") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            runCatching { repository.createCategory(newName) }
                            newName = ""
                            showDialog = false
                            reload++
                        }
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun CategoryRow(category: Category, count: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(category.name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
        Text(
            "$count",
            color = Color(0xFF3B2A52),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.background(Color(0xFFFFD166), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}
