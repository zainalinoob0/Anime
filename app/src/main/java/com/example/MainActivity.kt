package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.VaultViewModel
import com.example.ui.screens.AddAnimeDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageOrganizerScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.AnimeVaultTheme
import com.example.ui.theme.LocalVaultPalette
import kotlinx.serialization.Serializable

@Serializable data object LibraryRoute
@Serializable data object UpdatesRoute
@Serializable data object DiscoverRoute
@Serializable data class StorageRoute(val tab: Int = 0)
@Serializable data object SettingsRoute
@Serializable data object CalendarRoute
@Serializable data class SeriesDetailRoute(val franchiseId: Long)

private data class TopNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: Any
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val magnetFromIntent = intent?.takeIf { it.action == Intent.ACTION_VIEW && it.data?.scheme == "magnet" }
            ?.dataString
        val app = application as AnimeVaultApp
        setContent {
            val vm: VaultViewModel = viewModel(factory = VaultViewModel.Factory(app.repository))
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(magnetFromIntent) {
                if (!magnetFromIntent.isNullOrBlank()) {
                    vm.addMagnetTask("Captured magnet", magnetFromIntent)
                }
            }

            AnimeVaultTheme(
                themeId = prefs.themeId,
                textScale = prefs.textScale,
                highContrast = prefs.highContrast,
                decorations = prefs.decorations,
                reduceMotion = prefs.reduceMotion
            ) {
                AnimeVaultRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun AnimeVaultRoot(vm: VaultViewModel) {
    val palette = LocalVaultPalette.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()

    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val discoverState by vm.discoverState.collectAsStateWithLifecycle()
    val franchises by vm.franchises.collectAsStateWithLifecycle()
    val allGroups by vm.seriesGroups.collectAsStateWithLifecycle()
    val filteredGroups by vm.filteredLibrary.collectAsStateWithLifecycle()
    val allSeasons by vm.allSeasons.collectAsStateWithLifecycle()
    val watchedDirs by vm.watchedDirs.collectAsStateWithLifecycle()
    val calendarEntries by vm.calendarEntries.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val duplicates by vm.duplicates.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogInitialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    val pendingUpdatesCount = remember(franchises) {
        franchises.count { it.hasNewUpdate && it.updateDisposition == "new" }
    }
    val ownedAnilistIds = remember(franchises) {
        franchises.mapNotNull { it.anilistId }.toSet()
    }

    val topItems = listOf(
        TopNavItem("Library", Icons.Rounded.GridView, Icons.Outlined.GridView, LibraryRoute),
        TopNavItem("Updates", Icons.Rounded.Notifications, Icons.Outlined.Notifications, UpdatesRoute),
        TopNavItem("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, DiscoverRoute),
        TopNavItem("Storage", Icons.Rounded.Folder, Icons.Outlined.Folder, StorageRoute(0)),
        TopNavItem("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, SettingsRoute)
    )

    val isTopLevel = currentRoute.contains("LibraryRoute") ||
        currentRoute.contains("UpdatesRoute") ||
        currentRoute.contains("DiscoverRoute") ||
        currentRoute.contains("StorageRoute") ||
        currentRoute.contains("SettingsRoute") ||
        currentRoute.isEmpty()

    fun isSelected(item: TopNavItem): Boolean = when (item.route) {
        is LibraryRoute -> currentRoute.contains("LibraryRoute") || currentRoute.isEmpty()
        is UpdatesRoute -> currentRoute.contains("UpdatesRoute")
        is DiscoverRoute -> currentRoute.contains("DiscoverRoute")
        is StorageRoute -> currentRoute.contains("StorageRoute")
        is SettingsRoute -> currentRoute.contains("SettingsRoute")
        else -> false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = palette.bgPrimary,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        containerColor = palette.bgCard,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topItems.forEach { item ->
                            val selected = isSelected(item)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(LibraryRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.label == "Updates" && pendingUpdatesCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = palette.accent, contentColor = palette.onAccent) { Text(pendingUpdatesCount.toString()) } }) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.chipText,
                                    selectedTextColor = palette.textPrimary,
                                    indicatorColor = palette.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = palette.bgCard,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        topItems.forEach { item ->
                            val selected = isSelected(item)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(LibraryRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.label == "Updates" && pendingUpdatesCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = palette.accent, contentColor = palette.onAccent) { Text(pendingUpdatesCount.toString()) } }) {
                                            Icon(iconVector, contentDescription = item.label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = item.label)
                                    }
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.chipText,
                                    selectedTextColor = palette.textPrimary,
                                    indicatorColor = palette.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = LibraryRoute) {
                        composable<LibraryRoute> {
                            LibraryScreen(
                                groups = filteredGroups,
                                allGroupsCount = allGroups.size,
                                calendarEntries = calendarEntries,
                                uiState = uiState,
                                preferences = prefs,
                                onSearchChange = vm::updateSearch,
                                onWatchFilterChange = vm::setWatchFilter,
                                onStorageFilterChange = vm::setStorageFilter,
                                onSortChange = vm::setSort,
                                onToggleCompact = { vm.setBoolPref("compact_library", !prefs.compactLibrary) },
                                onRefresh = vm::refreshMetadata,
                                onShiftWeek = vm::shiftWeek,
                                onOpenSeries = { fid -> navController.navigate(SeriesDetailRoute(fid)) },
                                onOpenAddDialog = { addDialogInitialTab = 0; showAddDialog = true },
                                onOpenCalendar = { navController.navigate(CalendarRoute) },
                                onOpenDiscover = {
                                    navController.navigate(DiscoverRoute) {
                                        popUpTo(LibraryRoute) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenImportTxt = { addDialogInitialTab = 2; showAddDialog = true },
                                onOpenStorage = {
                                    navController.navigate(StorageRoute(tab = 1)) {
                                        popUpTo(LibraryRoute) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable<UpdatesRoute> {
                            UpdatesScreen(
                                franchises = franchises,
                                isRefreshing = uiState.isRefreshing,
                                onRefreshMetadata = vm::refreshMetadata,
                                onOpenSeries = { fid -> navController.navigate(SeriesDetailRoute(fid)) },
                                onOpenDiscover = { navController.navigate(DiscoverRoute) },
                                onSetDisposition = vm::setUpdateDisposition,
                                onDismiss = vm::dismissUpdate,
                                onMarkWatched = vm::markWatchedAndClearUpdate
                            )
                        }

                        composable<DiscoverRoute> {
                            DiscoverScreen(
                                state = discoverState,
                                ownedAnilistIds = ownedAnilistIds,
                                preferEnglish = prefs.preferEnglish,
                                onCheckLive = { vm.loadDiscover(forceRefresh = true) },
                                onWindowChange = { up, ann -> vm.updateDiscoverFilters(upcoming = up, announced = ann, page = 1) },
                                onSortChange = { s -> vm.updateDiscoverFilters(sort = s, page = 1) },
                                onGenreChange = { g -> vm.updateDiscoverFilters(genre = g, page = 1) },
                                onThemeChange = { t -> vm.updateDiscoverFilters(theme = t, page = 1) },
                                onFormatChange = { f -> vm.updateDiscoverFilters(format = f, page = 1) },
                                onPageChange = { p -> vm.updateDiscoverFilters(page = p) },
                                onAddToLibrary = { media -> vm.addFromAniList(media, "WATCHING") }
                            )
                        }

                        composable<StorageRoute> { entry ->
                            val args = entry.toRoute<StorageRoute>()
                            StorageOrganizerScreen(
                                deviceStorage = vm.deviceStorage,
                                franchises = franchises,
                                watchedDirs = watchedDirs,
                                duplicates = duplicates,
                                downloads = downloads,
                                isScanning = uiState.isScanningFolder,
                                initialTab = args.tab,
                                onAddAndScanFolder = vm::addAndScanFolder,
                                onRescanFolder = vm::rescanDirectory,
                                onRemoveFolder = vm::removeDirectory,
                                onOpenSeries = { fid -> navController.navigate(SeriesDetailRoute(fid)) },
                                onMarkFilesRemoved = vm::markFranchiseFilesRemoved,
                                onAddMagnet = { t, m, s -> vm.addMagnetTask(t, m, seasonLabel = s) },
                                onDeleteDownload = vm::deleteDownloadTask,
                                onPostMessage = vm::postMessage
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                preferences = prefs,
                                libraryCount = franchises.size,
                                onSetTheme = vm::setTheme,
                                onSetTextScale = vm::setTextScale,
                                onSetBoolPref = vm::setBoolPref,
                                onOpenImportTxt = { addDialogInitialTab = 2; showAddDialog = true },
                                onClearCache = vm::clearDiscoveryCache,
                                onExportJson = vm::buildJsonBackup,
                                onExportCsv = vm::buildCsvExport,
                                onRestoreJson = vm::restoreJsonBackup,
                                onConfigureAdultPassword = vm::configureAdultPassword,
                                onUnlockAdult = vm::unlockAdult,
                                onLockAdult = vm::lockAdult,
                                onPostMessage = vm::postMessage
                            )
                        }

                        composable<CalendarRoute> {
                            CalendarScreen(
                                entries = calendarEntries,
                                onBack = { navController.popBackStack() },
                                onOpenSeries = { fid -> navController.navigate(SeriesDetailRoute(fid)) }
                            )
                        }

                        composable<SeriesDetailRoute> { entry ->
                            val args = entry.toRoute<SeriesDetailRoute>()
                            val franchise = franchises.firstOrNull { it.id == args.franchiseId }
                            val seasons = allSeasons.filter { it.franchiseId == args.franchiseId }
                            val genres = remember(franchise?.genres) {
                                franchise?.genres?.let { vm.repository.parseGenres(it) }.orEmpty()
                            }
                            SeriesDetailScreen(
                                franchise = franchise,
                                seasons = seasons,
                                allFranchises = franchises,
                                genres = genres,
                                decodeVideos = vm.repository::decodeVideos,
                                aniListResults = uiState.aniListSearchResults,
                                isSearchingAniList = uiState.isSearchingAniList,
                                aniListError = uiState.aniListSearchError,
                                onBack = { navController.popBackStack() },
                                onUpdateWatchStatus = { vm.updateWatchStatus(args.franchiseId, it) },
                                onUpdateRating = { vm.updateRating(args.franchiseId, it) },
                                onUpdateNotes = { vm.updateNotes(args.franchiseId, it) },
                                onUpdateTitle = { vm.updateTitle(args.franchiseId, it) },
                                onDelete = { vm.deleteFranchise(args.franchiseId) { navController.popBackStack() } },
                                onMarkSeasonRemoved = vm::markSeasonRemoved,
                                onUpdateSeasonNumber = vm::updateSeasonNumber,
                                onAddSeason = { num, title, type, eps -> vm.addSeason(args.franchiseId, num, title, type, eps) },
                                onRecordPlayback = { ep -> vm.recordPlayback(args.franchiseId, ep) },
                                onSearchAniList = vm::searchAniList,
                                onRematch = { media, done -> vm.rematchFranchise(args.franchiseId, media, done) },
                                onGroupWith = { targetId -> vm.groupWithSeries(args.franchiseId, targetId) },
                                onRefreshUpdates = vm::refreshMetadata,
                                onPostMessage = vm::postMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAnimeDialog(
            initialTab = addDialogInitialTab,
            searchResults = uiState.aniListSearchResults,
            isSearching = uiState.isSearchingAniList,
            searchError = uiState.aniListSearchError,
            preferEnglish = prefs.preferEnglish,
            onDismiss = { showAddDialog = false; vm.clearAniListSearch() },
            onSearchAniList = vm::searchAniList,
            onAddAniList = { media -> vm.addFromAniList(media, "WATCHING") },
            onAddCustom = { title, status, rating, notes, format ->
                vm.addCustomEntry(title, status, rating, notes, format, emptyList())
            },
            onImportTxt = { text -> vm.importWatchedTxt(text) }
        )
    }
}
