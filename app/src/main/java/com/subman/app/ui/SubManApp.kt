package com.subman.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import java.text.NumberFormat
import java.util.Locale

private data class AppDestination(
    val route: String,
    val label: String,
    val icon: String,
)

private val destinations = listOf(
    AppDestination("overview", "Overview", "⌂"),
    AppDestination("calendar", "Calendar", "▦"),
    AppDestination("subscriptions", "Subscriptions", "▤"),
    AppDestination("settings", "Settings", "⚙"),
)

@Composable
fun SubManApp(
    viewModel: DashboardViewModel,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(destination.icon) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = "overview",
            modifier = Modifier.padding(contentPadding),
        ) {
            composable("overview") {
                OverviewScreen(viewModel)
            }
            composable("calendar") {
                PlaceholderScreen(
                    title = "Calendar",
                    message = "Renewal planning will appear here once subscriptions are added.",
                )
            }
            composable("subscriptions") {
                SubscriptionsScreen(viewModel)
            }
            composable("settings") {
                SettingsScreen(viewModel)
            }
        }
    }
}

@Composable
private fun OverviewScreen(viewModel: DashboardViewModel) {
    val activeCount by viewModel.activeSubscriptionCount.collectAsState()
    val upcomingRenewals by viewModel.upcomingRenewals.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()
    val upcomingTotal = upcomingRenewals.sumOf { it.expectedAmountMinorUnits } / 100.0
    val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        currency = java.util.Currency.getInstance(currencyCode)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Overview", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Your subscriptions at a glance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SummaryCard(
                title = "Active subscriptions",
                value = activeCount.toString(),
            )
        }
        item {
            SummaryCard(
                title = "Expected in the next 7 days",
                value = currencyFormatter.format(upcomingTotal),
            )
        }
        item {
            Text("Upcoming renewals", style = MaterialTheme.typography.titleLarge)
        }
        if (upcomingRenewals.isEmpty()) {
            item {
                Text(
                    "No renewals due in the next 7 days.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(upcomingRenewals, key = { it.id }) { renewal ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(renewal.serviceName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${renewal.status.lowercase().replaceFirstChar { it.uppercase() }} · " +
                                currencyFormatter.format(renewal.expectedAmountMinorUnits / 100.0),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun SubscriptionsScreen(viewModel: DashboardViewModel) {
    val subscriptions by viewModel.subscriptions.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Subscriptions", style = MaterialTheme.typography.headlineMedium)
        }
        if (subscriptions.isEmpty()) {
            item {
                Text(
                    "Your subscription list is empty.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(subscriptions) { subscription ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(subscription.serviceName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(
                                subscription.category,
                                subscription.planName,
                                subscription.status.lowercase()
                                    .replaceFirstChar { it.uppercase() },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(viewModel: DashboardViewModel) {
    val currencyCode by viewModel.currencyCode.collectAsState()
    val theme by viewModel.theme.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Currency: $currencyCode")
        Text("Theme: ${theme.lowercase().replaceFirstChar { it.uppercase() }}")
    }
}

@Composable
private fun PlaceholderScreen(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}
