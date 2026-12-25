package com.kora.app.ui.screens

import com.kora.app.ui.theme.KoraThemeSpec
import com.kora.app.ui.theme.KoraThemes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import com.kora.app.ui.components.artPainter
import com.kora.app.ui.components.FOREST_SCENES
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.net.Uri
import com.kora.app.data.AppRepository
import com.kora.app.data.AppSettings
import com.kora.app.data.Card
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.themeBackgroundLabels
import com.kora.app.ui.components.CARD_COLORS
import com.kora.app.ui.components.DESIGN_DESCRIPTIONS
import com.kora.app.ui.components.DESIGN_LABELS
import com.kora.app.ui.components.FrameSwatches
import com.kora.app.ui.components.FONT_LABELS
import com.kora.app.ui.components.KoraCard
import com.kora.app.ui.components.LogoHeart
import com.kora.app.ui.components.PatternOverlay
import com.kora.app.ui.components.PillButton
import com.kora.app.ui.components.ScreenScaffold
import com.kora.app.ui.components.SWATCH_COLORS
import com.kora.app.ui.components.fontOf
import com.kora.app.ui.components.parseColor
import com.kora.app.ui.components.resolveColor
import com.kora.app.ui.components.resolveLogoColor
import com.kora.app.ui.theme.Bubble
import com.kora.app.ui.theme.FredokaOne
import com.kora.app.ui.theme.Grape
import com.kora.app.ui.theme.Ink
import com.kora.app.ui.theme.Panel
import com.kora.app.ui.theme.Mint
import com.kora.app.ui.theme.OnGrape
import com.kora.app.util.createCameraUri
import com.kora.app.util.uriToDataUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: AppSettings,
    repository: AppRepository,
    projectId: String,
    onMenu: () -> Unit,
    onChange: (AppSettings) -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    var cardCount by remember { mutableStateOf<Int?>(null) }
    var categoryCount by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        runCatching { cardCount = repository.getCards().size }
        runCatching { categoryCount = repository.getCategories().size }
    }

    val context = LocalContext.current
    val versionName = remember {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) { uriToDataUrl(context, uri) }
                if (dataUrl != null) onChange(settings.copy(cardBackground = dataUrl))
            }
        }
    }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) { uriToDataUrl(context, uri) }
                if (dataUrl != null) onChange(settings.copy(cardBackground = dataUrl))
            }
        }
    }

    ScreenScaffold(title = "Configuración", onMenu = onMenu) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabButton("👤 Cuenta", selected = tab == 0) { tab = 0 }
                TabButton("🎨 Parámetros", selected = tab == 1) { tab = 1 }
            }

            if (tab == 0) {
                SectionPanel("👋 Usuario") {
                    OutlinedTextField(
                        value = settings.userName,
                        onValueChange = { onChange(settings.copy(userName = it)) },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Hint("Este nombre es el que se saluda en el inicio.")
                }

                SectionPanel("🖌️ Logo") {
                    Hint("Color del logo de Kora (el corazón con el latido) en el Home. Con “Igual que Parámetros” copia el Color del card.")
                    LogoPreview(logoColor = resolveLogoColor(settings.logoColor, resolveLogoColor(settings.cardColor, Grape)))
                    Text(
                        "Igual que Parámetros",
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                            .clickable { onChange(settings.copy(logoColor = settings.cardColor)) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                    PalettePicker(settings.logoColor, vivid = true) { onChange(settings.copy(logoColor = it)) }
                }

                SectionPanel("✨ Tema") {
                    Hint("Cambia el estilo de toda la app: fondo, animales, colores, bordes y fondos de las tarjetas.")
                    ThemeSwatches(settings.theme) { key ->
                        val next = KoraThemes.byKey(key)
                        onChange(
                            settings.copy(
                                theme = key,
                                appScene = next.scenes.lastIndex,
                                cardFrame = next.frame(settings.cardFrame),
                                cardBackground = next.background(settings.cardBackground),
                            )
                        )
                    }
                }

                if (FOREST_SCENES.size > 1) SectionPanel("🌲 Fondo de la app") {
                    Hint("Elige el bosque que se ve detrás de toda la app.")
                    SceneSwatches(settings.appScene) { onChange(settings.copy(appScene = it)) }
                }

                SectionPanel("⚡ Rendimiento") {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Animaciones", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Hint("Si lo apagas, la app va más liviana.")
                        }
                        Switch(
                            checked = settings.animationsEnabled,
                            onCheckedChange = { onChange(settings.copy(animationsEnabled = it)) },
                        )
                    }
                }

                SectionPanel("🔐 Cuenta") {
                    InfoRow("Proyecto", projectId.ifBlank { "Sin configurar" })
                    InfoRow("Región de los datos", "southamerica-east1 (São Paulo)")
                    InfoRow("Sincronización", "Activa (en la nube)", valueColor = Mint)
                    InfoRow("Plan", "Gratuito", last = true)
                }

                SectionPanel("📊 Tus datos") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DataBox(cardCount?.toString() ?: "…", "tarjetas", Grape)
                        DataBox(categoryCount?.toString() ?: "…", "categorías", Bubble)
                    }
                }

                SectionPanel("💜 Acerca de Kora") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Apoyo para terapia de lenguaje y habla",
                            color = Ink.copy(alpha = 0.6f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Versión ${versionName.ifBlank { "1.0" }}",
                            color = Ink.copy(alpha = 0.4f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            } else {
                Text(
                    "Estos ajustes son la plantilla por defecto: se aplican a las tarjetas nuevas. ⚙️ Cada tarjeta ya creada se personaliza desde su lápiz.",
                    color = Ink.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )

                SectionPanel("👀 Vista previa", collapsible = false) {
                    KoraCard(
                        card = DEMO_CARD,
                        categoryName = "Animales",
                        settings = settings,
                        onTap = { KoraTts.speak(DEMO_CARD.title) },
                        onEdit = {},
                        onDelete = {},
                        showActions = false,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }

                SectionPanel("🎨 Color de la tarjeta") {
                    PalettePicker(settings.cardColor) { onChange(settings.copy(cardColor = it)) }
                }

                SectionPanel("🌈 Fondo de la tarjeta") {
                    BackgroundPicker(
                        value = settings.cardBackground,
                        onSelect = { onChange(settings.copy(cardBackground = it)) },
                        onPickImage = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onTakePhoto = {
                            val uri = createCameraUri(context)
                            pendingCameraUri = uri
                            takePhoto.launch(uri)
                        },
                    )
                }

                SectionPanel("🌿 Borde de la tarjeta") {
                    FrameSwatches(settings.cardFrame, labelColor = Ink.copy(alpha = 0.6f)) {
                        onChange(settings.copy(cardFrame = it))
                    }
                }

                SectionPanel("🔤 Tipo de texto") {
                    FontPicker(settings.fontFamily) { onChange(settings.copy(fontFamily = it)) }
                }

                SectionPanel("🗣️ Voz del audio") {
                    VoicePicker(
                        voiceName = settings.voiceName,
                        onSelect = { name ->
                            KoraTts.setVoice(name)
                            onChange(settings.copy(voiceName = name))
                        },
                    )
                }

                SectionPanel("🧩 Diseño de la tarjeta") {
                    DesignPicker(settings) { onChange(settings.copy(cardDesign = it)) }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        color = Ink.copy(alpha = 0.55f),
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun LogoPreview(logoColor: Color) {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(112.dp)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            LogoHeart(
                color = logoColor,
                modifier = Modifier.size(78.dp),
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Ink, last: Boolean = false) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = Ink.copy(alpha = 0.55f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                color = valueColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
        if (!last) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.12f)))
        }
    }
}

@Composable
private fun RowScope.DataBox(value: String, label: String, tint: Color) {
    Column(
        Modifier
            .weight(1f)
            .background(tint.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Ink, fontFamily = FredokaOne, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
        Text(label, color = Ink.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RowScope.TabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) OnGrape else Ink.copy(alpha = 0.6f),
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = Modifier
            .weight(1f)
            .background(
                if (selected) Grape else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

/** Sección tipo acordeón: se abre y se cierra tocando el título (empieza cerrada). */
@Composable
private fun SectionPanel(
    title: String,
    collapsible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(!collapsible) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Panel)
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
            .animateContentSize(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (collapsible) Modifier.clickable { expanded = !expanded } else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                color = Grape,
                fontFamily = FredokaOne,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f),
            )
            if (collapsible) {
                Text("▾", color = Ink.copy(alpha = 0.7f), fontSize = 22.sp, modifier = Modifier.rotate(arrow))
            }
        }
        if (expanded) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) { content() }
        }
    }
}

/** Tarjetas grandes para elegir el tema de la app. */
@Composable
private fun ThemeSwatches(selected: String, onSelect: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Tres por fila en el teléfono y más si la pantalla es ancha
        val columns = (maxWidth / 120.dp).toInt().coerceIn(3, 7)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            KoraThemes.all.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { theme ->
                        ThemeSwatch(theme, isSelected = selected == theme.key, Modifier.weight(1f)) { onSelect(theme.key) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatch(theme: KoraThemeSpec, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    Column(modifier.clickable(onClick = onSelect), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = artPainter(theme.preview),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(
                    if (isSelected) 3.dp else 1.dp,
                    if (isSelected) theme.accent else Color.White.copy(alpha = 0.2f),
                    RoundedCornerShape(18.dp),
                ),
        )
        Text(
            theme.label,
            color = if (isSelected) theme.accentSoft else Ink.copy(alpha = 0.7f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Miniaturas de las escenas de bosque para el fondo de la app. */
@Composable
private fun SceneSwatches(selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FOREST_SCENES.size) { i ->
            val scene = FOREST_SCENES[i]
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(70.dp)) {
                Image(
                    painter = artPainter(scene.thumb),
                    contentDescription = scene.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            if (selected == i) 3.dp else 1.dp,
                            if (selected == i) Grape else Color.White.copy(alpha = 0.2f),
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { onSelect(i) },
                )
                Text(
                    scene.label,
                    color = Ink.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Ink,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
    )
}

@Composable
private fun PalettePicker(selected: String, vivid: Boolean = false, onSelect: (String) -> Unit) {
    val current = if (vivid) resolveLogoColor(selected, Color.White) else resolveColor(selected, Color.White)
    val currentHex = String.format("#%06x", current.toArgb() and 0xFFFFFF)
    var text by remember(selected) { mutableStateOf(currentHex) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Paleta en su fila, de blanco a naranja (como la web)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CARD_COLORS.keys.forEach { key ->
                val swatch = SWATCH_COLORS[key] ?: Color.White
                val isSelected = selected == key
                Box(
                    Modifier
                        .size(40.dp)
                        .background(swatch, CircleShape)
                        .border(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = if (isSelected) Grape else if (key == "blanco") Color.White.copy(alpha = 0.55f) else Color.White,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(key) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(current, RoundedCornerShape(12.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            )
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val value = if (raw.isBlank() || raw.startsWith("#")) raw else "#$raw"
                    text = value
                    parseColor(value)?.let { onSelect(value) }
                },
                singleLine = true,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = Ink),
                modifier = Modifier
                    .width(132.dp)
                    .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            )
            Text(
                if (selected.startsWith("#")) "Color personalizado" else "Elegido de la paleta",
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private val DEMO_CARD = Card(
    id = "demo",
    title = "Gato",
    description = "Un animal que dice miau",
    categoryId = "demo",
)

/** Fondo del card: patrones con vista previa + imagen propia. */
@Composable
private fun BackgroundPicker(value: String, onSelect: (String) -> Unit, onPickImage: () -> Unit, onTakePhoto: () -> Unit) {
    val hasImage = value.startsWith("data:") || value.startsWith("http")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(themeBackgroundLabels(), key = { it.key }) { entry ->
            val selected = !hasImage && value == entry.key
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .size(62.dp, 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(
                            width = if (selected) 3.dp else 2.dp,
                            color = if (selected) Grape else Color.White.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelect(entry.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry.key == "ninguno") {
                        Text("—", color = Ink.copy(alpha = 0.6f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    } else {
                        PatternOverlay(entry.key, Modifier.matchParentSize())
                    }
                }
                Text(entry.value, color = Ink.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "📷 Tomar foto",
            color = Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                .clickable(onClick = onTakePhoto)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
        Text(
            "🖼️ Galería",
            color = Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                .clickable(onClick = onPickImage)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
    Text(
        if (hasImage) "Con imagen propia" else "Sin imagen propia",
        color = Ink.copy(alpha = 0.55f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
    if (hasImage) {
        Text(
            "Quitar imagen",
            color = Bubble,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp).clickable { onSelect("ninguno") },
        )
    }
}

/** Tipo de texto con muestra real en cada tipografía. */
@Composable
private fun FontPicker(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FONT_LABELS.forEach { (key, label) ->
            val isSelected = selected == key
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) Grape.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                    .border(
                        2.dp,
                        if (isSelected) Grape else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(18.dp),
                    )
                    .clickable { onSelect(key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(label, color = Ink.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Perro, gato y luna", color = Ink, fontFamily = fontOf(key), fontSize = 18.sp)
            }
        }
    }
}

/** Voz del audio: voz actual, probar y refrescar. */
@Composable
private fun VoicePicker(voiceName: String, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val voices = KoraTts.options()
    var open by remember { mutableStateOf(false) }

    // Por ahora solo existen las dos voces de Kora: normaliza selecciones
    // antiguas (por ejemplo, una voz del sistema) a mujer u hombre.
    LaunchedEffect(Unit) {
        KoraTts.ensure(context)
        delay(800)
        val normalized = if (voiceName == KoraTts.PIPER_MALE) KoraTts.PIPER_MALE else KoraTts.PIPER_FEMALE
        KoraTts.setVoice(normalized)
        if (normalized != voiceName) onSelect(normalized)
    }

    val current = voices.firstOrNull { it.id == voiceName }
        ?: voices.firstOrNull { it.id == KoraTts.PIPER_FEMALE }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .clickable { open = true }
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            current?.label ?: "Kora · mujer (voz natural)",
            color = Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Text("▾", color = Ink.copy(alpha = 0.6f), fontSize = 16.sp)
    }

    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            "Probar voz 🔊",
            onClick = {
                KoraTts.ensure(context)
                KoraTts.speak("Hola, soy Kora. ¡Vamos a aprender!")
            },
        )
    }
    Hint("2 voces: mujer y hombre · Piper es_ES-sharvard (CC BY 3.0, Univ. de Edimburgo)")

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Elegir voz") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    voices.forEach { voice ->
                        VoiceRow(
                            label = voice.label,
                            selected = voiceName == voice.id ||
                                (voiceName.isBlank() && voice.id == KoraTts.PIPER_FEMALE),
                        ) {
                            onSelect(voice.id)
                            open = false
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Cerrar") }
            },
        )
    }
}

@Composable
private fun VoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) OnGrape else Ink.copy(alpha = 0.75f),
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .background(if (selected) Grape else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

/** Diseño del card: resumen + modal con vista previa de cada diseño. */
@Composable
private fun DesignPicker(settings: AppSettings, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                DESIGN_LABELS[settings.cardDesign] ?: "",
                color = Grape,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
            Text(
                DESIGN_DESCRIPTIONS[settings.cardDesign] ?: "",
                color = Ink.copy(alpha = 0.55f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        PillButton("Elegir diseño", onClick = { open = true })
    }

    if (open) {
        Dialog(onDismissRequest = { open = false }) {
            Surface(shape = RoundedCornerShape(26.dp), color = Color(0xFF2A1740)) {
                Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Elegir diseño 🧩",
                            color = Ink,
                            fontFamily = FredokaOne,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                        )
                        Text(
                            "✕",
                            color = Ink,
                            fontSize = 20.sp,
                            modifier = Modifier.clickable { open = false }.padding(8.dp),
                        )
                    }
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        DESIGN_LABELS.forEach { (key, label) ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = if (settings.cardDesign == key) 0.10f else 0.04f))
                                    .clickable {
                                        onSelect(key)
                                        open = false
                                    }
                                    .padding(12.dp),
                            ) {
                                Text(label, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                Text(
                                    DESIGN_DESCRIPTIONS[key] ?: "",
                                    color = Ink.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                )
                                Spacer(Modifier.size(8.dp))
                                KoraCard(
                                    card = DEMO_CARD,
                                    categoryName = "Animales",
                                    settings = settings.copy(cardDesign = key),
                                    onTap = {},
                                    onEdit = {},
                                    onDelete = {},
                                    showActions = false,
                                    squareFill = 0.6f,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
