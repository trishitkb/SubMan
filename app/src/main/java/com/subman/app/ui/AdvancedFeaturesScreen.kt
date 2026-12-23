package com.subman.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.subman.app.data.DashboardMetrics
import com.subman.app.data.MoneyParser
import com.subman.app.data.ScenarioMetrics
import com.subman.app.data.CurrencyTotal
import com.subman.app.data.local.ScenarioWithAdjustments
import com.subman.app.data.model.HouseholdMemberEntity
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun AdvancedFeaturesScreen(viewModel: DashboardViewModel) {
    val subscriptions by viewModel.subscriptions.collectAsState()
    val scenarios by viewModel.scenarios.collectAsState()
    val members by viewModel.householdMembers.collectAsState()
    val error by viewModel.advancedError.collectAsState()
    val scope = rememberCoroutineScope()
    val monthlyBaseline = remember(subscriptions) {
        DashboardMetrics.summarize(subscriptions).monthlyByCurrency
    }
    var showScenarioEditor by remember { mutableStateOf(false) }
    var scenarioForAdjustment by remember { mutableStateOf<ScenarioWithAdjustments?>(null) }
    var pendingScenarioDeletion by remember { mutableStateOf<ScenarioWithAdjustments?>(null) }
    var showMemberEditor by remember { mutableStateOf(false) }
    var pendingMemberDeletion by remember { mutableStateOf<HouseholdMemberEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(
                    modifier = androidx.compose.ui.Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Plan with confidence",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "Test price changes and keep household shares organized.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("What-if scenarios", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        viewModel.clearAdvancedError()
                        showScenarioEditor = true
                    },
                ) {
                    Text("Add")
                }
            }
        }
        if (scenarios.isEmpty()) {
            item {
                Text(
                    "Create a scenario to estimate the monthly impact of price changes or new costs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(scenarios, key = { it.scenario.id }) { scenario ->
                ScenarioCard(
                    scenario = scenario,
                    monthlyBaseline = monthlyBaseline,
                    onAddAdjustment = {
                        viewModel.clearAdvancedError()
                        scenarioForAdjustment = scenario
                    },
                    onDelete = { pendingScenarioDeletion = scenario },
                    onDeleteAdjustment = { adjustmentId ->
                        scope.launch { viewModel.deleteScenarioAdjustment(adjustmentId) }
                    },
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Household members", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        viewModel.clearAdvancedError()
                        showMemberEditor = true
                    },
                ) {
                    Text("Add")
                }
            }
        }
        if (members.isEmpty()) {
            item {
                Text(
                    "Add household members to assign shares from subscription cards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(members, key = HouseholdMemberEntity::id) { member ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(member.name, style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { pendingMemberDeletion = member }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }
        error?.let { message ->
            item {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showScenarioEditor) {
        NameEntryDialog(
            title = "New scenario",
            label = "Scenario name",
            confirmLabel = "Create",
            onDismiss = {
                showScenarioEditor = false
                viewModel.clearAdvancedError()
            },
            onSave = { name ->
                scope.launch {
                    if (viewModel.createScenario(name)) showScenarioEditor = false
                }
            },
            error = error,
        )
    }
    scenarioForAdjustment?.let { scenario ->
        ScenarioAdjustmentDialog(
            scenario = scenario.scenario.name,
            defaultCurrency = monthlyBaseline.firstOrNull()?.currencyCode ?: "INR",
            onDismiss = {
                scenarioForAdjustment = null
                viewModel.clearAdvancedError()
            },
            onSave = { description, amountMinorUnits, currencyCode, isIncrease ->
                val delta = if (isIncrease) amountMinorUnits else -amountMinorUnits
                scope.launch {
                    if (
                        viewModel.addScenarioAdjustment(
                            scenario.scenario.id,
                            description,
                            currencyCode,
                            delta,
                        )
                    ) {
                        scenarioForAdjustment = null
                    }
                }
            },
            error = error,
        )
    }
    pendingScenarioDeletion?.let { scenario ->
        AlertDialog(
            onDismissRequest = {
                pendingScenarioDeletion = null
                viewModel.clearAdvancedError()
            },
            title = { Text("Delete ${scenario.scenario.name}?") },
            text = { Text("All adjustments in this scenario will also be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (viewModel.deleteScenario(scenario.scenario.id)) {
                                pendingScenarioDeletion = null
                            }
                        }
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingScenarioDeletion = null
                    viewModel.clearAdvancedError()
                }) {
                    Text("Cancel")
                }
            },
        )
    }
    if (showMemberEditor) {
        NameEntryDialog(
            title = "Add household member",
            label = "Name",
            confirmLabel = "Add",
            onDismiss = {
                showMemberEditor = false
                viewModel.clearAdvancedError()
            },
            onSave = { name ->
                scope.launch {
                    if (viewModel.addHouseholdMember(name)) showMemberEditor = false
                }
            },
            error = error,
        )
    }
    pendingMemberDeletion?.let { member ->
        AlertDialog(
            onDismissRequest = {
                pendingMemberDeletion = null
                viewModel.clearAdvancedError()
            },
            title = { Text("Remove ${member.name}?") },
            text = { Text("Their contribution assignments will also be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (viewModel.deleteHouseholdMember(member.id)) {
                                pendingMemberDeletion = null
                            }
                        }
                    },
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingMemberDeletion = null
                    viewModel.clearAdvancedError()
                }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ScenarioCard(
    scenario: ScenarioWithAdjustments,
    monthlyBaseline: List<CurrencyTotal>,
    onAddAdjustment: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAdjustment: (String) -> Unit,
) {
    val projection = ScenarioMetrics.project(monthlyBaseline, scenario.adjustments)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(scenario.scenario.name, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDelete) { Text("Delete") }
            }
            if (projection.isEmpty()) {
                Text("No monthly baseline or adjustments yet.")
            } else {
                projection.forEach { row ->
                    Text(
                        "${row.currencyCode}: ${formatMinorUnits(row.currentMonthlyMinorUnits, row.currencyCode)}" +
                            " ${formatSignedMinorUnits(row.monthlyChangeMinorUnits, row.currencyCode)}" +
                            " = ${formatMinorUnits(row.projectedMonthlyMinorUnits, row.currencyCode)} / month",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            scenario.adjustments.sortedBy { it.createdAtEpochMillis }.forEach { adjustment ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${adjustment.description} · " +
                            "${formatSignedMinorUnits(adjustment.monthlyDeltaMinorUnits, adjustment.currencyCode)} / month",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = { onDeleteAdjustment(adjustment.id) }) {
                        Text("Remove")
                    }
                }
            }
            TextButton(onClick = onAddAdjustment) { Text("Add monthly adjustment") }
        }
    }
}

@Composable
private fun NameEntryDialog(
    title: String,
    label: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    error: String?,
) {
    var name by remember(title) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(label) },
                    singleLine = true,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ScenarioAdjustmentDialog(
    scenario: String,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, Boolean) -> Unit,
    error: String?,
) {
    var description by remember(scenario) { mutableStateOf("") }
    var amount by remember(scenario) { mutableStateOf("") }
    var amountError by remember(scenario) { mutableStateOf<String?>(null) }
    var currencyCode by remember(scenario, defaultCurrency) { mutableStateOf(defaultCurrency) }
    var isIncrease by remember(scenario) { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust $scenario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What changes?") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isIncrease,
                        onClick = { isIncrease = true },
                        label = { Text("Increase") },
                    )
                    FilterChip(
                        selected = !isIncrease,
                        onClick = { isIncrease = false },
                        label = { Text("Decrease") },
                    )
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        amountError = null
                    },
                    label = { Text("Monthly amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = currencyCode,
                    onValueChange = { currencyCode = it.uppercase() },
                    label = { Text("Currency code") },
                    singleLine = true,
                )
                Text(
                    "Projection is grouped by currency; it does not convert exchange rates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                amountError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = MoneyParser.parseMinorUnits(amount)
                    if (parsed == null || parsed <= 0L) {
                        amountError = "Enter a positive amount with up to two decimal places."
                    } else {
                        onSave(description, parsed, currencyCode, isIncrease)
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatMinorUnits(amountMinorUnits: Long, currencyCode: String): String =
    formatMinorUnits(BigDecimal.valueOf(amountMinorUnits), currencyCode)

private fun formatMinorUnits(amountMinorUnits: BigDecimal, currencyCode: String): String =
    NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        currency = Currency.getInstance(currencyCode)
    }.format(amountMinorUnits.movePointLeft(2))

private fun formatSignedMinorUnits(amountMinorUnits: Long, currencyCode: String): String {
    val sign = if (amountMinorUnits >= 0L) "+" else "−"
    val amount = if (amountMinorUnits == Long.MIN_VALUE) {
        BigDecimal.valueOf(Long.MAX_VALUE).add(BigDecimal.ONE)
    } else {
        BigDecimal.valueOf(kotlin.math.abs(amountMinorUnits))
    }
    return sign + NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        currency = Currency.getInstance(currencyCode)
    }.format(amount.movePointLeft(2))
}
