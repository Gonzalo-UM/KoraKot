package com.kora.app.ui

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
import com.kora.app.services.KoraTts
import com.kora.app.ui.components.KoraBackground
import com.kora.app.ui.components.KoraCritters
import com.kora.app.ui.components.MenuDrawer
import com.kora.app.ui.screens.CardEditScreen
import com.kora.app.ui.screens.CardsScreen
import com.kora.app.ui.screens.HomeScreen
import com.kora.app.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun KoraApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember { AppRepository(FirestoreApi(FirestoreConfigLoader.load(context))) }
    val settingsStore = remember { SettingsStore(context) }
    var settings by remember { mutableStateOf(settingsStore.load()) }

    DisposableEffect(context) {
        KoraTts.ensure(context)
        KoraTts.setVoice(settings.voiceName)
        onDispose { KoraTts.shutdown() }
    }

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var menuCategories by remember { mutableStateOf<List<Category>>(emptyList()) }

    LaunchedEffect(Unit) {
        runCatching { menuCategories = repository.getCategories() }
    }

    // Al abrir el menú se refrescan las categorías para que las recién
    // creadas aparezcan sin tener que cerrar y volver a abrir la app.
    val openMenu: () -> Unit = {
        scope.launch { runCatching { menuCategories = repository.getCategories() } }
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
        KoraBackground(animated = settings.animationsEnabled)
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                MenuDrawer(
                    categories = menuCategories,
                    onNavigate = { route ->
                        scope.launch {
                            drawerState.close()
                            navigateTo(route)
                        }
                    },
                )
            },
        ) {
        Box(Modifier.fillMaxSize()) {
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
                    settings = settings,
                )
            }

            composable(
                route = "cards/{categoryId}?name={name}",
                arguments = listOf(
                    navArgument("categoryId") { type = NavType.StringType },
                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val categoryId = entry.arguments?.getString("categoryId") ?: DEFAULT_CATEGORY_ID
                val name = entry.arguments?.getString("name") ?: DEFAULT_CATEGORY_NAME
                CardsScreen(
                    categoryId = categoryId,
                    categoryName = name,
                    repository = repository,
                    settings = settings,
                    settingsStore = settingsStore,
                    onMenu = openMenu,
                    onCategoryEntered = { id ->
                        settings = settings.copy(lastCategoryId = id)
                        settingsStore.save(settings)
                    },
                    onEdit = { cardId -> navController.navigate("edit?cardId=$cardId&categoryId=$categoryId") },
                    onAdd = { navController.navigate("edit?categoryId=$categoryId") },
                )
            }

            composable(
                route = "edit?cardId={cardId}&categoryId={categoryId}",
                arguments = listOf(
                    navArgument("cardId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("categoryId") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                CardEditScreen(
                    cardId = entry.arguments?.getString("cardId"),
                    defaultCategoryId = entry.arguments?.getString("categoryId"),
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
                    onChange = { updated ->
                        settings = updated
                        settingsStore.save(updated)
                    },
                )
            }
        }
            KoraCritters(animated = settings.animationsEnabled)
        }
        }
    }
}
