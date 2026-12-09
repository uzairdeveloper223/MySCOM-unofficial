package dev.uzair.myscom.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.uzair.myscom.ui.components.UpdateDialog
import dev.uzair.myscom.ui.screens.DashboardScreen
import dev.uzair.myscom.ui.screens.HistoryScreen
import dev.uzair.myscom.ui.screens.PackagesScreen
import dev.uzair.myscom.ui.screens.SettingsScreen
import dev.uzair.myscom.ui.screens.ToolsScreen
import dev.uzair.myscom.update.UpdateManager
import dev.uzair.myscom.update.UpdateState

private enum class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", Icons.Filled.Home),
    PACKAGES("packages", "Packages", Icons.Filled.ShoppingCart),
    HISTORY("history", "History", Icons.Filled.DateRange),
    TOOLS("tools", "Tools", Icons.Filled.Build),
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
}

@Composable
fun MyScomApp(
    initialRoute: String? = null,
    autoCheck: Boolean = false,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val startRoute = Destination.entries
        .firstOrNull { it.route == initialRoute }
        ?.route
        ?: Destination.HOME.route

    val tabs = Destination.entries
    val currentIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    fun goToTab(index: Int) {
        val target = tabs.getOrNull(index) ?: return
        if (target.route == currentRoute) return
        navController.navigate(target.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val updateState by UpdateManager.state.collectAsState()

    LaunchedEffect(Unit) {
        UpdateManager.checkIfStale(context)
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = { goToTab(destination.ordinal) },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pointerInput(currentIndex) {
                    // A horizontal drag switches tabs; vertical scrolls are left alone.
                    val threshold = 64.dp.toPx()
                    var travelled = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { travelled = 0f },
                        onHorizontalDrag = { _, dragAmount -> travelled += dragAmount },
                        onDragEnd = {
                            when {
                                travelled <= -threshold -> goToTab(currentIndex + 1)
                                travelled >= threshold -> goToTab(currentIndex - 1)
                            }
                            travelled = 0f
                        },
                        onDragCancel = { travelled = 0f },
                    )
                },
            enterTransition = {
                fadeIn(tween(160)) + slideInHorizontally(tween(220)) { it / 16 }
            },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = {
                fadeIn(tween(160)) + slideInHorizontally(tween(220)) { -it / 16 }
            },
            popExitTransition = { fadeOut(tween(120)) },
        ) {
            composable(Destination.HOME.route) { DashboardScreen(autoCheck = autoCheck) }
            composable(Destination.PACKAGES.route) { PackagesScreen() }
            composable(Destination.HISTORY.route) { HistoryScreen() }
            composable(Destination.TOOLS.route) { ToolsScreen() }
            composable(Destination.SETTINGS.route) { SettingsScreen() }
        }
    }

    val available = updateState as? UpdateState.Available
    if (available != null) {
        UpdateDialog(
            info = available.info,
            onDismiss = { UpdateManager.dismiss(context, available.info) },
            onDownload = { uriHandler.openUri(available.info.apkUrl) },
            onOpenRelease = { uriHandler.openUri(available.info.releaseUrl) },
        )
    }
}
