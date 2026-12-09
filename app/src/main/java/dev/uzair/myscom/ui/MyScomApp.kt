package dev.uzair.myscom.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
}

@Composable
fun MyScomApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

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
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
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
            startDestination = Destination.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destination.HOME.route) { DashboardScreen() }
            composable(Destination.PACKAGES.route) { PackagesScreen() }
            composable(Destination.HISTORY.route) { HistoryScreen() }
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
