package com.subman.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.CategorySpend
import com.subman.app.data.CurrencyTotal
import com.subman.app.data.DashboardMetrics
import com.subman.app.data.Phase9Metrics
import com.subman.app.data.local.ActualSpendingRow
import com.subman.app.data.local.UpcomingRenewalRow
import com.subman.app.data.NextRenewalWidgetProvider
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AppDestination(
    val route: String,
    val label: String,
    val icon: String,
)

private val destinations = listOf(
    AppDestination("overview", "Overview", "◉"),
    AppDestination("calendar", "Calendar", "▣"),
    AppDestination("subscriptions", "Subscriptions", "▤"),
    AppDestination("advanced", "Advanced", "◆"),
    AppDestination("settings", "Settings", "⚙"),
)

@Composable
fun SubManApp(
    viewModel: DashboardViewModel,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    var showSubscriptionEditor by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<SubscriptionRow?>(null) }
    var planningSubscription by remember { mutableStateOf<SubscriptionRow?>(null) }
    var reminderSubscription by remember { mutableStateOf<SubscriptionRow?>(null) }
    var historySubscription by remember { mutableStateOf<SubscriptionRow?>(null) }
    var contributionSubscription by remember { mutableStateOf<SubscriptionRow?>(null) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    LaunchedEffect(viewModel, context) {
        viewModel.subscriptions.collect {
            NextRenewalWidgetProvider.requestRefresh(context)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            val route = currentDestination?.route
            if (route == "subscriptions" || route == "overview") {
                FloatingActionButton(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    onClick = {
                        editingSubscription = null
                        viewModel.clearOperationError()
                        showSubscriptionEditor = true
                    },
                ) {
                    Text(
                        "+",
                        modifier = Modifier.semantics {
                            contentDescription = "Add subscription"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 12.dp,
            ) {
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
                CalendarScreen(viewModel)
            }
            composable("subscriptions") {
                SubscriptionManagementScreen(
                    viewModel = viewModel,
                    onEdit = { subscription ->
                        editingSubscription = subscription
                        viewModel.clearOperationError()
                        showSubscriptionEditor = true
                    },
                    onPlanRenewal = { subscription ->
                        planningSubscription = subscription
                        viewModel.clearOperationError()
                    },
                    onManageReminders = { subscription ->
                        reminderSubscription = subscription
                        viewModel.clearOperationError()
                    },
                    onPriceHistory = { subscription ->
                        historySubscription = subscription
                    },
                    onManageContributions = { subscription ->
                        contributionSubscription = subscription
                        viewModel.clearAdvancedError()
                    },
                )
            }
            composable("advanced") {
                AdvancedFeaturesScreen(viewModel)
            }
            composable("settings") {
                SettingsScreen(viewModel)
            }
        }
        if (showSubscriptionEditor) {
            SubscriptionEditorDialog(
                viewModel = viewModel,
                initial = editingSubscription,
                onDismiss = {
                    showSubscriptionEditor = false
                    viewModel.clearOperationError()
                },
            )
        }
        planningSubscription?.let { subscription ->
            RenewalPlannerDialog(
                viewModel = viewModel,
                subscription = subscription,
                onDismiss = {
                    planningSubscription = null
                    viewModel.clearOperationError()
                },
            )
        }
        reminderSubscription?.let { subscription ->
            ReminderSettingsDialog(
                viewModel = viewModel,
                subscription = subscription,
                onDismiss = {
                    reminderSubscription = null
                    viewModel.clearOperationError()
                },
            )
        }
        historySubscription?.let { subscription ->
            PriceHistoryDialog(
                viewModel = viewModel,
                subscription = subscription,
                onDismiss = { historySubscription = null },
            )
        }
        contributionSubscription?.let { subscription ->
            SubscriptionContributionsDialog(
                viewModel = viewModel,
                subscription = subscription,
                onDismiss = {
                    contributionSubscription = null
                    viewModel.clearAdvancedError()
                },
            )
        }
    }
}

@Composable
private fun OverviewScreen(viewModel: DashboardViewModel) {
    val subscriptions by viewModel.subscriptions.collectAsState()
    val actualSpending by viewModel.actualSpending.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()
    val monthlyLimitMinorUnits by viewModel.monthlyLimitMinorUnits.collectAsState()
    val selectedForecastMonths = remember { mutableStateOf(3) }
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val fromEpochMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val forecastUntil = today.plusMonths(selectedForecastMonths.value.toLong())
    val forecastUntilEpochMillis = forecastUntil.atStartOfDay(zone).toInstant().toEpochMilli()
    val forecastFlow = remember(fromEpochMillis, forecastUntilEpochMillis) {
        viewModel.observeUpcomingRenewals(fromEpochMillis, forecastUntilEpochMillis)
    }
    val forecastEvents by forecastFlow.collectAsState(initial = emptyList())
    val spendingSummary = remember(subscriptions) {
        DashboardMetrics.summarize(subscriptions)
    }
    val trialWarnings = remember(subscriptions) {
        Phase9Metrics.trialWarnings(subscriptions, System.currentTimeMillis())
    }
    val limitExceeded = remember(spendingSummary.monthlyByCurrency, currencyCode, monthlyLimitMinorUnits) {
        Phase9Metrics.spendingLimitExceeded(
            spendingSummary.monthlyByCurrency,
            currencyCode,
            monthlyLimitMinorUnits,
        )
    }

    LaunchedEffect(fromEpochMillis, forecastUntilEpochMillis) {
        viewModel.ensureCalendarEvents(fromEpochMillis, forecastUntilEpochMillis)
    }
    val nextSevenDays = today.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
    val nextThirtyDays = today.plusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
    val nextSevenDayRenewals = forecastEvents.filter {
        it.dueDateEpochMillis < nextSevenDays
    }
    val nextSevenDayTotals = expectedTotals(nextSevenDayRenewals, nextSevenDays)
    val nextThirtyDayTotals = expectedTotals(forecastEvents, nextThirtyDays)
    val forecastTotals = expectedTotals(forecastEvents, forecastUntilEpochMillis)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Good ${timeOfDay()},", style = MaterialTheme.typography.titleMedium)
                Text("Your financial snapshot", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${spendingSummary.activeSubscriptionCount} active subscriptions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            DashboardHero(
                monthlySpend = formatTotals(
                    spendingSummary.monthlyByCurrency,
                    "No estimable spend",
                ),
                annualSpend = formatTotals(
                    spendingSummary.annualByCurrency,
                    "No estimable spend",
                ),
                trialCount = trialWarnings.size,
                limitExceeded = limitExceeded,
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Active",
                    value = spendingSummary.activeSubscriptionCount.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Planned",
                    value = spendingSummary.plannedSubscriptionCount.toString(),
                    accent = MaterialTheme.colorScheme.secondary,
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Next 7 days",
                    value = nextSevenDayRenewals.size.toString(),
                    accent = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        if (trialWarnings.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Trials ending soon", style = MaterialTheme.typography.titleMedium)
                        trialWarnings.forEach { warning ->
                            Text(
                                "${warning.serviceName} · trial ends " +
                                    formatTrialEndDate(warning.trialEndEpochMillis),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
        if (limitExceeded) {
            item {
                SummaryCard(
                    title = "Monthly spending limit exceeded",
                    value = "${formatAmount(
                        spendingSummary.monthlyByCurrency.firstOrNull {
                            it.currencyCode == currencyCode
                        }?.amountMinorUnits ?: 0L,
                        currencyCode,
                    )} of ${formatAmount(monthlyLimitMinorUnits ?: 0L, currencyCode)}",
                )
            }
        }
        item {
            Text("Confirmed payments", style = MaterialTheme.typography.titleLarge)
        }
        if (actualSpending.isEmpty()) {
            item {
                Text(
                    "No confirmed payments recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(actualSpending, key = { it.currencyCode }) { total ->
                ActualSpendingCard(total)
            }
        }
        item {
            Text("Upcoming costs", style = MaterialTheme.typography.titleLarge)
        }
        item {
            SummaryCard("Next 7 days", formatTotals(nextSevenDayTotals, "No expected cost"))
        }
        item {
            SummaryCard("Next 30 days", formatTotals(nextThirtyDayTotals, "No expected cost"))
        }
        item {
            Text("Future spending forecast", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 6, 12).forEach { months ->
                        FilterChip(
                            selected = selectedForecastMonths.value == months,
                            onClick = { selectedForecastMonths.value = months },
                            label = { Text("$months months") },
                        )
                    }
                }
                SummaryCard(
                    title = "Expected over the next ${selectedForecastMonths.value} months",
                    value = formatTotals(forecastTotals, "No expected cost"),
                )
                Text(
                    "Uses scheduled renewal dates and planned prices. Undecided amounts are excluded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Text("Monthly spending by category", style = MaterialTheme.typography.titleLarge)
        }
        if (spendingSummary.categories.isEmpty()) {
            item {
                Text(
                    "No recurring costs can be estimated for active subscriptions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                spendingSummary.categories,
                key = { "${it.category}:${it.currencyCode}" },
            ) { category ->
                CategorySpendingCard(category)
            }
        }
        item {
            Text("Upcoming renewals", style = MaterialTheme.typography.titleLarge)
        }
        if (nextSevenDayRenewals.isEmpty()) {
            item {
                Text(
                    "No renewals due in the next 7 days.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(nextSevenDayRenewals, key = { it.id }) { renewal ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(renewal.serviceName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${renewal.status.lowercase().replaceFirstChar { it.uppercase() }} · " +
                                (if (renewal.renewalDecision == "DECIDE_LATER") {
                                    "Decide later"
                                } else {
                                    formatAmount(
                                        renewal.expectedAmountMinorUnits,
                                        renewal.currencyCode,
                                    )
                                }),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHero(
    monthlySpend: String,
    annualSpend: String,
    trialCount: Int,
    limitExceeded: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Monthly spend",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        monthlySpend,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (limitExceeded) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    },
                ) {
                    Text(
                        if (limitExceeded) "Over limit" else "On track",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (limitExceeded) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Annual estimate", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(annualSpend, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Trials soon", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(trialCount.toString(), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent),
            )
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun timeOfDay(): String {
    val hour = java.time.LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..21 -> "evening"
        else -> "late"
    }
}

@Composable
private fun ActualSpendingCard(total: ActualSpendingRow) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "${total.paymentCount} confirmed payment${if (total.paymentCount == 1L) "" else "s"}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                formatAmount(total.amountMinorUnits, total.currencyCode),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun CategorySpendingCard(category: CategorySpend) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(category.category, style = MaterialTheme.typography.titleMedium)
            Text(
                formatAmount(category.amountMinorUnits, category.currencyCode),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

private fun expectedTotals(
    events: List<UpcomingRenewalRow>,
    untilEpochMillis: Long,
): List<CurrencyTotal> =
    events.filter {
        it.dueDateEpochMillis < untilEpochMillis && it.renewalDecision != "DECIDE_LATER"
    }
        .groupBy(UpcomingRenewalRow::currencyCode)
        .map { (currencyCode, groupedEvents) ->
            CurrencyTotal(
                currencyCode,
                groupedEvents.sumOf { it.expectedAmountMinorUnits },
            )
        }
        .filter { it.amountMinorUnits != 0L }
        .sortedBy(CurrencyTotal::currencyCode)

private fun formatTotals(totals: List<CurrencyTotal>, emptyLabel: String): String =
    totals.takeIf { it.isNotEmpty() }?.joinToString(" + ") {
        formatAmount(it.amountMinorUnits, it.currencyCode)
    } ?: emptyLabel

private fun formatAmount(amountMinorUnits: Long, currencyCode: String): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        currency = Currency.getInstance(currencyCode)
    }
    return formatter.format(BigDecimal.valueOf(amountMinorUnits, 2))
}

private fun formatTrialEndDate(epochMillis: Long): String =
    java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        .format(
            java.time.Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate(),
        )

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
private fun SettingsScreen(viewModel: DashboardViewModel) {
    val currencyCode by viewModel.currencyCode.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val monthlyLimitMinorUnits by viewModel.monthlyLimitMinorUnits.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var transferFailed by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var limitText by remember(monthlyLimitMinorUnits) {
        mutableStateOf(
            monthlyLimitMinorUnits?.let {
                java.math.BigDecimal.valueOf(it, 2).toPlainString()
            }.orEmpty(),
        )
    }
    var limitError by remember { mutableStateOf<String?>(null) }

    fun launchTransfer(operation: suspend () -> String) {
        scope.launch {
            transferFailed = false
            statusMessage = null
            try {
                statusMessage = operation()
            } catch (exception: IOException) {
                Log.e("SubMan", "File transfer failed", exception)
                transferFailed = true
                statusMessage = "Couldn't read or write the selected file."
            } catch (exception: IllegalArgumentException) {
                Log.e("SubMan", "Invalid import file", exception)
                transferFailed = true
                statusMessage = exception.message ?: "The selected file is invalid."
            } catch (exception: android.database.sqlite.SQLiteException) {
                Log.e("SubMan", "Database transfer failed", exception)
                transferFailed = true
                statusMessage = "Couldn't update subscription data."
            } catch (exception: SecurityException) {
                Log.e("SubMan", "File permission denied", exception)
                transferFailed = true
                statusMessage = "Permission to access the selected file was denied."
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.com.subman.backup"),
    ) { uri ->
        if (uri != null) launchTransfer {
            val backup = viewModel.createBackup()
            writeDocument(context, uri, backup)
            "Backup saved."
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) launchTransfer {
            val bytes = readDocument(context, uri, maxBytes = 32 * 1024 * 1024)
            viewModel.restoreBackup(bytes)
            "Backup restored. Existing local data was replaced."
        }
    }
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) launchTransfer {
            val csv = viewModel.exportSubscriptionsCsv()
            writeDocument(context, uri, csv.toByteArray(Charsets.UTF_8))
            "Subscriptions exported to CSV."
        }
    }
    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) launchTransfer {
            val bytes = readDocument(context, uri, maxBytes = 16 * 1024 * 1024)
            val csv = bytes.toString(Charsets.UTF_8)
            val count = viewModel.importSubscriptionsCsv(csv)
            "Imported $count subscription${if (count == 1) "" else "s"}."
        }
    }
    val calendarExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri != null) launchTransfer {
            val calendar = viewModel.exportCalendarIcs()
            writeDocument(context, uri, calendar.toByteArray(Charsets.UTF_8))
            "Calendar exported as an iCalendar file."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "SubMan profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    "$currencyCode · ${theme.lowercase().replaceFirstChar { it.uppercase() }} theme",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Monthly spending limit", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = limitText,
                    onValueChange = {
                        limitText = it
                        limitError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Limit ($currencyCode), optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                limitError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val parsed = com.subman.app.data.MoneyParser.parseMinorUnits(limitText)
                            if (limitText.isBlank()) {
                                viewModel.setMonthlyLimitMinorUnits(null)
                            } else if (parsed == null || parsed < 0L) {
                                limitError = "Enter a valid limit with up to two decimal places."
                            } else {
                                viewModel.setMonthlyLimitMinorUnits(parsed)
                            }
                        },
                    ) {
                        Text("Save limit")
                    }
                    TextButton(
                        onClick = {
                            limitText = ""
                            limitError = null
                            viewModel.setMonthlyLimitMinorUnits(null)
                        },
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
        ReminderPreferencesPanel(viewModel)
        Text("Backup and portability", style = MaterialTheme.typography.titleLarge)
        Button(
            onClick = { backupLauncher.launch("subman-backup.subman") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Create full backup")
        }
        Button(
            onClick = { confirmRestore = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Restore full backup")
        }
        Button(
            onClick = { csvExportLauncher.launch("subman-subscriptions.csv") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Export subscriptions to CSV")
        }
        Button(
            onClick = {
                csvImportLauncher.launch(
                    arrayOf("text/csv", "text/comma-separated-values", "application/vnd.ms-excel"),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Import subscriptions from CSV")
        }
        Text(
            "CSV files use SubMan's column headers, decimal amounts, and ISO-formatted dates.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { calendarExportLauncher.launch("subman-renewals.ics") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Export renewals to calendar")
        }
        Button(
            onClick = {
                val pinned = AppWidgetManager.getInstance(context).requestPinAppWidget(
                    ComponentName(context, NextRenewalWidgetProvider::class.java),
                    null,
                    null,
                )
                statusMessage = if (pinned) {
                    "Confirm the widget request in your launcher."
                } else {
                    "Your launcher doesn't support adding widgets from the app. Use its widget picker."
                }
                transferFailed = !pinned
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Add next-renewal widget")
        }
        statusMessage?.let { message ->
            Text(
                message,
                color = if (transferFailed) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Replace local data?") },
            text = {
                Text(
                    "Restoring replaces all subscriptions, renewal plans, payment history, " +
                        "reminders, and preferences with the contents of the selected backup.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        restoreLauncher.launch(arrayOf("*/*"))
                    },
                ) {
                    Text("Choose backup")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

private suspend fun writeDocument(context: Context, uri: Uri, bytes: ByteArray) {
    withContext(Dispatchers.IO) {
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Couldn't open the selected destination.")
        output.use { it.write(bytes) }
    }
}

private suspend fun readDocument(context: Context, uri: Uri, maxBytes: Int): ByteArray =
    withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Couldn't open the selected file.")
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxBytes) throw IOException("The selected file is too large.")
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }
