package com.signready.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.signready.app.ui.screens.GameScreen
import com.signready.app.ui.screens.HomeScreen
import com.signready.app.ui.screens.PracticeScreen
import com.signready.app.ui.screens.ProgressScreen
import com.signready.app.ui.screens.ResultScreen
import com.signready.app.ui.screens.SettingsScreen
import com.signready.app.ui.theme.InkDark
import com.signready.app.ui.theme.TealContainer
import com.signready.app.ui.theme.TealPrimary
import com.signready.app.ui.viewmodel.GameViewModel
import com.signready.app.ui.viewmodel.PracticeViewModel
import com.signready.app.ui.viewmodel.ProgressViewModel

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Screen("home", "Home", Icons.Rounded.Home)
    data object Practice : Screen("practice", "Practice", Icons.Rounded.Videocam)
    data object Result : Screen("result", "Result", Icons.Rounded.Videocam)
    data object Progress : Screen("progress", "Progress", Icons.Rounded.BarChart)
    data object Game : Screen("game", "Game", Icons.Rounded.FamilyRestroom)
    data object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)
}

private val bottomDestinations = listOf(
    Screen.Home,
    Screen.Practice,
    Screen.Progress,
    Screen.Game,
    Screen.Settings
)

@Composable
fun SignReadyAppRoot() {
    val navController = rememberNavController()
    val practiceViewModel: PracticeViewModel = viewModel()
    val progressViewModel: ProgressViewModel = viewModel()
    val gameViewModel: GameViewModel = viewModel()

    val practiceState by practiceViewModel.uiState.collectAsStateWithLifecycle()
    val progressState by progressViewModel.uiState.collectAsStateWithLifecycle()
    val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val settings by practiceViewModel.settings.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                practiceViewModel.refreshOfflineStatus()
                progressViewModel.refreshOfflineStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White
            ) {
                bottomDestinations.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == screen.route || (screen == Screen.Practice && it.route == Screen.Result.route)
                    } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTopLevel(screen.route) },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.label
                            )
                        },
                        label = { Text(screen.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TealPrimary,
                            selectedTextColor = TealPrimary,
                            indicatorColor = TealContainer,
                            unselectedIconColor = InkDark.copy(alpha = 0.7f),
                            unselectedTextColor = InkDark.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    progressState = progressState,
                    onStartPractice = { navigateTopLevel(Screen.Practice.route) },
                    onOpenProgress = { navigateTopLevel(Screen.Progress.route) },
                    onOpenGame = { navigateTopLevel(Screen.Game.route) },
                    onOpenSettings = { navigateTopLevel(Screen.Settings.route) },
                    onActivateDemoMode = { progressViewModel.preloadDemoMode() },
                    onDismissBanner = { progressViewModel.dismissBanner() }
                )
            }

            composable(Screen.Practice.route) {
                PracticeScreen(
                    uiState = practiceState,
                    showSkeletonOverlay = settings.showSkeletonOverlay,
                    onSelectSign = { practiceViewModel.selectSign(it) },
                    onStartCapture = { practiceViewModel.startCapture() },
                    onRunBackupSimulation = { unsure ->
                        practiceViewModel.runBackupPracticeSimulation(simulateUnsure = unsure)
                    },
                    onRetry = { practiceViewModel.retryCurrentSign() },
                    onNextSign = { practiceViewModel.nextSign() },
                    onOpenResult = { navController.navigate(Screen.Result.route) },
                    onCameraLandmarks = { practiceViewModel.onCameraLandmarks(it) }
                )
            }

            composable(Screen.Result.route) {
                ResultScreen(
                    outcome = practiceState.outcome,
                    onPracticeAgain = {
                        practiceViewModel.retryCurrentSign()
                        navController.popBackStack(Screen.Practice.route, inclusive = false)
                    },
                    onChooseAnotherSign = {
                        practiceViewModel.nextSign()
                        navController.popBackStack(Screen.Practice.route, inclusive = false)
                    }
                )
            }

            composable(Screen.Progress.route) {
                ProgressScreen(
                    uiState = progressState,
                    onPracticeSign = { signId ->
                        practiceViewModel.selectSign(signId)
                        navigateTopLevel(Screen.Practice.route)
                    }
                )
            }

            composable(Screen.Game.route) {
                GameScreen(
                    uiState = gameState,
                    onSelectOption = { gameViewModel.submitParentGuess(it) },
                    onNextRound = { gameViewModel.nextRound() },
                    onToggleChildGuide = { gameViewModel.toggleChildGuide() },
                    onToggleTimer = { gameViewModel.toggleTimer() },
                    onResetGame = { gameViewModel.resetGame() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    uiState = progressState,
                    onToggleSkeleton = { progressViewModel.setShowSkeletonOverlay(it) },
                    onToggleVoiceFeedback = { progressViewModel.setVoiceFeedbackEnabled(it) },
                    onActivateDemoMode = { progressViewModel.preloadDemoMode() },
                    onResetProgress = { progressViewModel.resetProgress() }
                )
            }
        }
    }
}
