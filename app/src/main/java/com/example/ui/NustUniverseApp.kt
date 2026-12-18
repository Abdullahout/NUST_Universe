package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.ui.cibo.CiboDetailScreen
import com.example.ui.cibo.CiboListScreen
import com.example.ui.clubs.ClubDetailScreen
import com.example.ui.clubs.ClubsListScreen
import com.example.ui.community.CommunityFeedScreen
import com.example.ui.community.PostDetailScreen
import com.example.ui.components.ContributorPortalSheet
import com.example.ui.components.StatusPill
import com.example.ui.home.HomeScreen
import com.example.ui.marcas.MarcaDetailScreen
import com.example.ui.marcas.MarcasListScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.shuttles.ShuttlesScreen
import com.example.ui.theme.AcademicSlate
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.NustNavy
import com.example.ui.theme.NustNavyDeep
import com.example.ui.theme.NustNavyLight
import com.example.ui.theme.VividEmerald
import com.example.ui.viewmodel.CampusViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.ShuttlesViewModel

object NustRoutes {
    const val FEED = "feed"
    const val POST_DETAIL = "post_detail/{postId}"
    const val SHUTTLES = "shuttles"
    const val CIBO = "cibo"
    const val PROFILE = "profile"
    const val HOME = "home"
    const val CLUBS = "clubs"
    const val MARCAS = "marcas"
    const val CIBO_DETAIL = "cibo_detail/{cafeId}"
    const val CLUB_DETAIL = "club_detail/{clubId}"
    const val MARCA_DETAIL = "marca_detail/{marcaId}"

    fun postDetail(postId: String) = "post_detail/$postId"
    fun ciboDetail(cafeId: String) = "cibo_detail/$cafeId"
    fun clubDetail(clubId: String) = "club_detail/$clubId"
    fun marcaDetail(marcaId: String) = "marca_detail/$marcaId"
}

/**
 * Feature visibility flags. Unfinished tabs (Home, Clubs, Marcas) stay hidden in the public APK
 * while remaining fully preserved in the codebase & backend so they can be restored anytime.
 */
object NustTabVisibility {
    const val FEED = true
    const val SHUTTLES = true
    const val CIBO = true
    const val PROFILE = true
    const val HOME = false
    const val CLUBS = false
    const val MARCAS = false
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val isVisible: Boolean
)

private val AllTabs = listOf(
    TopLevelTab(
        route = NustRoutes.FEED,
        label = "Feed",
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_tab_feed",
        isVisible = NustTabVisibility.FEED
    ),
    TopLevelTab(
        route = NustRoutes.SHUTTLES,
        label = "Shuttles",
        selectedIcon = Icons.Rounded.DirectionsBus,
        unselectedIcon = Icons.Outlined.DirectionsBus,
        testTag = "nav_tab_shuttles",
        isVisible = NustTabVisibility.SHUTTLES
    ),
    TopLevelTab(
        route = NustRoutes.CIBO,
        label = "Cibo",
        selectedIcon = Icons.Rounded.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant,
        testTag = "nav_tab_cibo",
        isVisible = NustTabVisibility.CIBO
    ),
    TopLevelTab(
        route = NustRoutes.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_tab_profile",
        isVisible = NustTabVisibility.PROFILE
    ),
    TopLevelTab(
        route = NustRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home",
        isVisible = NustTabVisibility.HOME
    ),
    TopLevelTab(
        route = NustRoutes.CLUBS,
        label = "Clubs",
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_tab_clubs",
        isVisible = NustTabVisibility.CLUBS
    ),
    TopLevelTab(
        route = NustRoutes.MARCAS,
        label = "Marcas",
        selectedIcon = Icons.Rounded.Place,
        unselectedIcon = Icons.Outlined.Place,
        testTag = "nav_tab_marcas",
        isVisible = NustTabVisibility.MARCAS
    )
)

private val PrimaryTabs = AllTabs.filter { it.isVisible }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NustUniverseApp(
    shuttlesViewModel: ShuttlesViewModel,
    campusViewModel: CampusViewModel,
    communityViewModel: CommunityViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val startRoute = remember { PrimaryTabs.firstOrNull()?.route ?: NustRoutes.FEED }
    val currentRoute = backStackEntry?.destination?.route ?: startRoute
    val isTopLevel = currentRoute in PrimaryTabs.map { it.route }

    val shuttlesState by shuttlesViewModel.uiState.collectAsStateWithLifecycle()
    val communityState by communityViewModel.uiState.collectAsStateWithLifecycle()
    val contributorSession by campusViewModel.contributorSession.collectAsStateWithLifecycle()
    val serverBaseUrl by campusViewModel.serverBaseUrl.collectAsStateWithLifecycle()
    val adminFeedbackKey by campusViewModel.adminFeedbackKey.collectAsStateWithLifecycle()
    val departments by campusViewModel.departments.collectAsStateWithLifecycle()
    val selectedDepartment by campusViewModel.selectedDepartment.collectAsStateWithLifecycle()
    val isSyncing by campusViewModel.isSyncing.collectAsStateWithLifecycle()
    val statusMessage by campusViewModel.statusMessage.collectAsStateWithLifecycle()
    val isAuthenticating by campusViewModel.isAuthenticating.collectAsStateWithLifecycle()
    val authError by campusViewModel.authError.collectAsStateWithLifecycle()

    var showContributorPortal by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            campusViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(communityState.toastMessage) {
        communityState.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            communityViewModel.clearToast()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isTopLevel) {
                    Column(
                        modifier = Modifier.background(
                            Brush.horizontalGradient(
                                colors = listOf(NustNavyDeep, NustNavy, NustNavyLight)
                            )
                        )
                    ) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = "NUST Universe",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            actions = {
                                if (BuildConfig.ENABLE_SELF_UPDATER && communityState.appUpdate.updateAvailable) {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(communityState.appUpdate.downloadUrl))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = CoralFlame,
                                        modifier = Modifier.padding(end = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdate,
                                                contentDescription = "Update",
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }

                                if (currentRoute == NustRoutes.CIBO) {
                                    IconButton(
                                        onClick = { campusViewModel.syncCampusData(silent = false) },
                                        modifier = Modifier.testTag("topbar_sync_button")
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = "Sync campus menus",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }

                                if (BuildConfig.IS_ADMIN_BUILD) {
                                    IconButton(
                                        onClick = {
                                            campusViewModel.clearAuthError()
                                            showContributorPortal = true
                                        },
                                        modifier = Modifier.testTag("topbar_contributor_portal_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(
                                                    color = if (contributorSession != null) {
                                                        AcademicSlate
                                                    } else {
                                                        Color.White.copy(alpha = 0.18f)
                                                    },
                                                    shape = RoundedCornerShape(9.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VerifiedUser,
                                                contentDescription = "Admin Portal",
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                        // Vibrant Coral -> Emerald -> Aqua polish accent trim
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(CoralFlame, VividEmerald, Color(0xFF4FD6E8))
                                    )
                                )
                        )
                    }
                }
            },
            bottomBar = {
                if (isTopLevel && !useNavRail && PrimaryTabs.size > 1) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            PrimaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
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
                if (isTopLevel && useNavRail && PrimaryTabs.size > 1) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startRoute,
                        enterTransition = { fadeIn(animationSpec = tween(200)) },
                        exitTransition = { fadeOut(animationSpec = tween(160)) },
                        modifier = if (currentRoute == NustRoutes.SHUTTLES) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        }
                    ) {
                        composable(NustRoutes.FEED) {
                            CommunityFeedScreen(
                                viewModel = communityViewModel,
                                onOpenPost = { postId ->
                                    navController.navigate(NustRoutes.postDetail(postId))
                                },
                                onRequestSignIn = { navigateToTab(NustRoutes.PROFILE) }
                            )
                        }
                        composable(
                            route = NustRoutes.POST_DETAIL,
                            arguments = listOf(navArgument("postId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(240)) + fadeIn(tween(200))
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220)) + fadeOut(tween(180))
                            }
                        ) { entry ->
                            val postId = entry.arguments?.getString("postId").orEmpty()
                            PostDetailScreen(
                                postId = postId,
                                viewModel = communityViewModel,
                                onBack = { navController.popBackStack() },
                                onRequestSignIn = { navigateToTab(NustRoutes.PROFILE) }
                            )
                        }
                        composable(NustRoutes.SHUTTLES) {
                            ShuttlesScreen(
                                viewModel = shuttlesViewModel,
                                isAdminBuild = BuildConfig.IS_ADMIN_BUILD,
                                onOpenServerSettings = {
                                    if (BuildConfig.IS_ADMIN_BUILD) {
                                        campusViewModel.clearAuthError()
                                        showContributorPortal = true
                                    } else {
                                        navigateToTab(NustRoutes.PROFILE)
                                    }
                                }
                            )
                        }
                        composable(NustRoutes.CIBO) {
                            CiboListScreen(
                                viewModel = campusViewModel,
                                onCafeSelected = { cafeId ->
                                    navController.navigate(NustRoutes.ciboDetail(cafeId))
                                }
                            )
                        }
                        composable(
                            route = NustRoutes.CIBO_DETAIL,
                            arguments = listOf(navArgument("cafeId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(240)) + fadeIn(tween(200))
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220)) + fadeOut(tween(180))
                            }
                        ) { entry ->
                            val cafeId = entry.arguments?.getString("cafeId").orEmpty()
                            CiboDetailScreen(
                                cafeId = cafeId,
                                viewModel = campusViewModel,
                                communityViewModel = communityViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(NustRoutes.PROFILE) {
                            ProfileScreen(
                                viewModel = communityViewModel,
                                onOpenPost = { postId ->
                                    navController.navigate(NustRoutes.postDetail(postId))
                                }
                            )
                        }
                        if (NustTabVisibility.HOME) {
                            composable(NustRoutes.HOME) {
                                HomeScreen(
                                    departments = departments,
                                    selectedDepartment = selectedDepartment,
                                    isAdminBuild = BuildConfig.IS_ADMIN_BUILD,
                                    onSelectDepartment = { campusViewModel.selectDepartment(it) },
                                    onNavigateToShuttles = { navigateToTab(NustRoutes.SHUTTLES) },
                                    onNavigateToCibo = { navigateToTab(NustRoutes.CIBO) },
                                    onNavigateToClubs = { navigateToTab(NustRoutes.CLUBS) },
                                    onNavigateToMarcas = { navigateToTab(NustRoutes.MARCAS) }
                                )
                            }
                        }
                        if (NustTabVisibility.CLUBS) {
                            composable(NustRoutes.CLUBS) {
                                ClubsListScreen(
                                    viewModel = campusViewModel,
                                    onClubSelected = { clubId ->
                                        navController.navigate(NustRoutes.clubDetail(clubId))
                                    }
                                )
                            }
                            composable(
                                route = NustRoutes.CLUB_DETAIL,
                                arguments = listOf(navArgument("clubId") { type = NavType.StringType })
                            ) { entry ->
                                val clubId = entry.arguments?.getString("clubId").orEmpty()
                                ClubDetailScreen(
                                    clubId = clubId,
                                    viewModel = campusViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                        if (NustTabVisibility.MARCAS) {
                            composable(NustRoutes.MARCAS) {
                                MarcasListScreen(
                                    viewModel = campusViewModel,
                                    userLocation = shuttlesState.userLocation,
                                    onMarcaSelected = { marcaId ->
                                        navController.navigate(NustRoutes.marcaDetail(marcaId))
                                    }
                                )
                            }
                            composable(
                                route = NustRoutes.MARCA_DETAIL,
                                arguments = listOf(navArgument("marcaId") { type = NavType.StringType })
                            ) { entry ->
                                val marcaId = entry.arguments?.getString("marcaId").orEmpty()
                                MarcaDetailScreen(
                                    marcaId = marcaId,
                                    viewModel = campusViewModel,
                                    userLocation = shuttlesState.userLocation,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContributorPortal && BuildConfig.IS_ADMIN_BUILD) {
        ContributorPortalSheet(
            session = contributorSession,
            serverBaseUrl = serverBaseUrl,
            adminFeedbackKey = adminFeedbackKey,
            isAdminBuild = BuildConfig.IS_ADMIN_BUILD,
            isAuthenticating = isAuthenticating,
            authError = authError,
            onDismiss = { showContributorPortal = false },
            onSaveServerConfig = { url, adminKey ->
                campusViewModel.saveServerConfigAndSync(url, adminKey)
                showContributorPortal = false
            },
            onSignIn = { email, password ->
                campusViewModel.signInContributor(email, password) {
                    showContributorPortal = false
                }
            },
            onSignOut = {
                campusViewModel.signOutContributor()
                showContributorPortal = false
            },
            onSyncNow = {
                campusViewModel.syncCampusData(silent = false)
                showContributorPortal = false
            }
        )
    }
}
