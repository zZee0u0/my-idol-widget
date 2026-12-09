package com.example

import android.os.Bundle
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.StudioType
import com.example.ui.navigation.CalendarStudioRoute
import com.example.ui.navigation.ClockStudioRoute
import com.example.ui.navigation.CollectionTabRoute
import com.example.ui.navigation.FreeformEditorRoute
import com.example.ui.navigation.HomeTabRoute
import com.example.ui.navigation.IconStudioRoute
import com.example.ui.navigation.PhotoStudioRoute
import com.example.ui.navigation.SettingsTabRoute
import com.example.ui.navigation.StickerStudioRoute
import com.example.ui.navigation.StudioTabRoute
import com.example.ui.navigation.ThemeBuilderRoute
import com.example.ui.navigation.WallpaperStudioRoute
import com.example.ui.navigation.WidgetStudioRoute
import com.example.ui.screens.CalendarStudioScreen
import com.example.ui.screens.ClockStudioScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.FreeformEditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IconStudioScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StickerStudioScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.ThemeBuilderScreen
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.MyIdolWidgetTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()

            MyIdolWidgetTheme(
                themeMode = settings.themeMode,
                useDynamicColor = settings.useDynamicColor
            ) {
                MyIdolWidgetApp(viewModel = viewModel)
            }
        }
    }
}

private data class BottomNavItem<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun MyIdolWidgetApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val allProjects by viewModel.allProjects.collectAsStateWithLifecycle()
    val recentProjects by viewModel.recentProjects.collectAsStateWithLifecycle()
    val widgetBindings by viewModel.widgetBindings.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomItems = listOf(
        BottomNavItem(HomeTabRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavItem(StudioTabRoute, "Studio", Icons.Filled.Brush, Icons.Outlined.Brush, "nav_studio"),
        BottomNavItem(CollectionTabRoute, "My Collection", Icons.Filled.Collections, Icons.Outlined.Collections, "nav_collection"),
        BottomNavItem(SettingsTabRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    val showBottomBar = currentDestination?.let { dest ->
        dest.hasRoute<HomeTabRoute>() ||
            dest.hasRoute<StudioTabRoute>() ||
            dest.hasRoute<CollectionTabRoute>() ||
            dest.hasRoute<SettingsTabRoute>()
    } ?: true

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun openStudio(type: StudioType, projectId: String? = null) {
        val route: Any = when (type) {
            StudioType.PHOTO_LAYOUT -> PhotoStudioRoute(projectId)
            StudioType.FREEFORM -> FreeformEditorRoute(projectId)
            StudioType.WIDGET -> WidgetStudioRoute(projectId)
            StudioType.CLOCK -> ClockStudioRoute(projectId)
            StudioType.CALENDAR -> CalendarStudioRoute(projectId)
            StudioType.ICON_PACK -> IconStudioRoute(projectId)
            StudioType.WALLPAPER -> WallpaperStudioRoute(projectId)
            StudioType.STICKER -> StickerStudioRoute(projectId)
            StudioType.THEME -> ThemeBuilderRoute(projectId)
        }
        navController.navigate(route)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomItems.forEach { item ->
                        val selected = when (item.route) {
                            is HomeTabRoute -> currentDestination?.hasRoute<HomeTabRoute>() == true
                            is StudioTabRoute -> currentDestination?.hasRoute<StudioTabRoute>() == true
                            is CollectionTabRoute -> currentDestination?.hasRoute<CollectionTabRoute>() == true
                            is SettingsTabRoute -> currentDestination?.hasRoute<SettingsTabRoute>() == true
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label, maxLines = 1) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeTabRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<HomeTabRoute> {
                HomeScreen(
                    recentProjects = recentProjects,
                    widgetCount = widgetBindings.size,
                    onOpenStudio = { type, id -> openStudio(type, id) },
                    onViewCollection = {
                        navController.navigate(CollectionTabRoute) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onExploreAllStudios = {
                        navController.navigate(StudioTabRoute) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable<StudioTabRoute> {
                StudioHubScreen(
                    onLaunchStudio = { type -> openStudio(type, null) }
                )
            }

            composable<CollectionTabRoute> {
                CollectionScreen(
                    projects = allProjects,
                    onEditProject = { project -> openStudio(project.type, project.id) },
                    onDuplicateProject = {
                        viewModel.duplicateProject(it)
                        showMessage("Duplicated \"${it.title}\"")
                    },
                    onRenameProject = { id, newName ->
                        viewModel.renameProject(id, newName)
                        showMessage("Renamed to \"$newName\"")
                    },
                    onDeleteProject = { id ->
                        viewModel.deleteProject(id)
                        showMessage("Deleted design")
                    },
                    onCreateNew = { type -> openStudio(type, null) },
                    onPinMessage = { showMessage(it) }
                )
            }

            composable<SettingsTabRoute> {
                SettingsScreen(
                    settings = settings,
                    storageStats = storageStats,
                    activeWidgetBindingsCount = widgetBindings.size,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onDefault24hChange = viewModel::setDefault24Hour,
                    onDefaultWeekStartChange = viewModel::setDefaultWeekStart,
                    onAlignmentGuidesChange = viewModel::setShowAlignmentGuides,
                    onClearCache = {
                        viewModel.clearCache { freed ->
                            showMessage("Cleared ${Formatter.formatShortFileSize(context, freed)} of cache")
                        }
                    },
                    onRefreshStorage = viewModel::refreshStorageStats
                )
            }

            composable<PhotoStudioRoute> { entry ->
                val route = entry.toRoute<PhotoStudioRoute>()
                PhotoStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<FreeformEditorRoute> { entry ->
                val route = entry.toRoute<FreeformEditorRoute>()
                FreeformEditorScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    defaultShowGuides = settings.showAlignmentGuides,
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<WidgetStudioRoute> { entry ->
                val route = entry.toRoute<WidgetStudioRoute>()
                WidgetStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<ClockStudioRoute> { entry ->
                val route = entry.toRoute<ClockStudioRoute>()
                ClockStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    default24Hour = settings.default24HourClock,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<CalendarStudioRoute> { entry ->
                val route = entry.toRoute<CalendarStudioRoute>()
                CalendarStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    defaultWeekStart = settings.defaultWeekStart,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<IconStudioRoute> { entry ->
                val route = entry.toRoute<IconStudioRoute>()
                IconStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<WallpaperStudioRoute> { entry ->
                val route = entry.toRoute<WallpaperStudioRoute>()
                WallpaperStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<StickerStudioRoute> { entry ->
                val route = entry.toRoute<StickerStudioRoute>()
                StickerStudioScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }

            composable<ThemeBuilderRoute> { entry ->
                val route = entry.toRoute<ThemeBuilderRoute>()
                ThemeBuilderScreen(
                    projectId = route.projectId,
                    repository = viewModel.repository,
                    onBack = { navController.popBackStack() },
                    onMessage = {
                        viewModel.refreshStorageStats()
                        showMessage(it)
                    }
                )
            }
        }
    }
}
