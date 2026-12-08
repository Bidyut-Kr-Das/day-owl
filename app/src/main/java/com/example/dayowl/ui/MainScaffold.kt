package com.example.dayowl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.dayowl.datastore.DataStoreManager
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.SessionRepository
import org.koin.compose.koinInject
import com.example.dayowl.ui.robot.ProvideRobotRuntime

val TabScreens = listOf(Screen.Home, Screen.Join, Screen.Settings)

/** Switch tabs without stacking duplicates; each tab keeps its own state. */
fun NavHostController.navigateToTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * Holds the screen on while hosting or listening, if the user wants that. Applied to the root view
 * so it follows the session, not whichever screen happens to be showing.
 */
@Composable
private fun KeepScreenAwakeEffect() {
    val repository: SessionRepository = koinInject()
    val store: DataStoreManager = koinInject()
    val wanted by store.keepScreenAwakeFlow.collectAsState(initial = true)
    val broadcasting by repository.isBroadcasting.collectAsState()
    val connection by repository.connectionState.collectAsState()
    val on = wanted && (broadcasting || connection != ConnectionState.IDLE)
    val view = LocalView.current
    DisposableEffect(view, on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
fun MainScaffold(navController: NavHostController) = ProvideRobotRuntime {
    KeepScreenAwakeEffect()
    val colors = MaterialTheme.colorScheme
    // One soft blue glow at the top of every screen; screens draw on a transparent container.
    val backdrop = Brush.radialGradient(
        colors = listOf(colors.primary.copy(alpha = 0.10f), Color.Transparent),
        radius = 1400f
    )

    Box(Modifier.fillMaxSize().background(colors.background).background(backdrop)) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                val entry by navController.currentBackStackEntryAsState()
                val destination = entry?.destination
                if (TabScreens.any { it.route == destination?.route }) {
                    Column {
                        HorizontalDivider(color = colors.outlineVariant)
                        NavigationBar(containerColor = colors.surfaceContainerLow, tonalElevation = 0.dp) {
                            TabScreens.forEach { screen ->
                                NavigationBarItem(
                                    selected = destination?.hierarchy?.any { it.route == screen.route } == true,
                                    onClick = { navController.navigateToTab(screen.route) },
                                    icon = { screen.icon?.let { Icon(it, contentDescription = null) } },
                                    label = { Text(screen.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.primary,
                                        selectedTextColor = colors.primary,
                                        unselectedIconColor = colors.onSurfaceVariant,
                                        unselectedTextColor = colors.onSurfaceVariant,
                                        indicatorColor = colors.primary.copy(alpha = 0.12f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavGraph(
                navController = navController,
                // Consume the bottom inset we pad by, so screens with their own Scaffold don't add it again.
                modifier = Modifier
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding()))
            )
        }
    }
}
