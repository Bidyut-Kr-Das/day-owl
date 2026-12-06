package com.example.dayowl.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.dayowl.ui.debug.DebugScreen
import com.example.dayowl.ui.home.HomeScreen
import com.example.dayowl.ui.host.HostScreen
import com.example.dayowl.ui.join.JoinScreen
import com.example.dayowl.ui.join.JoinViewModel
import com.example.dayowl.ui.session.SessionScreen
import com.example.dayowl.ui.settings.SettingsScreen
import org.koin.androidx.compose.koinViewModel

@Composable
fun NavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.98f) },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(150)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = koinViewModel(),
                onNavigateToHost = { navController.navigate(Screen.Host.route) },
                onNavigateToJoin = { navController.navigateToTab(Screen.Join.route) },
                onNavigateToSettings = { navController.navigateToTab(Screen.Settings.route) }
            )
        }
        composable(Screen.Host.route) {
            // Leaving this screen no longer ends the broadcast; only Stop Sharing does.
            HostScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Screen.Join.route) {
            JoinScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSession = { navController.navigate(Screen.Session.route) { launchSingleTop = true } }
            )
        }
        composable(Screen.Session.route) { entry ->
            // Same JoinViewModel as the Join screen underneath: a second instance would stop
            // discovery for Join when this one is cleared.
            val joinEntry = remember(entry) { navController.getBackStackEntry(Screen.Join.route) }
            SessionScreen(
                viewModel = koinViewModel<JoinViewModel>(viewModelStoreOwner = joinEntry),
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDebug = { navController.navigate(Screen.Debug.route) }
            )
        }
        composable(Screen.Debug.route) {
            DebugScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(viewModel = koinViewModel())
        }
    }
}
