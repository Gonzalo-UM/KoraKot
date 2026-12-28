package com.kora.app.ui

import com.kora.app.ui.components.TOP_BAR_HEIGHT_DP
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import com.kora.app.data.Card
import com.kora.app.data.Subcategory
import com.kora.app.ui.theme.KoraTheme
import com.kora.app.ui.theme.KoraThemes
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kora.app.data.AppRepository
import com.kora.app.data.Category
import com.kora.app.data.DEFAULT_CATEGORY_ID
import com.kora.app.data.DEFAULT_CATEGORY_NAME
import com.kora.app.data.FirestoreApi
import com.kora.app.data.FirestoreConfigLoader
import com.kora.app.data.SettingsStore
import com.kora.app.data.AuthManager
import com.kora.app.data.CardMediaCache
import com.kora.app.data.UserSession
import com.kora.app.ui.screens.LoginScreen
import androidx.compose.runtime.key
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.KoraBackground
import com.kora.app.ui.components.KoraCritters
import com.kora.app.ui.components.KoraFrontOverlay
import com.kora.app.ui.components.KoraMothLayer
import com.kora.app.ui.components.MenuDrawer
import com.kora.app.ui.components.ThemeGallery
import com.kora.app.ui.screens.CardEditScreen
import com.kora.app.ui.screens.CardsScreen
import com.kora.app.ui.screens.HomeScreen
import com.kora.app.ui.screens.SettingsScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kora.app.data.LocalStore
import com.kora.app.ui.components.PhraseBar
import com.kora.app.ui.components.sideCutoutPadding
import com.kora.app.ui.components.withTheme

/** Palabras máximas en la barra de frases. */
private const val MAX_PHRASE_WORDS = 20

/**
 * Raíz de la app: sin sesión muestra el login; con sesión, la app del usuario
 * (sus tarjetas, categorías y ajustes).
 */
@Composable
fun KoraApp() {
    val context = LocalContext.current.applicationContext
    val config = remember { FirestoreConfigLoader.load(context) }
    val auth = remember { AuthManager(context, config) }
    // Cada petición a Firestore lleva el token del usuario (para las reglas de seguridad)
    val api = remember { FirestoreApi(config) { auth.idToken() } }
    var session by remember { mutableStateOf(auth.currentSession()) }

    val current = session
    if (current == null) {
        KoraTheme {
            LoginScreen(
                auth = auth,
                googleWebClientId = config.googleWebClientId,
                onSignedIn = { signed -> session = signed },
            )
        }
    } else {
        // key: al cambiar de usuario se descarta todo el estado del anterior
        key(current.uid) {
            // El tema del usuario va antes de KoraTheme, que toma de él los colores
            val settingsStore = remember {
                SettingsStore(context, current.uid, current.name)
                    .also { KoraThemes.current = KoraThemes.byKey(it.load().theme) }
            }
            KoraTheme {
                KoraMain(
                    session = current,
                    settingsStore = settingsStore,
                    api = api,
                    onSignOut = {
                        auth.signOut()
                        session = null
                    },
                )
            }
        }
    }
}

@Composable
private fun KoraMain(session: UserSession, settingsStore: SettingsStore, api: FirestoreApi, onSignOut: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember {
        AppRepository(api, session.uid, CardMediaCache(context), LocalStore(context, session.uid))
    }
    var settings by remember { mutableStateOf(settingsStore.load()) }
    var choosingTheme by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        KoraTts.ensure(context)
        KoraTts.setVoice(settings.voiceName)
        onDispose { KoraTts.shutdown() }
    }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var menuCategories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var menuSubcategories by remember { mutableStateOf<List<Subcategory>>(emptyList()) }
    var menuCards by remember { mutableStateOf<List<Card>?>(null) }

    // Barra de frases, favoritas y recientes
    val phrase = remember { mutableStateListOf<Card>() }
    var favoriteIds by remember { mutableStateOf(settingsStore.favorites()) }
    var recentIds by remember { mutableStateOf(settingsStore.recents()) }
    val onCardTap: (Card) -> Unit = { card ->
        KoraTts.speak(card.title)
        if (phrase.lastOrNull()?.id != card.id && phrase.size < MAX_PHRASE_WORDS) phrase.add(card)
        recentIds = settingsStore.addRecent(card.id)
    }
    val onToggleFavorite: (String) -> Unit = { id -> favoriteIds = settingsStore.toggleFavorite(id) }
    var offline by remember { mutableStateOf(false) }

    fun refreshMenu() {
        scope.launch { runCatching { menuCategories = repository.getCategories() } }
        scope.launch { runCatching { menuSubcategories = repository.getSubcategories() } }
        scope.launch {
            runCatching { menuCards = repository.getCards() }
            offline = repository.offline
        }
    }

    // Sin internet: cada 20 s se reintenta (así se envían los cambios guardados en cola)
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000)
            offline = repository.offline
            if (offline && System.currentTimeMillis() / 2_000 % 10 == 0L) refreshMenu()
        }
    }

    LaunchedEffect(Unit) {
        refreshMenu()
        // Tarjetas base (Frases): cada usuario recibe su propia copia la primera vez
        val seeded = runCatching { repository.seedBase(settingsStore.seededBase()) }.getOrNull()
        if (seeded != null && (seeded - settingsStore.seededBase()).isNotEmpty()) {
            settingsStore.addSeededBase(seeded)
            refreshMenu()
        }
    }

    // Al abrir el menú se refrescan categorías y subcategorías para que las recién
    // creadas aparezcan sin tener que cerrar y volver a abrir la app.
    val openMenu: () -> Unit = {
        refreshMenu()
        scope.launch { drawerState.open() }
    }

    // Navegación robusta: vuelve a la raíz y agrega la ruta nueva.
    // Sin launchSingleTop/saveState/restoreState, porque el patrón de las
    // categorías (cards/{id}) es el mismo y restauraba la categoría anterior.
    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId)
        }
    }

    Box(Modifier.fillMaxSize()) {
        KoraBackground(animated = settings.animationsEnabled, scene = settings.appScene)
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                MenuDrawer(
                    accountName = session.name,
                    accountEmail = session.email,
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    categories = menuCategories,
                    subcategories = menuSubcategories,
                    cards = menuCards,
                    onThemes = {
                        choosingTheme = true
                        scope.launch { drawerState.close() }
                    },
                    onNavigate = { route ->
                        scope.launch {
                            drawerState.close()
                            navigateTo(route)
                        }
                    },
                    onDeleteCategory = { category ->
                        scope.launch {
                            runCatching { repository.deleteCategory(category.id) }
                            refreshMenu()
                            // Si se estaba viendo esa categoría (o era la última abierta), volver al inicio
                            if (settings.lastCategoryId == category.id) {
                                settings = settings.copy(lastCategoryId = DEFAULT_CATEGORY_ID)
                                settingsStore.save(settings)
                            }
                            if (navController.currentBackStackEntry?.arguments?.getString("categoryId") == category.id) {
                                drawerState.close()
                                navigateTo("home")
                            }
                        }
                    },
                    onCategoryIcon = { category, icon ->
                        // Se actualiza al tiro en el menú y luego se guarda
                        menuCategories = menuCategories.map { if (it.id == category.id) it.copy(icon = icon) else it }
                        scope.launch {
                            runCatching { repository.setCategoryIcon(category.id, icon) }
                            refreshMenu()
                        }
                    },
                    onSubcategoryIcon = { category, sub, icon ->
                        menuSubcategories = menuSubcategories.map {
                            if (it.id == sub.id && it.categoryId == category.id) it.copy(icon = icon) else it
                        }
                        scope.launch {
                            runCatching { repository.setSubcategoryIcon(category.id, sub.id, icon) }
                            refreshMenu()
                        }
                    },
                    onDeleteSubcategory = { category, sub ->
                        scope.launch {
                            runCatching { repository.deleteSubcategory(category.id, sub.id) }
                            refreshMenu()
                            val args = navController.currentBackStackEntry?.arguments
                            if (args?.getString("categoryId") == category.id) {
                                drawerState.close()
                                navigateTo("cards/${category.id}?name=${Uri.encode(category.name)}")
                            }
                        }
                    },
                )
            },
        ) {
        Box(Modifier.fillMaxSize()) {
        // Fauna (luciérnagas, hormigas, polilla) detrás de la UI para no tapar las tarjetas
        KoraCritters(animated = settings.animationsEnabled)
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
        ) {
            composable("home") {
                HomeScreen(
                    onStart = {
                        val lastId = settings.lastCategoryId
                        val catName = menuCategories.firstOrNull { it.id == lastId }?.name
                            ?: DEFAULT_CATEGORY_NAME
                        navController.navigate("cards/$lastId?name=${Uri.encode(catName)}")
                    },
                    onCreate = { navController.navigate("edit?categoryId=default") },
                    onMenu = openMenu,
                    onThemes = { choosingTheme = true },
                    settings = settings,
                    favorites = favoriteIds.mapNotNull { id -> menuCards?.firstOrNull { it.id == id } },
                    recents = recentIds.mapNotNull { id -> menuCards?.firstOrNull { it.id == id } },
                    onCardTap = onCardTap,
                )
            }

            composable(
                route = "cards/{categoryId}?name={name}&sub={sub}",
                arguments = listOf(
                    navArgument("categoryId") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    navArgument("sub") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val categoryId = entry.arguments?.getString("categoryId") ?: DEFAULT_CATEGORY_ID
                val name = entry.arguments?.getString("name") ?: DEFAULT_CATEGORY_NAME
                CardsScreen(
                    categoryId = categoryId,
                    categoryName = name,
                    initialSubcategory = entry.arguments?.getString("sub"),
                    repository = repository,
                    settings = settings,
                    settingsStore = settingsStore,
                    onMenu = openMenu,
                    onCategoryEntered = { id ->
                        settings = settings.copy(lastCategoryId = id)
                        settingsStore.save(settings)
                    },
                    onEdit = { cardId -> navController.navigate("edit?cardId=$cardId&categoryId=$categoryId") },
                    onAdd = { sub -> navController.navigate("edit?categoryId=$categoryId&subcategoryId=${sub ?: ""}") },
                    onCardTap = onCardTap,
                    favorites = favoriteIds,
                    onToggleFavorite = onToggleFavorite,
                    onOpenCategory = { category ->
                        navigateTo("cards/${category.id}?name=${Uri.encode(category.name)}")
                    },
                    knownCategories = menuCategories,
                    knownSubcategories = menuSubcategories,
                )
            }

            composable(
                route = "edit?cardId={cardId}&categoryId={categoryId}&subcategoryId={subcategoryId}",
                arguments = listOf(
                    navArgument("cardId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("categoryId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("subcategoryId") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                CardEditScreen(
                    cardId = entry.arguments?.getString("cardId"),
                    defaultCategoryId = entry.arguments?.getString("categoryId"),
                    defaultSubcategoryId = entry.arguments?.getString("subcategoryId")?.takeIf { it.isNotBlank() },
                    repository = repository,
                    settings = settings,
                    onMenu = openMenu,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    repository = repository,
                    projectId = FirestoreConfigLoader.load(context).projectId,
                    onMenu = openMenu,
                    onThemes = { choosingTheme = true },
                    onChange = { updated ->
                        settings = updated
                        settingsStore.save(updated)
                    },
                )
            }
        }
            // Plantas del frente y aves/polillas en vuelo: solo bajo la barra superior, nunca encima
            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = TOP_BAR_HEIGHT_DP.dp)
                    .clipToBounds(),
            ) {
                KoraFrontOverlay(animated = settings.animationsEnabled)
                KoraMothLayer(animated = settings.animationsEnabled)
            }
            val route = navController.currentBackStackEntryAsState().value?.destination?.route.orEmpty()
            if (phrase.isNotEmpty() && (route == "home" || route.startsWith("cards/"))) {
                PhraseBar(
                    words = phrase,
                    onSpeak = { KoraTts.speak(phrase.joinToString(" ") { it.title }) },
                    onRemoveAt = { index -> if (index in phrase.indices) phrase.removeAt(index) },
                    onBackspace = { if (phrase.isNotEmpty()) phrase.removeAt(phrase.lastIndex) },
                    onClear = { phrase.clear() },
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().sideCutoutPadding().padding(bottom = 10.dp),
                )
            }
        }
        }
        if (choosingTheme) ThemeGallery(
            onPick = { theme ->
                if (theme.key != settings.theme) {
                    KoraThemes.current = theme
                    settings = settings.withTheme(theme)
                    settingsStore.save(settings)
                }
            },
            onClose = { choosingTheme = false },
        )
    }
}
