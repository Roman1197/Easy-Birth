package com.birthease.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.resources.Res
import com.birthease.app.resources.ic_timer
import com.birthease.app.ui.breathing.BreathingScreen
import com.birthease.app.ui.contraction.ContractionHistoryScreen
import com.birthease.app.ui.contraction.ContractionTimerScreen
import com.birthease.app.ui.exercise.ExerciseDetailScreen
import com.birthease.app.ui.exercise.ExercisePlayerScreen
import com.birthease.app.ui.home.HomeScreen
import com.birthease.app.ui.library.LibraryScreen
import com.birthease.app.ui.navigation.Route
import com.birthease.app.ui.onboarding.OnboardingScreen
import com.birthease.app.ui.paywall.PaywallScreen
import com.birthease.app.ui.settings.SettingsScreen
import com.birthease.app.ui.theme.BirthEaseTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import kotlin.reflect.KClass

private data class Tab(val label: String, val route: Any, val routeClass: KClass<*>, val icon: @Composable () -> Painter)

private val tabs = listOf(
    Tab("Today", Route.Home, Route.Home::class) { rememberVectorPainter(Icons.Filled.Home) },
    Tab("Library", Route.Library, Route.Library::class) { rememberVectorPainter(Icons.AutoMirrored.Filled.List) },
    Tab("Breathe", Route.Breathing(), Route.Breathing::class) { rememberVectorPainter(Icons.Filled.Favorite) },
    Tab("Contractions", Route.ContractionTimer, Route.ContractionTimer::class) { painterResource(Res.drawable.ic_timer) },
)

@Composable
fun App(profiles: ProfileRepository = koinInject()) {
    val profile by profiles.profile.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    // Decided once: onboarding only on first launch (disclaimer must be accepted first).
    val startDestination: Any = remember {
        val p = profiles.profile.value
        if (p.hasAcceptedDisclaimer && p.onboardingCompleted) Route.Home else Route.Onboarding
    }
    val showBottomBar = tabs.any { destination.isOn(it.routeClass) }
    // Active labor screens default to low-light so a dim delivery room stays dim.
    val forceLowLight = destination.isOn(Route.ContractionTimer::class)

    BirthEaseTheme(preference = profile.themePreference, forceLowLight = forceLowLight) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) BottomBar(navController, destination)
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(padding),
            ) {
                composable<Route.Onboarding> {
                    OnboardingScreen(onFinished = {
                        navController.navigate(Route.Home) { popUpTo<Route.Onboarding> { inclusive = true } }
                    })
                }
                composable<Route.Home> {
                    HomeScreen(
                        onLaborMode = { navController.navigateTab(Route.ContractionTimer) },
                        onOpenExercise = { navController.navigate(Route.ExerciseDetail(it)) },
                        onOpenBreathing = { navController.navigateTab(Route.Breathing()) },
                        onOpenSettings = { navController.navigate(Route.Settings) },
                        onUnlock = { navController.navigate(Route.Paywall("home")) },
                    )
                }
                composable<Route.Library> {
                    LibraryScreen(onOpenExercise = { navController.navigate(Route.ExerciseDetail(it)) })
                }
                composable<Route.Breathing> { entry ->
                    BreathingScreen(
                        patternId = entry.toRoute<Route.Breathing>().patternId,
                        onUnlock = { navController.navigate(Route.Paywall("breathing")) },
                    )
                }
                composable<Route.ContractionTimer> {
                    ContractionTimerScreen(
                        onOpenHistory = { navController.navigate(Route.ContractionHistory) },
                        onBreathe = { navController.navigate(Route.Breathing("wave-breathing")) },
                    )
                }
                composable<Route.ContractionHistory> {
                    ContractionHistoryScreen(
                        onBack = navController::popBackStack,
                        onUnlock = { navController.navigate(Route.Paywall("history")) },
                    )
                }
                composable<Route.ExerciseDetail> { entry ->
                    val id = entry.toRoute<Route.ExerciseDetail>().exerciseId
                    ExerciseDetailScreen(
                        exerciseId = id,
                        onBack = navController::popBackStack,
                        onStart = { navController.navigate(Route.ExercisePlayer(id)) },
                        onUnlock = { navController.navigate(Route.Paywall("exercise_$id")) },
                    )
                }
                composable<Route.ExercisePlayer> { entry ->
                    ExercisePlayerScreen(
                        exerciseId = entry.toRoute<Route.ExercisePlayer>().exerciseId,
                        onClose = navController::popBackStack,
                    )
                }
                composable<Route.Paywall> { entry ->
                    PaywallScreen(
                        source = entry.toRoute<Route.Paywall>().source,
                        onClose = navController::popBackStack,
                    )
                }
                composable<Route.Settings> {
                    SettingsScreen(
                        onBack = navController::popBackStack,
                        onUnlock = { navController.navigate(Route.Paywall("settings")) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(navController: NavHostController, destination: NavDestination?) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        tabs.forEach { tab ->
            val isLabor = tab.routeClass == Route.ContractionTimer::class
            NavigationBarItem(
                selected = destination.isOn(tab.routeClass),
                onClick = { navController.navigateTab(tab.route) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(tab.label) },
                colors = if (isLabor) {
                    NavigationBarItemDefaults.colors(
                        unselectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedTextColor = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    NavigationBarItemDefaults.colors()
                },
            )
        }
    }
}

private fun NavDestination?.isOn(routeClass: KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(routeClass) } == true

/** Standard bottom-tab behaviour: one copy per tab, state restored when switching back. */
private fun NavHostController.navigateTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
