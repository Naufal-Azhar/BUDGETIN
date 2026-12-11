package com.myduit.app.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myduit.app.AppContainer
import com.myduit.app.ui.Bg
import com.myduit.app.ui.CardSurface
import com.myduit.app.ui.Ink
import com.myduit.app.ui.Line
import com.myduit.app.ui.Muted
import com.myduit.app.ui.Space
import com.myduit.app.ui.screens.BudgetScreen
import com.myduit.app.ui.screens.DashboardScreen
import com.myduit.app.ui.screens.DebtsScreen
import com.myduit.app.ui.screens.GoalsScreen
import com.myduit.app.ui.screens.InsightsScreen
import com.myduit.app.ui.screens.MoreScreen
import com.myduit.app.ui.screens.RecurringScreen
import com.myduit.app.ui.screens.SubscriptionsScreen
import com.myduit.app.ui.screens.TransactionsScreen
import com.myduit.app.ui.screens.WalletsScreen

sealed class Dest(val route: String) {
    data object Dashboard : Dest("dashboard")
    data object Transactions : Dest("transactions")
    data object Goals : Dest("goals")
    data object More : Dest("more")
    data object Budgets : Dest("budgets")
    data object Wallets : Dest("wallets")
    data object Insights : Dest("insights")
    data object Recurring : Dest("recurring")
    data object Subscriptions : Dest("subscriptions")
    data object Debts : Dest("debts")
}

private data class TabItem(val dest: Dest, val label: String, val icon: ImageVector)

@Composable
fun MyduitNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val tabs = listOf(
        TabItem(Dest.Dashboard, "Beranda", Icons.Filled.Home),
        TabItem(Dest.Transactions, "Transaksi", Icons.AutoMirrored.Filled.ReceiptLong),
        TabItem(Dest.Goals, "Target", Icons.Filled.Savings),
        TabItem(Dest.More, "Lainnya", Icons.Filled.MoreHoriz)
    )

    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val onTab = current?.route in tabs.map { it.dest.route }

    val openTab: (Dest) -> Unit = { dest ->
        nav.navigate(dest.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            if (onTab) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Bg)
                        .padding(horizontal = Space.lg, vertical = Space.sm)
                ) {
                    val rows = if (LocalDensity.current.fontScale >= 1.5f) tabs.chunked(2) else listOf(tabs)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, Line, RoundedCornerShape(24.dp)),
                    ) {
                        rows.forEachIndexed { index, row ->
                            NavigationBar(
                                containerColor = CardSurface,
                                tonalElevation = 0.dp,
                                windowInsets = if (index == rows.lastIndex) NavigationBarDefaults.windowInsets
                                    else WindowInsets(0, 0, 0, 0)
                            ) {
                                row.forEach { tab ->
                                    NavigationBarItem(
                                        selected = current?.hierarchy?.any { it.route == tab.dest.route } == true,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.secondary,
                                            selectedTextColor = Ink,
                                            indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                            unselectedIconColor = Muted,
                                            unselectedTextColor = Muted
                                        ),
                                        onClick = { openTab(tab.dest) },
                                        icon = { Icon(tab.icon, contentDescription = null) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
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
            enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 16 } },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) }
        ) {
            composable(Dest.Dashboard.route) {
                DashboardScreen(
                    container = container,
                    onOpenTransactions = { openTab(Dest.Transactions) },
                    onOpenGoals = { openTab(Dest.Goals) },
                    onOpenWallets = { nav.navigate(Dest.Wallets.route) },
                    onOpenBudgets = { nav.navigate(Dest.Budgets.route) },
                    onOpenInsights = { nav.navigate(Dest.Insights.route) },
                    onOpenMore = { openTab(Dest.More) },
                    onOpenDebts = { nav.navigate(Dest.Debts.route) }
                )
            }
            composable(Dest.Transactions.route) { TransactionsScreen(container) }
            composable(Dest.Goals.route) { GoalsScreen(container) }
            composable(Dest.More.route) {
                MoreScreen(
                    container = container,
                    onOpenWallets = { nav.navigate(Dest.Wallets.route) },
                    onOpenBudgets = { nav.navigate(Dest.Budgets.route) },
                    onOpenInsights = { nav.navigate(Dest.Insights.route) },
                    onOpenRecurring = { nav.navigate(Dest.Recurring.route) },
                    onOpenSubscriptions = { nav.navigate(Dest.Subscriptions.route) },
                    onOpenDebts = { nav.navigate(Dest.Debts.route) }
                )
            }
            composable(Dest.Budgets.route) {
                BudgetScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Dest.Wallets.route) {
                WalletsScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Dest.Insights.route) {
                InsightsScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Dest.Recurring.route) {
                RecurringScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Dest.Subscriptions.route) {
                SubscriptionsScreen(container, onBack = { nav.popBackStack() })
            }
            composable(Dest.Debts.route) {
                DebtsScreen(container, onBack = { nav.popBackStack() })
            }
        }
    }
}
