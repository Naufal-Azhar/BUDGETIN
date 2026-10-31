package com.myduit.app.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myduit.app.AppContainer
import com.myduit.app.ui.screens.DashboardScreen
import com.myduit.app.ui.screens.GoalsScreen
import com.myduit.app.ui.screens.MoreScreen
import com.myduit.app.ui.screens.TransactionsScreen

sealed class Dest(val route: String) {
    data object Dashboard : Dest("dashboard")
    data object Transactions : Dest("transactions")
    data object Goals : Dest("goals")
    data object More : Dest("more")
}

private data class TabItem(val dest: Dest, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun MyduitNavHost(container: AppContainer, onDatabaseReplaced: () -> Unit) {
    val nav = rememberNavController()
    val tabs = listOf(
        TabItem(Dest.Dashboard, "Beranda", Icons.Filled.BarChart),
        TabItem(Dest.Transactions, "Transaksi", Icons.Filled.ReceiptLong),
        TabItem(Dest.Goals, "Target", Icons.Filled.Savings),
        TabItem(Dest.More, "Lainnya", Icons.Filled.MoreHoriz),
    )

    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val onTab = current?.route in tabs.map { it.dest.route }
    val dark by container.dark.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            if (onTab) {
                // Tombol mode terang/hitam di atas navbar, pojok kiri.
                Column(horizontalAlignment = Alignment.Start) {
                    FilledIconButton(
                        onClick = { container.toggleDark() },
                        modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
                    ) {
                        Icon(
                            if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (dark) "Mode terang" else "Mode hitam"
                        )
                    }
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = current?.hierarchy?.any { it.route == tab.dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    nav.navigate(tab.dest.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        }
    ) { inner ->
        NavHost(
            nav,
            startDestination = Dest.Dashboard.route,
            modifier = Modifier.padding(inner),
            // Transisi antar tab: fade + geser tipis. Murah, tanpa shared element.
            enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 16 } },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) },
        ) {
            composable(Dest.Dashboard.route) { DashboardScreen(container) }
            composable(Dest.Transactions.route) { TransactionsScreen(container) }
            composable(Dest.Goals.route) { GoalsScreen(container) }
            composable(Dest.More.route) {
                MoreScreen(container, onDatabaseReplaced = onDatabaseReplaced)
            }
        }
    }
}
