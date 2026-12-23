package com.vaultclean.storage.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vaultclean.storage.ui.screens.AiOrganizerScreen
import com.vaultclean.storage.ui.screens.CompressionScreen
import com.vaultclean.storage.ui.screens.DashboardScreen
import com.vaultclean.storage.ui.screens.MediaExplorerScreen
import com.vaultclean.storage.ui.screens.SettingsScreen
import com.vaultclean.storage.ui.screens.SwipeTriageScreen
import com.vaultclean.storage.ui.viewmodel.MainViewModel

sealed class NavDestination(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : NavDestination("dashboard", "Home", Icons.Rounded.Dashboard)
    data object Explore : NavDestination("explore", "Explore", Icons.Rounded.PhotoLibrary)
    data object Swipe : NavDestination("swipe", "Swipe", Icons.Rounded.Swipe)
    data object AiSort : NavDestination("ai_sort", "AI Sort", Icons.Rounded.AutoAwesome)
    data object Settings : NavDestination("settings", "Settings", Icons.Rounded.Settings)
    data object Compress : NavDestination("compress", "Compress", Icons.Rounded.PhotoLibrary)
}

private val BottomNavItems = listOf(
    NavDestination.Dashboard,
    NavDestination.Explore,
    NavDestination.Swipe,
    NavDestination.AiSort,
    NavDestination.Settings
)

@Composable
fun VaultCleanApp(
    viewModel: MainViewModel,
    onOpenAllFilesAccess: () -> Unit
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = BottomNavItems.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomNavItems.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavDestination.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onRefresh = viewModel::refreshAllMedia,
                    onOpenSwipe = { navigateTopLevel(NavDestination.Swipe.route) },
                    onOpenAiSort = { navigateTopLevel(NavDestination.AiSort.route) },
                    onOpenQuickTapClean = {
                        if (!state.quickTapDeleteMode) viewModel.toggleQuickTapDeleteMode()
                        navigateTopLevel(NavDestination.Explore.route)
                    },
                    onOpenCompression = { navController.navigate(NavDestination.Compress.route) },
                    onOpenMediaType = { type ->
                        viewModel.setExplorerMediaType(type)
                        navigateTopLevel(NavDestination.Explore.route)
                    },
                    onOpenFolder = { folder ->
                        viewModel.setExplorerMediaType(folder.mediaType)
                        viewModel.setExplorerFolder(folder.bucketId)
                        navigateTopLevel(NavDestination.Explore.route)
                    }
                )
            }

            composable(NavDestination.Explore.route) {
                val filteredItems = remember(
                    state.photos,
                    state.videos,
                    state.documents,
                    state.activeMediaType,
                    state.selectedFolderId,
                    state.activeSmartCategoryFilter,
                    state.activeVideoCategoryFilter,
                    state.activeDocCategoryFilter,
                    state.searchQuery,
                    settings.sortOption,
                    state.aiScan.photoCategories
                ) {
                    viewModel.getFilteredExplorerItems()
                }

                MediaExplorerScreen(
                    state = state,
                    settings = settings,
                    filteredItems = filteredItems,
                    onSelectMediaType = viewModel::setExplorerMediaType,
                    onSelectFolder = viewModel::setExplorerFolder,
                    onClearCategoryFilter = viewModel::clearCategoryFilters,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    onToggleQuickTapDelete = viewModel::toggleQuickTapDeleteMode,
                    onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                    onToggleMarkDelete = viewModel::toggleMarkForDelete,
                    onToggleSelectItem = viewModel::toggleSelection,
                    onSelectAll = viewModel::selectAllVisible,
                    onClearMarks = viewModel::clearAllMarksAndSelections,
                    onDeleteItems = viewModel::requestDeleteItems,
                    onMoveItems = viewModel::moveItemsToFolder,
                    onCompressItems = { items ->
                        viewModel.queueForCompression(items)
                        viewModel.clearAllMarksAndSelections()
                        navController.navigate(NavDestination.Compress.route)
                    },
                    onUpdateLayout = { mode -> viewModel.updateSettings { it.copy(gridLayoutMode = mode) } },
                    onUpdateColumns = { cols -> viewModel.updateSettings { it.copy(gridColumns = cols) } },
                    onUpdateSort = { sort -> viewModel.updateSettings { it.copy(sortOption = sort) } }
                )
            }

            composable(NavDestination.Swipe.route) {
                SwipeTriageScreen(
                    state = state,
                    settings = settings,
                    onChangeScope = viewModel::setSwipeScope,
                    onSwipeDecision = viewModel::onSwipeDecision,
                    onUndo = viewModel::undoLastSwipe,
                    onRemoveFromTrashQueue = viewModel::removeFromSwipeTrashQueue,
                    onConfirmDeleteQueue = viewModel::requestDeleteItems,
                    onMoveSingleItem = { item, folder, removeOrig ->
                        viewModel.moveItemsToFolder(listOf(item), folder, removeOrig)
                    },
                    onCompressSingleItem = { item ->
                        viewModel.queueForCompression(listOf(item))
                        navController.navigate(NavDestination.Compress.route)
                    }
                )
            }

            composable(NavDestination.AiSort.route) {
                AiOrganizerScreen(
                    state = state,
                    onSelectAiFolder = viewModel::setAiScanFolder,
                    onRunAiScan = viewModel::runAiPhotoScan,
                    onOpenPhotoCategory = { cat ->
                        viewModel.openSmartPhotoCategory(cat)
                        navigateTopLevel(NavDestination.Explore.route)
                    },
                    onOpenVideoCategory = { cat ->
                        viewModel.openSmartVideoCategory(cat)
                        navigateTopLevel(NavDestination.Explore.route)
                    },
                    onOpenDocumentCategory = { cat ->
                        viewModel.openSmartDocumentCategory(cat)
                        navigateTopLevel(NavDestination.Explore.route)
                    }
                )
            }

            composable(NavDestination.Compress.route) {
                CompressionScreen(
                    state = state,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onQueueItems = viewModel::queueForCompression,
                    onRemoveFromQueue = viewModel::removeFromCompressionQueue,
                    onStartCompression = viewModel::startCompression
                )
            }

            composable(NavDestination.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onOpenAllFilesAccess = onOpenAllFilesAccess,
                    onClearAiCache = viewModel::clearAiCache
                )
            }
        }
    }
}
