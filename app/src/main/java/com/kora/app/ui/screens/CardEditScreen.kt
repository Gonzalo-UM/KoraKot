package com.kora.app.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import com.kora.app.ui.components.IconPickerDialog
import com.kora.app.ui.components.IconBadge
import com.kora.app.data.shownIcon
import com.kora.app.data.DEFAULT_SUBCATEGORY_ID
import com.kora.app.data.subcategoryIn
import com.kora.app.data.subcategoriesOf
import com.kora.app.data.Subcategory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import com.kora.app.data.AppRepository
import com.kora.app.data.AppSettings
import com.kora.app.data.Card
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.BackgroundSwatches
import com.kora.app.ui.components.DESIGN_LABELS
import com.kora.app.ui.components.FrameSwatches
import com.kora.app.ui.components.KoraCard
import com.kora.app.ui.components.ErrorBox
import com.kora.app.ui.components.LoadingBox
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.OnGrape
import com.kora.app.ui.theme.Panel
import com.kora.app.ui.theme.Orange
import com.kora.app.util.createCameraUri
import com.kora.app.util.decodeDataUrl
import com.kora.app.util.uriToDataUrl
import kotlinx.coroutines.launch

@Composable
fun CardEditScreen(
    cardId: String?,
    defaultCategoryId: String?,
    defaultSubcategoryId: String? = null,
    repository: AppRepository,
    settings: AppSettings,
    onMenu: () -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(defaultCategoryId ?: DEFAULT_CATEGORY_ID) }
    var subcategoryId by remember { mutableStateOf(defaultSubcategoryId ?: DEFAULT_SUBCATEGORY_ID) }
    var subcategories by remember { mutableStateOf<List<Subcategory>>(emptyList()) }
    var allCards by remember { mutableStateOf<List<Card>?>(null) }
    var showNewSubcategory by remember { mutableStateOf(false) }
    // Ícono elegido para la categoría/subcategoría nueva y si el listado está abierto
    var newIcon by remember { mutableStateOf("") }
    var pickingIcon by remember { mutableStateOf(false) }
    var newSubcategoryName by remember { mutableStateOf("") }
    var design by remember { mutableStateOf(settings.cardDesign) }
    var frame by remember { mutableStateOf(settings.cardFrame) }
    var background by remember { mutableStateOf(settings.cardBackground) }
    var cardColor by remember { mutableStateOf<String?>(null) }
    var cardFont by remember { mutableStateOf<String?>(null) }
    var image by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var loading by remember { mutableStateOf(cardId != null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun currentSnapshot(): String =
        listOf(title, description, categoryId, subcategoryId, design, frame, background, image).joinToString("\u0001")

    // Snapshot de referencia para detectar cambios sin guardar. En modo edición se
    // rellena cuando termina de cargar la tarjeta.
    var initialSnapshot by remember { mutableStateOf(if (cardId == null) currentSnapshot() else null) }

    // Gesto/botón "atrás": si hay cambios sin guardar, confirmar antes de salir.
    BackHandler(enabled = initialSnapshot != null && !loading && !saving) {
        if (currentSnapshot() == initialSnapshot) onBack() else showDiscardDialog = true
    }

    LaunchedEffect(reload) {
        error = null
        try {
            categories = repository.getCategories()
            subcategories = repository.getSubcategories()
            allCards = repository.getCards()
            if (cardId != null) {
                val card = allCards?.find { it.id == cardId }
                if (card != null) {
                    title = card.title
                    description = card.description
                    categoryId = card.categoryId.ifBlank { DEFAULT_CATEGORY_ID }
                    subcategoryId = card.subcategoryIn(subcategories)
                    design = card.design ?: settings.cardDesign
                    frame = card.frame ?: settings.cardFrame
                    background = card.background ?: settings.cardBackground
                    cardColor = card.color
                    cardFont = card.fontFamily
                    image = card.image
                }
                initialSnapshot = currentSnapshot()
            }
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar la tarjeta"
        } finally {
            loading = false
        }
    }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            image = uriToDataUrl(context, uri) ?: ""
        }
    }

    // Cámara: se guarda en un archivo temporal y luego se convierte a data URL
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            image = uriToDataUrl(context, uri) ?: ""
        }
    }

    // Fondo propio de la tarjeta: foto de la galería o de la cámara
    val pickBackground = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) uriToDataUrl(context, uri)?.let { background = it }
    }
    var pendingBackgroundUri by remember { mutableStateOf<Uri?>(null) }
    val takeBackground = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingBackgroundUri
        pendingBackgroundUri = null
        if (success && uri != null) uriToDataUrl(context, uri)?.let { background = it }
    }

    ScreenScaffold(
        title = if (cardId == null) "Nueva tarjeta" else "Editar tarjeta",
        onMenu = onMenu,
        actions = {
            TextButton(
                enabled = title.isNotBlank() && !saving && !loading,
                onClick = {
                    scope.launch {
                        saving = true
                        runCatching {
                            if (cardId == null) {
                                repository.createCard(
                                    Card(
                                        title = title.trim(),
                                        description = description.trim(),
                                        image = image,
                                        categoryId = categoryId,
                                        subcategoryId = subcategoryId,
                                        design = design,
                                        frame = frame,
                                        background = background,
                                    ),
                                    settings,
                                )
                            } else {
                                repository.updateCard(
                                    cardId,
                                    mapOf(
                                        "title" to title.trim(),
                                        "description" to description.trim(),
                                        "categoryId" to categoryId,
                                        "subcategoryId" to subcategoryId,
                                        "design" to design,
                                        "frame" to frame,
                                        "background" to background,
                                        "image" to image,
                                    ),
                                )
                            }
                        }
                        KoraTts.speak(title.trim())
                        saving = false
                        onSaved()
                    }
                },
            ) { Text("Guardar", color = Color.White, fontWeight = FontWeight.Bold) }
        },
    ) {
        when {
            error != null -> ErrorBox(error!!) { reload++ }
            loading -> LoadingBox()
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
                    // Recuadro oscuro para leer bien el formulario sobre el fondo ilustrado
                    .background(Panel, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Al abrir el formulario, foco en el título y teclado visible. Va aquí dentro para que
                // el campo ya exista: si las tarjetas estaban en memoria, pedirlo antes cerraba la app.
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                    keyboard?.show()
                }
                // Vista previa con el borde y el fondo elegidos
                KoraCard(
                    card = Card(
                        id = "preview",
                        title = title.ifBlank { "Título" },
                        description = description,
                        image = image,
                        categoryId = categoryId,
                        color = cardColor,
                        background = background,
                        fontFamily = cardFont,
                        design = design,
                        frame = frame,
                    ),
                    categoryName = "",
                    settings = settings,
                    onTap = {},
                    onEdit = {},
                    onDelete = {},
                    showActions = false,
                    squareFill = 0.6f,
                    modifier = Modifier.padding(top = 16.dp),
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Categoría", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                ChipRow(selectedIndex = categories.indexOfFirst { it.id == categoryId }) {
                    items(categories, key = { it.id }) { category ->
                        CategoryChip(
                            name = "${category.shownIcon} ${category.name}",
                            selected = categoryId == category.id,
                            onClick = {
                                categoryId = category.id
                                // Al cambiar de categoría se elige su primera subcategoría
                                subcategoryId = subcategoriesOf(category.id, subcategories, allCards).first().id
                            },
                        )
                    }
                    item {
                        CategoryChip("➕ Nueva", selected = false) { showNewCategory = true }
                    }
                }

                Text("Subcategoría", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val categorySubs = subcategoriesOf(categoryId, subcategories, allCards)
                key(categoryId) { // al cambiar de categoría, la fila de subcategorías empieza de nuevo
                    ChipRow(selectedIndex = categorySubs.indexOfFirst { it.id == subcategoryId }) {
                        items(categorySubs, key = { it.id }) { sub ->
                            CategoryChip(
                                name = "${sub.shownIcon} ${sub.name}",
                                selected = subcategoryId == sub.id,
                                onClick = { subcategoryId = sub.id },
                            )
                        }
                        item {
                            CategoryChip("➕ Nueva", selected = false) { showNewSubcategory = true }
                        }
                    }
                }

                Text("Diseño", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DESIGN_LABELS.keys.toList(), key = { it }) { key ->
                        CategoryChip(
                            name = DESIGN_LABELS[key] ?: key,
                            selected = design == key,
                            onClick = { design = key },
                        )
                    }
                }

                Text("Borde", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                FrameSwatches(frame, labelColor = Ink.copy(alpha = 0.6f)) { frame = it }

                Text("Fondo", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                BackgroundSwatches(background, labelColor = Ink.copy(alpha = 0.6f)) { background = it }
                val ownBackground = background.startsWith("data:") || background.startsWith("http")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryChip("Foto de fondo", selected = false) {
                        val uri = createCameraUri(context)
                        pendingBackgroundUri = uri
                        takeBackground.launch(uri)
                    }
                    CategoryChip("Fondo de galería", selected = false) {
                        pickBackground.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                if (ownBackground) {
                    TextButton(onClick = { background = "ninguno" }) {
                        Text("Quitar fondo propio", color = Ink.copy(alpha = 0.7f))
                    }
                }

                Text("Imagen", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val preview = remember(image) { decodeDataUrl(image) }
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val uri = createCameraUri(context)
                            pendingCameraUri = uri
                            takePhoto.launch(uri)
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.White),
                    ) {
                        Text("📷 Tomar foto")
                    }
                    Button(
                        onClick = {
                            pickImage.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("🖼️ Galería")
                    }
                }
                if (image.isNotEmpty()) {
                    TextButton(onClick = { image = "" }) {
                        Text("Quitar foto", color = Ink.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    if (showNewCategory) {
        AlertDialog(
            onDismissRequest = { showNewCategory = false },
            title = { Text("Nueva categoría") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(newIcon.ifBlank { "📁" }, size = 52.dp) { pickingIcon = true }
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newCategoryName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val created = runCatching { repository.createCategory(newCategoryName, newIcon) }.getOrNull()
                            if (created != null) {
                                categories = categories + created
                                categoryId = created.id
                            }
                            newCategoryName = ""
                            newIcon = ""
                            showNewCategory = false
                        }
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategory = false }) { Text("Cancelar") }
            },
        )
    }

    if (showNewSubcategory) {
        AlertDialog(
            onDismissRequest = { showNewSubcategory = false },
            title = { Text("Nueva subcategoría") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(newIcon.ifBlank { "🏷️" }, size = 52.dp) { pickingIcon = true }
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = newSubcategoryName,
                        onValueChange = { newSubcategoryName = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newSubcategoryName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val created = runCatching { repository.createSubcategory(categoryId, newSubcategoryName, newIcon) }.getOrNull()
                            if (created != null) {
                                subcategories = subcategories + created
                                subcategoryId = created.id
                            }
                            newSubcategoryName = ""
                            newIcon = ""
                            showNewSubcategory = false
                        }
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewSubcategory = false }) { Text("Cancelar") }
            },
        )
    }

    if (pickingIcon) {
        IconPickerDialog(
            title = "Elige un ícono",
            current = newIcon,
            onPick = {
                newIcon = it
                pickingIcon = false
            },
            onDismiss = { pickingIcon = false },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("¿Salir sin guardar?") },
            text = { Text("Se perderán los cambios de esta tarjeta.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) { Text("Salir") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Seguir editando") }
            },
        )
    }
}

@Composable
internal fun CategoryChip(name: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        name,
        color = if (selected) OnGrape else Ink.copy(alpha = 0.75f),
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier
            .background(
                if (selected) Grape else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/**
 * Fila de chips que se desliza hacia el lado y mantiene a la vista el elegido (al medio, si la fila alcanza).
 * [selectedIndex] es su lugar en la fila, o -1 si todavía no aparece.
 */
@Composable
internal fun ChipRow(
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    content: LazyListScope.() -> Unit,
) {
    // Espacio a la izquierda del elegido para que quede al medio (un chip mide unos 110 dp)
    val before = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp.dp / 2 - 55.dp).roundToPx() }
    // Las categorías se cargan con la pantalla ya abierta: al aparecer la elegida, la fila nace en su lugar
    val listState = key(selectedIndex < 0) { rememberLazyListState(selectedIndex.coerceAtLeast(0), -before) }
    LaunchedEffect(selectedIndex, before) { // al elegir otro o al girar la pantalla
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex, -before)
    }
    LazyRow(
        state = listState,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = contentPadding,
        content = content,
    )
}
