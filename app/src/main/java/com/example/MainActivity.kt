package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.UserPreferencesState
import com.example.ui.components.EldoraxBottomBarWithBridgeFab
import com.example.ui.components.EldoraxDrawerOverlay
import com.example.ui.components.EldoraxRoutes
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.screens.achievements.AchievementsScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.AuthViewModel
import com.example.ui.screens.game.GameScreen
import com.example.ui.screens.game.GameViewModel
import com.example.ui.screens.history.HistoryDetailScreen
import com.example.ui.screens.history.HistoryListScreen
import com.example.ui.screens.history.HistoryViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.learn.LearnScreen
import com.example.ui.screens.learn.LearnViewModel
import com.example.ui.screens.live.LiveSessionScreen
import com.example.ui.screens.live.LiveSessionViewModel
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.EldoraxPlusTheme
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as EldoraxApp).container

        setContent {
            val prefs by appContainer.prefsRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val isAuthenticated by appContainer.authRepository.isAuthenticated
                .collectAsStateWithLifecycle()

            val currentPrefs = prefs ?: UserPreferencesState()
            val isDark = when (currentPrefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.AUTO -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            EldoraxPlusTheme(
                themeMode = currentPrefs.themeMode,
                reduceMotion = currentPrefs.reduceMotion
            ) {
                if (prefs == null) {
                    MidnightAmbientBackground {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SkyCyan)
                        }
                    }
                } else {
                    EldoraxRootNavigation(
                        container = appContainer,
                        prefs = currentPrefs,
                        isAuthenticated = isAuthenticated
                    )
                }
            }
        }
    }
}

@Composable
private fun EldoraxRootNavigation(
    container: com.example.data.AppContainer,
    prefs: UserPreferencesState,
    isAuthenticated: Boolean
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var isDrawerOpen by remember { mutableStateOf(false) }

    val startDestination = remember {
        when {
            isAuthenticated -> EldoraxRoutes.ROUTE_HOME
            prefs.hasCompletedOnboarding -> EldoraxRoutes.ROUTE_AUTH
            else -> EldoraxRoutes.ROUTE_ONBOARDING
        }
    }

    // Automatically react to auth state changes (sign in, sign out, session expiry)
    LaunchedEffect(isAuthenticated) {
        val routeNow = navController.currentBackStackEntry?.destination?.route
        if (isAuthenticated) {
            if (routeNow == EldoraxRoutes.ROUTE_AUTH || routeNow == EldoraxRoutes.ROUTE_ONBOARDING) {
                navController.navigate(EldoraxRoutes.ROUTE_HOME) {
                    popUpTo(0) { inclusive = true }
                }
            }
        } else {
            if (routeNow != null &&
                routeNow != EldoraxRoutes.ROUTE_AUTH &&
                routeNow != EldoraxRoutes.ROUTE_ONBOARDING
            ) {
                val target = if (prefs.hasCompletedOnboarding) {
                    EldoraxRoutes.ROUTE_AUTH
                } else {
                    EldoraxRoutes.ROUTE_ONBOARDING
                }
                navController.navigate(target) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    val showBottomBar = isAuthenticated && currentRoute in setOf(
        EldoraxRoutes.ROUTE_HOME,
        EldoraxRoutes.ROUTE_LEARN,
        EldoraxRoutes.ROUTE_GAME,
        EldoraxRoutes.ROUTE_PROFILE
    )

    val animDuration = if (prefs.reduceMotion) 0 else 260

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = {
                if (prefs.reduceMotion) fadeIn(tween(0))
                else fadeIn(tween(animDuration)) + slideInHorizontally(tween(animDuration)) { it / 12 }
            },
            exitTransition = {
                if (prefs.reduceMotion) fadeOut(tween(0))
                else fadeOut(tween(animDuration))
            },
            popEnterTransition = {
                if (prefs.reduceMotion) fadeIn(tween(0))
                else fadeIn(tween(animDuration)) + slideInHorizontally(tween(animDuration)) { -it / 12 }
            },
            popExitTransition = {
                if (prefs.reduceMotion) fadeOut(tween(0))
                else fadeOut(tween(animDuration)) + slideOutHorizontally(tween(animDuration)) { it / 12 }
            }
        ) {
            composable(EldoraxRoutes.ROUTE_ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        scope.launch {
                            container.prefsRepository.setOnboardingCompleted(true)
                            navController.navigate(EldoraxRoutes.ROUTE_AUTH) {
                                popUpTo(EldoraxRoutes.ROUTE_ONBOARDING) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(EldoraxRoutes.ROUTE_AUTH) {
                val authVm: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(container.authRepository)
                )
                AuthScreen(
                    viewModel = authVm,
                    onReplayIntro = {
                        navController.navigate(EldoraxRoutes.ROUTE_ONBOARDING)
                    }
                )
            }

            composable(EldoraxRoutes.ROUTE_HOME) {
                val homeVm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        container.profileRepository,
                        container.sessionRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                HomeScreen(
                    viewModel = homeVm,
                    onOpenDrawer = { isDrawerOpen = true },
                    onOpenNotifications = { navController.navigate(EldoraxRoutes.ROUTE_NOTIFICATIONS) },
                    onOpenAchievements = { navController.navigate(EldoraxRoutes.ROUTE_ACHIEVEMENTS) },
                    onOpenHistory = { navController.navigate(EldoraxRoutes.ROUTE_HISTORY) },
                    onOpenLiveSession = { scenarioId, initialPhrase ->
                        navController.navigate(EldoraxRoutes.liveSession(scenarioId, initialPhrase))
                    },
                    onOpenGame = {
                        navController.navigate(EldoraxRoutes.ROUTE_GAME) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenLearn = {
                        navController.navigate(EldoraxRoutes.ROUTE_LEARN) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenSessionDetail = { sessionId ->
                        navController.navigate(EldoraxRoutes.historyDetail(sessionId))
                    }
                )
            }

            composable(EldoraxRoutes.ROUTE_LEARN) {
                val learnVm: LearnViewModel = viewModel(
                    factory = LearnViewModel.Factory(
                        container.learnGameRepository,
                        container.translationRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                LearnScreen(
                    viewModel = learnVm,
                    onOpenDrawer = { isDrawerOpen = true },
                    onSignPhraseInLive = { phrase ->
                        navController.navigate(EldoraxRoutes.liveSession(scenarioId = null, phrase = phrase))
                    }
                )
            }

            composable(EldoraxRoutes.ROUTE_GAME) {
                val gameVm: GameViewModel = viewModel(
                    factory = GameViewModel.Factory(
                        container.learnGameRepository,
                        container.translationRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                GameScreen(viewModel = gameVm)
            }

            composable(EldoraxRoutes.ROUTE_PROFILE) {
                val profileVm: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.Factory(
                        container.profileRepository,
                        container.authRepository,
                        container.translationRepository,
                        container.prefsRepository
                    )
                )
                val homeVm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        container.profileRepository,
                        container.sessionRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                ProfileScreen(
                    viewModel = profileVm,
                    homeViewModel = homeVm,
                    onOpenDrawer = { isDrawerOpen = true },
                    onOpenSettings = { navController.navigate(EldoraxRoutes.ROUTE_SETTINGS) },
                    onOpenAchievements = { navController.navigate(EldoraxRoutes.ROUTE_ACHIEVEMENTS) },
                    onOpenHistory = { navController.navigate(EldoraxRoutes.ROUTE_HISTORY) }
                )
            }

            composable(EldoraxRoutes.ROUTE_SETTINGS) {
                val profileVm: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.Factory(
                        container.profileRepository,
                        container.authRepository,
                        container.translationRepository,
                        container.prefsRepository
                    )
                )
                SettingsScreen(
                    viewModel = profileVm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(EldoraxRoutes.ROUTE_ACHIEVEMENTS) {
                val homeVm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        container.profileRepository,
                        container.sessionRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                AchievementsScreen(
                    homeViewModel = homeVm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(EldoraxRoutes.ROUTE_NOTIFICATIONS) {
                val homeVm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(
                        container.profileRepository,
                        container.sessionRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                NotificationsScreen(
                    homeViewModel = homeVm,
                    onBack = { navController.popBackStack() },
                    onNavigateRoute = { target ->
                        navController.navigate(target) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = EldoraxRoutes.ROUTE_LIVE_SESSION_PATTERN,
                arguments = listOf(
                    navArgument("scenario") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("phrase") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
                enterTransition = {
                    if (prefs.reduceMotion) fadeIn(tween(0))
                    else slideInVertically(tween(300)) { it / 4 } + fadeIn(tween(300))
                },
                exitTransition = {
                    if (prefs.reduceMotion) fadeOut(tween(0))
                    else slideOutVertically(tween(260)) { it / 4 } + fadeOut(tween(260))
                }
            ) { backStackEntry ->
                val scenarioArg = backStackEntry.arguments?.getString("scenario")
                val phraseArg = backStackEntry.arguments?.getString("phrase")
                val liveVm: LiveSessionViewModel = viewModel(
                    factory = LiveSessionViewModel.Factory(
                        container.translationRepository,
                        container.sessionRepository,
                        container.prefsRepository,
                        container.enhancementsRepository,
                        container.wavAudioRecorder,
                        container.audioPlaybackManager
                    )
                )
                LiveSessionScreen(
                    viewModel = liveVm,
                    initialScenarioId = scenarioArg,
                    initialPhrase = phraseArg,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(EldoraxRoutes.ROUTE_HISTORY) {
                val historyVm: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(
                        container.sessionRepository,
                        container.translationRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                HistoryListScreen(
                    viewModel = historyVm,
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { sessionId ->
                        navController.navigate(EldoraxRoutes.historyDetail(sessionId))
                    }
                )
            }

            composable(
                route = EldoraxRoutes.ROUTE_HISTORY_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getString("sessionId").orEmpty()
                val historyVm: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(
                        container.sessionRepository,
                        container.translationRepository,
                        container.enhancementsRepository,
                        container.audioPlaybackManager
                    )
                )
                HistoryDetailScreen(
                    sessionId = sessionId,
                    viewModel = historyVm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(tween(animDuration)) + slideInVertically(tween(animDuration)) { it },
            exit = fadeOut(tween(animDuration)) + slideOutVertically(tween(animDuration)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            EldoraxBottomBarWithBridgeFab(
                currentRoute = currentRoute,
                onNavigateTab = { targetRoute ->
                    if (targetRoute != currentRoute) {
                        navController.navigate(targetRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                onLaunchLiveBridge = {
                    navController.navigate(EldoraxRoutes.liveSession())
                }
            )
        }

        if (isAuthenticated) {
            EldoraxDrawerOverlay(
                visible = isDrawerOpen,
                displayName = prefs.displayName,
                email = container.profileRepository.getStoredEmail().orEmpty(),
                currentRoute = currentRoute,
                onDismiss = { isDrawerOpen = false },
                onOpenProfile = {
                    navController.navigate(EldoraxRoutes.ROUTE_PROFILE) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateRoute = { targetRoute ->
                    if (targetRoute in setOf(
                            EldoraxRoutes.ROUTE_HOME,
                            EldoraxRoutes.ROUTE_LEARN,
                            EldoraxRoutes.ROUTE_GAME,
                            EldoraxRoutes.ROUTE_PROFILE
                        )
                    ) {
                        navController.navigate(targetRoute) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navController.navigate(targetRoute) { launchSingleTop = true }
                    }
                },
                onOpenHelpSos = {
                    navController.navigate(EldoraxRoutes.liveSession(scenarioId = "emergency", phrase = null))
                },
                onSignOut = {
                    scope.launch { container.authRepository.logout() }
                }
            )
        }
    }
}
