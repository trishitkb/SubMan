package com.subman.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.subman.app.data.MoneyParser
import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.model.ServicePreset
import com.subman.app.data.model.ServicePresets
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val subscriptionStatuses = listOf(
    "ACTIVE",
    "PLANNED",
    "PAUSED",
    "EXPIRED",
    "CANCELLED",
    "ARCHIVED",
)

internal val billingCycles = listOf(
    "Daily",
    "Weekly",
    "Monthly",
    "Quarterly",
    "Half-yearly",
    "Yearly",
    "Custom",
)

@Composable
fun SubscriptionManagementScreen(
    viewModel: DashboardViewModel,
    onEdit: (SubscriptionRow) -> Unit,
    onPlanRenewal: (SubscriptionRow) -> Unit,
    onManageReminders: (SubscriptionRow) -> Unit,
) {
    val subscriptions by viewModel.subscriptions.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var sortExpanded by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Next renewal") }
    var pendingArchive by remember { mutableStateOf<SubscriptionRow?>(null) }
    val scope = rememberCoroutineScope()
    val currencyFormatter = remember(currencyCode) {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            currency = java.util.Currency.getInstance(currencyCode)
        }
    }
    val today = LocalDate.now()
    val upcomingStart = today.atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    val upcomingUntil = today.plusDays(7)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val filteredSubscriptions = subscriptions
        .filter { subscription ->
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "Upcoming" -> (subscription.plannedDateEpochMillis
                    ?: subscription.nextRenewalDateEpochMillis)?.let { dueDate ->
                    (subscription.status == "ACTIVE" || subscription.status == "PLANNED") &&
                        dueDate >= upcomingStart && dueDate < upcomingUntil
                } == true
                else -> subscription.status.equals(selectedFilter, ignoreCase = true)
            }
            val matchesSearch = search.isBlank() ||
                subscription.serviceName.contains(search.trim(), ignoreCase = true) ||
                subscription.category.contains(search.trim(), ignoreCase = true) ||
                subscription.planName.orEmpty().contains(search.trim(), ignoreCase = true) ||
                subscription.nextPlanName.orEmpty().contains(search.trim(), ignoreCase = true)
            matchesFilter && matchesSearch
        }
        .let { list ->
            when (sortBy) {
                "Highest price" -> list.sortedByDescending { it.priceMinorUnits ?: -1 }
                "Lowest price" -> list.sortedBy { it.priceMinorUnits ?: Long.MAX_VALUE }
                "Alphabetical" -> list.sortedBy { it.serviceName.lowercase() }
                "Category" -> list.sortedBy { it.category.lowercase() }
                "Recently added" -> list.sortedByDescending { it.createdAtEpochMillis }
                else -> list.sortedBy {
                    it.plannedDateEpochMillis ?: it.nextRenewalDateEpochMillis ?: Long.MAX_VALUE
                }
            }
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Subscriptions", style = MaterialTheme.typography.headlineMedium)
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search subscriptions") },
                singleLine = true,
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "All",
                    "Active",
                    "Upcoming",
                    "Planned",
                    "Paused",
                    "Expired",
                    "Cancelled",
                    "Archived",
                )
                    .forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                        )
                    }
            }
        }
        item {
            Box {
                TextButton(onClick = { sortExpanded = true }) {
                    Text("Sort: $sortBy")
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                ) {
                    listOf(
                        "Next renewal",
                        "Highest price",
                        "Lowest price",
                        "Recently added",
                        "Alphabetical",
                        "Category",
                    )
                        .forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    sortBy = option
                                    sortExpanded = false
                                },
                            )
                        }
                }
            }
        }
        if (filteredSubscriptions.isEmpty()) {
            item {
                Text(
                    if (subscriptions.isEmpty()) {
                        "No subscriptions yet. Add one to start planning renewals."
                    } else {
                        "No subscriptions match these filters."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filteredSubscriptions, key = { it.id }) { subscription ->
                SubscriptionCard(
                    subscription = subscription,
                    currencyFormatter = currencyFormatter,
                    onEdit = { onEdit(subscription) },
                    onPlanRenewal = { onPlanRenewal(subscription) },
                    onManageReminders = { onManageReminders(subscription) },
                    onArchive = {
                        viewModel.clearOperationError()
                        pendingArchive = subscription
                    },
                )
            }
        }
    }

    pendingArchive?.let { subscription ->
        AlertDialog(
            onDismissRequest = {
                pendingArchive = null
                viewModel.clearOperationError()
            },
            title = { Text("Archive ${subscription.serviceName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This removes it from active planning but keeps its history.")
                    operationError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            if (viewModel.archiveSubscription(subscription.id)) {
                                pendingArchive = null
                            }
                        }
                    },
                ) {
                    Text("Archive")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingArchive = null
                        viewModel.clearOperationError()
                    },
                ) {
                    Text("Keep")
                }
            },
        )
    }
}

@Composable
private fun SubscriptionCard(
    subscription: SubscriptionRow,
    currencyFormatter: NumberFormat,
    onEdit: () -> Unit,
    onPlanRenewal: () -> Unit,
    onManageReminders: () -> Unit,
    onArchive: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(subscription.serviceName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(
                            subscription.category,
                            subscription.planName,
                            subscription.status.lowercase().replaceFirstChar { it.uppercase() },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                subscription.priceMinorUnits?.let { price ->
                    Text(
                        currencyFormatter.format(java.math.BigDecimal.valueOf(price, 2)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            (subscription.plannedDateEpochMillis ?: subscription.nextRenewalDateEpochMillis)?.let { date ->
                Text(
                    "Next renewal · ${formatDate(date)}" +
                        (subscription.renewalDecision?.let { decision ->
                            " · ${subscription.nextPlanName ?: renewalDecisionLabel(decision)}"
                        } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) {
                    Text("Edit")
                }
                TextButton(onClick = onPlanRenewal) {
                    Text("Plan renewal")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onManageReminders) {
                    Text("Reminders")
                }
                if (!subscription.status.equals("ARCHIVED", ignoreCase = true)) {
                    TextButton(onClick = onArchive) {
                        Text("Archive")
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionEditorDialog(
    viewModel: DashboardViewModel,
    initial: SubscriptionRow?,
    onDismiss: () -> Unit,
) {
    val currencyCode by viewModel.currencyCode.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(initial?.id) { mutableStateOf(initial?.serviceName.orEmpty()) }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: "Entertainment") }
    var planName by remember(initial?.id) { mutableStateOf(initial?.planName.orEmpty()) }
    var amount by remember(initial?.id) {
        mutableStateOf(initial?.priceMinorUnits?.let { "%.2f".format(Locale.US, it / 100.0) }.orEmpty())
    }
    var billingCycle by remember(initial?.id) { mutableStateOf(initial?.billingCycle ?: "Monthly") }
    var validityDays by remember(initial?.id) {
        mutableStateOf(initial?.validityDays?.toString().orEmpty())
    }
    var status by remember(initial?.id) { mutableStateOf(initial?.status ?: "ACTIVE") }
    var website by remember(initial?.id) { mutableStateOf(initial?.website.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var autoRenew by remember(initial?.id) { mutableStateOf(initial?.autoRenew ?: false) }
    var startDate by remember(initial?.id) { mutableStateOf(initial?.startDateEpochMillis) }
    var renewalDate by remember(initial?.id) {
        mutableStateOf(initial?.nextRenewalDateEpochMillis)
    }
    var validationError by remember(initial?.id) { mutableStateOf<String?>(null) }
    var showPresets by remember { mutableStateOf(false) }
    val amountLabel = "Amount ($currencyCode)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add subscription" else "Edit subscription") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showPresets = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Browse service presets")
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Service name") },
                    singleLine = true,
                )
                SelectionField(
                    label = "Category",
                    selected = category,
                    options = ServicePresets.categories,
                    onSelected = { category = it },
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = planName,
                    onValueChange = { planName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Plan / pack name (optional)") },
                    singleLine = true,
                )
                SelectionField(
                    label = "Billing cycle",
                    selected = billingCycle,
                    options = billingCycles,
                    onSelected = { billingCycle = it },
                )
                OutlinedTextField(
                    value = validityDays,
                    onValueChange = { validityDays = it.filter(Char::isDigit) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Validity in days (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                SelectionField(
                    label = "Status",
                    selected = status.lowercase().replaceFirstChar { it.uppercase() },
                    options = subscriptionStatuses.map {
                        it.lowercase().replaceFirstChar { character -> character.uppercase() }
                    },
                    onSelected = { status = it.uppercase() },
                )
                DateField(
                    label = "Start date",
                    value = startDate,
                    onValueChange = { startDate = it },
                )
                DateField(
                    label = "Next renewal date",
                    value = renewalDate,
                    onValueChange = { renewalDate = it },
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Website (optional)") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Auto-renew")
                    Switch(checked = autoRenew, onCheckedChange = { autoRenew = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                )
                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
                operationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceMinorUnits = MoneyParser.parseMinorUnits(amount)
                    val validity = validityDays.toIntOrNull()
                    when {
                        name.isBlank() -> validationError = "Enter a service name."
                        priceMinorUnits == null || priceMinorUnits <= 0L ->
                            validationError = "Enter a valid amount greater than zero."
                        validityDays.isNotBlank() && (validity == null || validity <= 0) ->
                            validationError = "Validity must be a positive number of days."
                        startDate != null && renewalDate != null &&
                            renewalDate!! < startDate!! ->
                            validationError = "Next renewal date can't be before the start date."
                        else -> {
                            validationError = null
                            scope.launch {
                                val saved = viewModel.saveSubscription(
                                    existing = initial,
                                    name = name,
                                    category = category,
                                    website = website,
                                    planName = planName,
                                    priceMinorUnits = priceMinorUnits,
                                    currencyCode = currencyCode,
                                    billingCycle = billingCycle,
                                    validityDays = validity,
                                    status = status,
                                    startDateEpochMillis = startDate,
                                    nextRenewalDateEpochMillis = renewalDate,
                                    autoRenew = autoRenew,
                                    notes = notes,
                                )
                                if (saved) onDismiss()
                            }
                        }
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )

    if (showPresets) {
        PresetPickerDialog(
            onDismiss = { showPresets = false },
            onSelect = { preset ->
                name = preset.name
                category = preset.category
                showPresets = false
            },
        )
    }
}

@Composable
internal fun SelectionField(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            readOnly = true,
            trailingIcon = { Text("⌄") },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .semantics {
                    contentDescription = "$label: $selected"
                    role = Role.Button
                }
                .clickable { expanded = true },
        ) {}
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun DateField(
    label: String,
    value: Long?,
    onValueChange: (Long?) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                value?.let(::formatDate) ?: "Not set",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = {
                val currentDate = value?.let(::toLocalDate) ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        onValueChange(
                            LocalDate.of(year, month + 1, day)
                                .atStartOfDay(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli(),
                        )
                    },
                    currentDate.year,
                    currentDate.monthValue - 1,
                    currentDate.dayOfMonth,
                ).show()
            },
        ) {
            Text("Choose")
        }
        if (value != null) {
            TextButton(onClick = { onValueChange(null) }) {
                Text("Clear")
            }
        }
    }
}

@Composable
private fun PresetPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (ServicePreset) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filteredPresets = ServicePresets.all.filter {
        it.name.contains(search.trim(), ignoreCase = true) ||
            it.category.contains(search.trim(), ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a service") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search presets") },
                    singleLine = true,
                )
                filteredPresets.forEach { preset ->
                    TextButton(
                        onClick = { onSelect(preset) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(preset.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                preset.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (filteredPresets.isEmpty()) {
                    Text("No matching presets. Enter a custom service name.")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

private fun formatDate(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        .format(toLocalDate(epochMillis))

private fun toLocalDate(epochMillis: Long): LocalDate =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
