package com.subman.app.ui

import android.Manifest
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.subman.app.data.local.SubscriptionRow
import java.util.Locale
import kotlinx.coroutines.launch

private val reminderLeadDays = listOf(0, 1, 3, 5, 7, 15)

@Composable
fun ReminderSettingsDialog(
    viewModel: DashboardViewModel,
    subscription: SubscriptionRow,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reminderRuleFlow = remember(subscription.id) {
        viewModel.observeReminderRule(subscription.id)
    }
    val savedRule by reminderRuleFlow.collectAsState(initial = null)
    val remindersEnabled by viewModel.remindersEnabled.collectAsState()
    val defaultDays by viewModel.defaultReminderDays.collectAsState()
    val defaultHour by viewModel.defaultReminderHour.collectAsState()
    val defaultMinute by viewModel.defaultReminderMinute.collectAsState()
    val defaultRepeat by viewModel.defaultRepeatDaily.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    var enabled by remember(subscription.id) { mutableStateOf(false) }
    var daysBefore by remember(subscription.id) { mutableStateOf(defaultDays) }
    var hourOfDay by remember(subscription.id) { mutableStateOf(defaultHour) }
    var minute by remember(subscription.id) { mutableStateOf(defaultMinute) }
    var repeatDaily by remember(subscription.id) { mutableStateOf(defaultRepeat) }
    var permissionError by remember(subscription.id) { mutableStateOf(false) }

    LaunchedEffect(savedRule, defaultDays, defaultHour, defaultMinute, defaultRepeat) {
        val rule = savedRule
        if (rule != null) {
            enabled = rule.enabled
            daysBefore = rule.daysBefore
            hourOfDay = rule.hourOfDay
            minute = rule.minute
            repeatDaily = rule.repeatDaily
        } else {
            daysBefore = defaultDays
            hourOfDay = defaultHour
            minute = defaultMinute
            repeatDaily = defaultRepeat
        }
    }

    fun saveRule() {
        scope.launch {
            if (
                viewModel.saveReminderRule(
                    subscription = subscription,
                    enabled = enabled,
                    daysBefore = daysBefore,
                    hourOfDay = hourOfDay,
                    minute = minute,
                    repeatDaily = repeatDaily,
                )
            ) {
                onDismiss()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionError = !granted
        if (granted) saveRule()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder · ${subscription.serviceName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable reminder", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (remindersEnabled) "Global reminders are enabled."
                            else "Global reminders are off in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text("Remind me before renewal", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    reminderLeadDays.forEach { days ->
                        FilterChip(
                            selected = daysBefore == days,
                            onClick = { daysBefore = days },
                            label = { Text(if (days == 0) "On date" else "$days days") },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reminder time")
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, selectedMinute ->
                                    hourOfDay = hour
                                    minute = selectedMinute
                                },
                                hourOfDay,
                                minute,
                                android.text.format.DateFormat.is24HourFormat(context),
                            ).show()
                        },
                    ) {
                        Text(formatTime(hourOfDay, minute))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Repeat daily")
                        Text(
                            "Keep reminding until you snooze or turn this reminder off.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = repeatDaily, onCheckedChange = { repeatDaily = it })
                }
                if (permissionError) {
                    Text(
                        "Allow notifications for SubMan in Android settings to receive reminders.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                operationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (enabled && remindersEnabled && !hasNotificationPermission(context)) {
                        if (
                            Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            permissionError = true
                        }
                    } else {
                        permissionError = false
                        saveRule()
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
}

@Composable
fun ReminderPreferencesPanel(viewModel: DashboardViewModel) {
    val context = LocalContext.current
    val remindersEnabled by viewModel.remindersEnabled.collectAsState()
    val daysBefore by viewModel.defaultReminderDays.collectAsState()
    val hourOfDay by viewModel.defaultReminderHour.collectAsState()
    val minute by viewModel.defaultReminderMinute.collectAsState()
    val repeatDaily by viewModel.defaultRepeatDaily.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    var permissionError by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionError = !granted
        if (granted) viewModel.setRemindersEnabled(true)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Reminders", style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Enable all configured reminders")
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            permissionError = false
                            viewModel.setRemindersEnabled(false)
                        } else if (hasNotificationPermission(context)) {
                            viewModel.setRemindersEnabled(true)
                        } else if (
                            Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            permissionError = true
                        }
                    },
                )
            }
            Text("Default reminder lead time", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                reminderLeadDays.forEach { days ->
                    FilterChip(
                        selected = daysBefore == days,
                        onClick = { viewModel.setDefaultReminderDays(days) },
                        label = { Text(if (days == 0) "On date" else "$days days") },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Default reminder time")
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, selectedMinute ->
                                viewModel.setDefaultReminderTime(hour, selectedMinute)
                            },
                            hourOfDay,
                            minute,
                            android.text.format.DateFormat.is24HourFormat(context),
                        ).show()
                    },
                ) {
                    Text(formatTime(hourOfDay, minute))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Repeat reminders daily by default")
                Switch(
                    checked = repeatDaily,
                    onCheckedChange = viewModel::setDefaultRepeatDaily,
                )
            }
            if (permissionError) {
                Text(
                    "Allow notifications in Android settings to receive renewal reminders.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (remindersEnabled && !hasNotificationPermission(context)) {
                Text(
                    "Android notifications are currently blocked for SubMan.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            operationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean {
    if (
        Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
}

private fun formatTime(hour: Int, minute: Int): String =
    String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
