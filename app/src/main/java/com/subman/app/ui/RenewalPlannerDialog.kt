package com.subman.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.subman.app.data.MoneyParser
import com.subman.app.data.local.PlanRow
import com.subman.app.data.local.SubscriptionRow
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.launch

private data class RenewalChoice(
    val decision: String,
    val title: String,
    val description: String,
)

private val renewalChoices = listOf(
    RenewalChoice("REPEAT_CURRENT", "Repeat current plan", "Use the current pack and price again."),
    RenewalChoice("CHANGE_PLAN", "Choose a saved plan", "Select another pack saved for this service."),
    RenewalChoice("CUSTOM", "Create a custom renewal", "Set a different pack, price, validity, or date."),
    RenewalChoice("DECIDE_LATER", "Decide later", "Keep the date, but leave the amount undecided."),
    RenewalChoice("SKIP", "Skip this renewal", "Skip this cycle and continue planning later renewals."),
    RenewalChoice("DISCONTINUE", "Discontinue after this renewal", "Stop future renewals after this date."),
)

@Composable
fun RenewalPlannerDialog(
    viewModel: DashboardViewModel,
    subscription: SubscriptionRow,
    onDismiss: () -> Unit,
) {
    val plans by viewModel.observePlans(subscription.serviceId).collectAsState(initial = emptyList())
    val operationError by viewModel.operationError.collectAsState()
    val currencyCode by viewModel.currencyCode.collectAsState()
    val scope = rememberCoroutineScope()
    val initialDecision = subscription.renewalDecision
        ?.takeIf { decision -> renewalChoices.any { it.decision == decision } }
        ?: "REPEAT_CURRENT"
    var decision by remember(subscription.id) { mutableStateOf(initialDecision) }
    var selectedPlanId by remember(subscription.id) {
        mutableStateOf(subscription.renewalPlanId ?: subscription.currentPlanId.orEmpty())
    }
    var customPlanName by remember(subscription.id) {
        mutableStateOf(
            if (initialDecision == "CUSTOM") subscription.nextPlanName.orEmpty() else "",
        )
    }
    var customAmount by remember(subscription.id) {
        mutableStateOf(
            if (initialDecision == "CUSTOM") {
                subscription.plannedAmountMinorUnits
                    ?.let { "%.2f".format(Locale.US, it / 100.0) }
                    .orEmpty()
            } else {
                ""
            },
        )
    }
    var customCycle by remember(subscription.id) {
        mutableStateOf(
            if (initialDecision == "CUSTOM") {
                subscription.nextBillingCycle ?: subscription.billingCycle ?: "Monthly"
            } else {
                subscription.billingCycle ?: "Monthly"
            },
        )
    }
    var customValidity by remember(subscription.id) {
        mutableStateOf(
            if (initialDecision == "CUSTOM") {
                subscription.nextValidityDays?.toString().orEmpty()
            } else {
                ""
            },
        )
    }
    var plannedDate by remember(subscription.id) {
        mutableStateOf(
            subscription.plannedDateEpochMillis
                ?: subscription.nextRenewalDateEpochMillis
                ?: LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
        )
    }
    var validationError by remember(subscription.id) { mutableStateOf<String?>(null) }
    val currentPlanLabel = subscription.planName ?: "Current plan"
    val currencyFormatter = remember(currencyCode) {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            currency = java.util.Currency.getInstance(currencyCode)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renewal planner · ${subscription.serviceName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Current plan · $currentPlanLabel · " +
                        (subscription.priceMinorUnits?.let {
                            currencyFormatter.format(it / 100.0)
                        } ?: "Amount not set"),
                    style = MaterialTheme.typography.bodyMedium,
                )
                renewalChoices.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { decision = choice.decision },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = decision == choice.decision,
                            onClick = { decision = choice.decision },
                        )
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(choice.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                choice.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                DateField(
                    label = "Planned renewal date",
                    value = plannedDate,
                    onValueChange = { plannedDate = it ?: plannedDate },
                )

                when (decision) {
                    "CHANGE_PLAN" -> SavedPlanPicker(
                        plans = plans,
                        selectedPlanId = selectedPlanId,
                        currencyFormatter = currencyFormatter,
                        onSelect = { selectedPlanId = it },
                    )
                    "CUSTOM" -> {
                        OutlinedTextField(
                            value = customPlanName,
                            onValueChange = { customPlanName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("New plan / pack name") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = customAmount,
                            onValueChange = { customAmount = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Amount ($currencyCode)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                        )
                        SelectionField(
                            label = "Billing cycle",
                            selected = customCycle,
                            options = billingCycles,
                            onSelected = { customCycle = it },
                        )
                        OutlinedTextField(
                            value = customValidity,
                            onValueChange = { customValidity = it.filter(Char::isDigit) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Validity in days (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                        Text(
                            "This custom pack is saved with the service for future renewals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    "DECIDE_LATER" -> Text(
                        "No amount will be included in expected-spending totals until you choose a plan.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    "SKIP" -> Text(
                        "This renewal will be marked skipped. Later renewal dates will still be planned.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    "DISCONTINUE" -> Text(
                        "Future renewal events will be removed. The current subscription and history are kept.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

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
                    val customAmountMinorUnits = if (decision == "CUSTOM") {
                        MoneyParser.parseMinorUnits(customAmount)
                    } else {
                        null
                    }
                    val validity = customValidity.toIntOrNull()
                    when {
                        decision == "CHANGE_PLAN" &&
                            plans.none { it.id == selectedPlanId } ->
                            validationError = "Choose a saved plan or create a custom renewal."
                        decision == "CUSTOM" && customPlanName.isBlank() ->
                            validationError = "Enter a name for the custom plan."
                        decision == "CUSTOM" &&
                            (customAmountMinorUnits == null || customAmountMinorUnits <= 0L) ->
                            validationError = "Enter a valid amount greater than zero."
                        decision == "CUSTOM" && customValidity.isNotBlank() &&
                            (validity == null || validity <= 0) ->
                            validationError = "Validity must be a positive number of days."
                        else -> {
                            validationError = null
                            scope.launch {
                                val saved = viewModel.saveRenewalPlan(
                                    subscription = subscription,
                                    decision = decision,
                                    plannedDateEpochMillis = plannedDate,
                                    selectedPlan = plans.firstOrNull { it.id == selectedPlanId },
                                    customPlanName = customPlanName,
                                    customAmountMinorUnits = customAmountMinorUnits,
                                    customBillingCycle = customCycle,
                                    customValidityDays = validity,
                                    existingCustomPlanId = subscription.renewalPlanId
                                        ?.takeIf { subscription.renewalDecision == "CUSTOM" },
                                    currencyCode = currencyCode,
                                )
                                if (saved) onDismiss()
                            }
                        }
                    }
                },
            ) {
                Text("Save renewal plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun SavedPlanPicker(
    plans: List<PlanRow>,
    selectedPlanId: String,
    currencyFormatter: NumberFormat,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Saved plans", style = MaterialTheme.typography.titleSmall)
        if (plans.isEmpty()) {
            Text(
                "No saved plans yet. Create a custom renewal to add one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            plans.forEach { plan ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(plan.id) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedPlanId == plan.id,
                        onClick = { onSelect(plan.id) },
                    )
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(plan.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${currencyFormatter.format(plan.priceMinorUnits / 100.0)} · " +
                                "${plan.billingCycle}" +
                                (plan.validityDays?.let { " · $it days" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

internal fun renewalDecisionLabel(decision: String): String =
    when (decision) {
        "REPEAT_CURRENT" -> "Repeat current plan"
        "CHANGE_PLAN" -> "Plan change"
        "CUSTOM" -> "Custom plan"
        "DECIDE_LATER" -> "Decide later"
        "SKIP" -> "Skipped"
        "DISCONTINUE" -> "Discontinuing"
        else -> decision.lowercase().replaceFirstChar { it.uppercase() }
    }
