package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.UiState
import com.example.data.remote.CatalogRepository
import com.example.data.remote.authStateFlow
import com.example.ui.navigation.AdminEditorRoute
import com.example.ui.navigation.AdminRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.MySpaceRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.TitleDetailRoute
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminTitleEditorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MySpaceScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TitleDetailScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.CinePulseTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            CinePulseTheme {
                CinePulseRoot(widthSizeClass = windowSizeClass.widthSizeClass)
            }
        }
    }
}

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun CinePulseRoot(widthSizeClass: WindowWidthSizeClass) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedCinePulseShell(
                user = user,
                useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact,
            )
        }
    }
}

@Composable
private fun AuthenticatedCinePulseShell(
    user: FirebaseUser,
    useNavigationRail: Boolean,
) {
    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = CatalogRepository(db),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "CinePulse Member",
                    userEmail = user.email,
                    isEmailVerified = user.isEmailVerified,
                    userPhotoUrl = user.photoUrl?.toString(),
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val publishedTitlesState by viewModel.publishedTitlesState.collectAsStateWithLifecycle()
    val adminTitlesState by viewModel.adminTitlesState.collectAsStateWithLifecycle()
    val collectionsState by viewModel.curatedCollectionsState.collectAsStateWithLifecycle()
    val adminCollectionsState by viewModel.adminCollectionsState.collectAsStateWithLifecycle()
    val adminRecordsState by viewModel.adminRecordsState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val activeEpisodesState by viewModel.activeEpisodesState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val selectedMediaType by viewModel.selectedMediaType.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = HomeRoute,
                label = "Home",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home",
            ),
            TopLevelDestination(
                route = SearchRoute,
                label = "Search",
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                testTag = "nav_search",
            ),
            TopLevelDestination(
                route = MySpaceRoute,
                label = "My Space",
                selectedIcon = Icons.Filled.Bookmark,
                unselectedIcon = Icons.Outlined.BookmarkBorder,
                testTag = "nav_myspace",
            ),
            TopLevelDestination(
                route = AdminRoute,
                label = "Admin",
                selectedIcon = Icons.Filled.AdminPanelSettings,
                unselectedIcon = Icons.Outlined.AdminPanelSettings,
                testTag = "nav_admin",
            ),
        )
    }

    val showTopLevelChrome = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<SearchRoute>() ||
            dest.hasRoute<MySpaceRoute>() ||
            dest.hasRoute<AdminRoute>()
    } ?: true

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = VoidNavy,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = if (showTopLevelChrome) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showTopLevelChrome && !useNavigationRail) {
                NavigationBar(
                    containerColor = MidnightSlate,
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    topDestinations.forEach { dest ->
                        val selected = when (dest.route) {
                            is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                            is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                            is MySpaceRoute -> currentDestination?.hasRoute<MySpaceRoute>() == true
                            is AdminRoute -> currentDestination?.hasRoute<AdminRoute>() == true
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VoidNavy,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (showTopLevelChrome && useNavigationRail) {
                NavigationRail(containerColor = MidnightSlate) {
                    topDestinations.forEach { dest ->
                        val selected = when (dest.route) {
                            is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                            is SearchRoute -> currentDestination?.hasRoute<SearchRoute>() == true
                            is MySpaceRoute -> currentDestination?.hasRoute<MySpaceRoute>() == true
                            is AdminRoute -> currentDestination?.hasRoute<AdminRoute>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = VoidNavy,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            titlesState = publishedTitlesState,
                            collectionsState = collectionsState,
                            watchlistState = watchlistState,
                            watchHistoryState = watchHistoryState,
                            isAdmin = isAdmin,
                            isMutating = isMutating,
                            onTitleClick = { title ->
                                navController.navigate(TitleDetailRoute(title.id))
                            },
                            onWatchClick = { title, epId ->
                                navController.navigate(PlayerRoute(title.id, epId))
                            },
                            onToggleWatchlist = { title, inList ->
                                viewModel.toggleWatchlist(title.id, inList)
                            },
                            onOpenAdmin = { navigateTopLevel(AdminRoute) },
                            onOpenAddTitle = { navController.navigate(AdminEditorRoute("")) },
                            onSeedCatalog = { viewModel.seedStarterCatalog() },
                        )
                    }

                    composable<SearchRoute> {
                        SearchScreen(
                            titlesState = publishedTitlesState,
                            searchQuery = searchQuery,
                            selectedGenre = selectedGenre,
                            selectedLanguage = selectedLanguage,
                            selectedMediaType = selectedMediaType,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onGenreChange = viewModel::setSelectedGenre,
                            onLanguageChange = viewModel::setSelectedLanguage,
                            onMediaTypeChange = viewModel::setSelectedMediaType,
                            onTitleClick = { title ->
                                navController.navigate(TitleDetailRoute(title.id))
                            },
                        )
                    }

                    composable<MySpaceRoute> {
                        MySpaceScreen(
                            userDisplayName = viewModel.userDisplayName,
                            userEmail = viewModel.userEmail,
                            userPhotoUrl = viewModel.userPhotoUrl,
                            userUid = viewModel.currentUserId,
                            isAdmin = isAdmin,
                            userProfileState = userProfileState,
                            titlesState = publishedTitlesState,
                            watchlistState = watchlistState,
                            watchHistoryState = watchHistoryState,
                            onUpdatePreferredLanguage = viewModel::updatePreferredLanguage,
                            onTitleClick = { title ->
                                navController.navigate(TitleDetailRoute(title.id))
                            },
                            onResumeClick = { title, epId ->
                                navController.navigate(PlayerRoute(title.id, epId))
                            },
                            onOpenAdminStudio = { navigateTopLevel(AdminRoute) },
                        )
                    }

                    composable<AdminRoute> {
                        AdminDashboardScreen(
                            isAdmin = isAdmin,
                            currentUid = viewModel.currentUserId,
                            adminTitlesState = adminTitlesState,
                            adminCollectionsState = adminCollectionsState,
                            adminRecordsState = adminRecordsState,
                            isMutating = isMutating,
                            onAddTitle = { navController.navigate(AdminEditorRoute("")) },
                            onEditTitle = { titleId -> navController.navigate(AdminEditorRoute(titleId)) },
                            onToggleFeatured = viewModel::toggleTitleFeatured,
                            onToggleStatus = viewModel::toggleTitleStatus,
                            onToggleVip = viewModel::toggleTitleVip,
                            onDeleteTitle = { titleId -> viewModel.deleteTitle(titleId) },
                            onSaveCollection = viewModel::saveCuratedCollection,
                            onDeleteCollection = viewModel::deleteCuratedCollection,
                            onGrantAdmin = viewModel::grantAdminAccess,
                            onRevokeAdmin = viewModel::revokeAdminAccess,
                            onSeedCatalog = viewModel::seedStarterCatalog,
                        )
                    }

                    composable<TitleDetailRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<TitleDetailRoute>()
                        val allPublished = (publishedTitlesState as? UiState.Success)?.data ?: emptyList()
                        val allAdmin = (adminTitlesState as? UiState.Success)?.data ?: emptyList()
                        val title = (allPublished + allAdmin).firstOrNull { it.id == args.titleId }
                        val watchlistIds = ((watchlistState as? UiState.Success)?.data ?: emptyList()).map { it.titleId }.toSet()
                        val history = ((watchHistoryState as? UiState.Success)?.data ?: emptyList())
                            .firstOrNull { it.titleId == args.titleId }

                        TitleDetailScreen(
                            title = title,
                            episodesState = activeEpisodesState,
                            isInWatchlist = watchlistIds.contains(args.titleId),
                            watchHistory = history,
                            isAdmin = isAdmin,
                            onLoadEpisodes = viewModel::loadEpisodesForTitle,
                            onBack = { navController.popBackStack() },
                            onWatch = { tId, epId ->
                                navController.navigate(PlayerRoute(tId, epId))
                            },
                            onToggleWatchlist = {
                                viewModel.toggleWatchlist(args.titleId, watchlistIds.contains(args.titleId))
                            },
                            onEditInAdmin = { tId ->
                                navController.navigate(AdminEditorRoute(tId))
                            },
                        )
                    }

                    composable<PlayerRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<PlayerRoute>()
                        val allPublished = (publishedTitlesState as? UiState.Success)?.data ?: emptyList()
                        val allAdmin = (adminTitlesState as? UiState.Success)?.data ?: emptyList()
                        val title = (allPublished + allAdmin).firstOrNull { it.id == args.titleId }
                        val history = ((watchHistoryState as? UiState.Success)?.data ?: emptyList())
                            .firstOrNull { it.titleId == args.titleId }

                        VideoPlayerScreen(
                            title = title,
                            episodeId = args.episodeId,
                            episodesState = activeEpisodesState,
                            watchHistory = history,
                            onLoadEpisodes = viewModel::loadEpisodesForTitle,
                            onSwitchEpisode = { nextEpId ->
                                navController.navigate(PlayerRoute(args.titleId, nextEpId)) {
                                    popUpTo(PlayerRoute(args.titleId, args.episodeId)) { inclusive = true }
                                }
                            },
                            onSaveProgress = viewModel::saveWatchProgress,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable<AdminEditorRoute> { backStackEntry ->
                        val args = backStackEntry.toRoute<AdminEditorRoute>()
                        val allAdmin = (adminTitlesState as? UiState.Success)?.data ?: emptyList()
                        val existing = if (args.titleId.isNotBlank()) {
                            allAdmin.firstOrNull { it.id == args.titleId }
                        } else null

                        AdminTitleEditorScreen(
                            existingTitle = existing,
                            episodesState = activeEpisodesState,
                            isMutating = isMutating,
                            onLoadEpisodes = viewModel::loadEpisodesForTitle,
                            onBack = { navController.popBackStack() },
                            onSaveTitle = viewModel::saveTitle,
                            onSaveEpisode = viewModel::saveEpisode,
                            onDeleteEpisode = viewModel::deleteEpisode,
                        )
                    }
                }
            }
        }
    }
}
