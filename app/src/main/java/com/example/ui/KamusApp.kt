package com.example.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import android.net.Uri
import com.example.di.AppContainer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WordDetailScreen
import com.example.ui.theme.KamusTheme
import com.example.ui.vm.LibraryViewModel
import com.example.ui.vm.SearchViewModel
import com.example.ui.vm.SettingsViewModel
import com.example.ui.vm.SimpleViewModelFactory
import com.example.ui.vm.WordDetailViewModel
import kotlinx.coroutines.launch

object Routes {
    const val SEARCH = "search"
    const val BOOKMARKS = "bookmarks"
    const val HISTORY = "history"
    const val ABOUT = "about"
    const val DETAIL_ARG = "entryId"
    const val DETAIL_HW_ARG = "hw"
    const val DETAIL_LANG_ARG = "lang"
    const val DETAIL_PATTERN = "detail/{$DETAIL_ARG}?$DETAIL_HW_ARG={$DETAIL_HW_ARG}&$DETAIL_LANG_ARG={$DETAIL_LANG_ARG}"

    fun detail(entryId: Int, headword: String? = null, lang: Int? = null): String {
        val hwPart = headword?.let { Uri.encode(it) }.orEmpty()
        val langPart = lang ?: -1
        return "detail/$entryId?$DETAIL_HW_ARG=$hwPart&$DETAIL_LANG_ARG=$langPart"
    }
}

@Composable
fun KamusApp(container: AppContainer) {
    val settingsVm: SettingsViewModel = viewModel(
        factory = SimpleViewModelFactory {
            SettingsViewModel(
                prefsStore = container.preferencesStore,
                dictRepo = container.dictionaryRepository,
                packManager = container.packManager,
            )
        },
    )
    val prefs by settingsVm.preferences.collectAsStateWithLifecycle()
    val appStrings = stringsFor(prefs.uiLanguage)

    val searchVm: SearchViewModel = viewModel(
        factory = SimpleViewModelFactory {
            SearchViewModel(
                dictRepo = container.dictionaryRepository,
                userRepo = container.userDataRepository,
                onlineTranslator = container.onlineTranslator,
                ttsManager = container.ttsManager,
            )
        },
    )
    val libraryVm: LibraryViewModel = viewModel(
        factory = SimpleViewModelFactory {
            LibraryViewModel(container.userDataRepository)
        },
    )

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        KamusTheme(themeMode = prefs.themeMode) {
            val navController = rememberNavController()
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            val isOnSearch = currentRoute == Routes.SEARCH

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = isOnSearch,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(280.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFEEF2F5),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_kamus_foreground),
                                        contentDescription = appStrings.appName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Column {
                                    Text(
                                        text = appStrings.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "ID ↔ EN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(12.dp))

                            NavigationDrawerItem(
                                label = { Text(appStrings.navBookmarks) },
                                icon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(Routes.BOOKMARKS)
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    unselectedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier.testTag("drawer_bookmarks_item"),
                            )
                            NavigationDrawerItem(
                                label = { Text(appStrings.navHistory) },
                                icon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(Routes.HISTORY)
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    unselectedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier.testTag("drawer_history_item"),
                            )
                            NavigationDrawerItem(
                                label = { Text(appStrings.navAbout) },
                                icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(Routes.ABOUT)
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    unselectedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier.testTag("drawer_about_item"),
                            )
                        }
                    }
                },
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SEARCH,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200))
                        },
                        exitTransition = {
                            slideOutHorizontally(tween(200)) { -it / 8 } + fadeOut(tween(150))
                        },
                        popEnterTransition = {
                            slideInHorizontally(tween(200)) { -it / 8 } + fadeIn(tween(180))
                        },
                        popExitTransition = {
                            slideOutHorizontally(tween(240)) { it / 4 } + fadeOut(tween(180))
                        },
                    ) {
                        composable(Routes.SEARCH) {
                            SearchScreen(
                                viewModel = searchVm,
                                onOpenMenu = { scope.launch { drawerState.open() } },
                                onOpenEntry = { id -> navController.navigate(Routes.detail(id)) },
                                onOpenRecent = { id, hw, lang ->
                                    navController.navigate(Routes.detail(id, hw, lang))
                                },
                                onToggleTheme = { toDark ->
                                    settingsVm.setThemeMode(
                                        if (toDark) com.example.data.prefs.ThemeMode.DARK
                                        else com.example.data.prefs.ThemeMode.LIGHT,
                                    )
                                },
                                onOpenPackSettings = { navController.navigate(Routes.ABOUT) },
                            )
                        }
                        composable(Routes.BOOKMARKS) {
                            BookmarksScreen(
                                viewModel = libraryVm,
                                onBack = { navController.popBackStack() },
                                onOpenEntry = { id, hw, lang ->
                                    navController.navigate(Routes.detail(id, hw, lang))
                                },
                            )
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(
                                viewModel = libraryVm,
                                onBack = { navController.popBackStack() },
                                onOpenEntry = { id, hw, lang ->
                                    navController.navigate(Routes.detail(id, hw, lang))
                                },
                            )
                        }
                        composable(Routes.ABOUT) {
                            AboutScreen(
                                viewModel = settingsVm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(
                            route = Routes.DETAIL_PATTERN,
                            arguments = listOf(
                                navArgument(Routes.DETAIL_ARG) { type = NavType.IntType },
                                navArgument(Routes.DETAIL_HW_ARG) {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                                navArgument(Routes.DETAIL_LANG_ARG) {
                                    type = NavType.IntType
                                    defaultValue = -1
                                },
                            ),
                        ) { entry ->
                            val entryId = entry.arguments?.getInt(Routes.DETAIL_ARG) ?: return@composable
                            val rawHw = entry.arguments?.getString(Routes.DETAIL_HW_ARG).orEmpty()
                            val rawLang = entry.arguments?.getInt(Routes.DETAIL_LANG_ARG) ?: -1
                            val fallbackHw = rawHw.takeIf { it.isNotBlank() }
                            val fallbackLang = rawLang.takeIf { it == 0 || it == 1 }
                            val detailVm: WordDetailViewModel = viewModel(
                                key = "detail_${entryId}_${rawHw}_$rawLang",
                                factory = SimpleViewModelFactory {
                                    WordDetailViewModel(
                                        entryId = entryId,
                                        dictRepo = container.dictionaryRepository,
                                        userRepo = container.userDataRepository,
                                        ttsManager = container.ttsManager,
                                        fallbackHeadword = fallbackHw,
                                        fallbackLang = fallbackLang,
                                    )
                                },
                            )
                            WordDetailScreen(
                                viewModel = detailVm,
                                onBack = { navController.popBackStack() },
                                onOpenEntry = { targetId ->
                                    navController.navigate(Routes.detail(targetId))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
