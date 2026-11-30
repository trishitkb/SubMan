package com.subman.app.ui

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.subman.app.data.RenewalEventGenerator
import com.subman.app.data.ReminderManager
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.CalendarExportEvent
import com.subman.app.data.IcsCalendarExporter
import com.subman.app.data.local.ActualSpendingRow
import com.subman.app.data.local.CalendarRenewalRow
import com.subman.app.data.local.PlanRow
import com.subman.app.data.local.ScenarioWithAdjustments
import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.RenewalPlanEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity
import com.subman.app.data.preferences.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import java.util.Currency

class DashboardViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderManager: ReminderManager,
) : ViewModel() {
    private val today = LocalDate.now()
    private val todayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val _operationError = MutableStateFlow<String?>(null)
    val operationError = _operationError.asStateFlow()
    private val _calendarError = MutableStateFlow<String?>(null)
    val calendarError = _calendarError.asStateFlow()
    private val _advancedError = MutableStateFlow<String?>(null)
    val advancedError = _advancedError.asStateFlow()

    init {
        viewModelScope.launch {
            ensureCalendarEvents(
                fromEpochMillis = today.minusDays(30)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
                untilEpochMillis = today.plusMonths(13)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
            )
        }
    }

    val subscriptions: StateFlow<List<SubscriptionRow>> =
        subscriptionRepository.observeSubscriptions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val actualSpending: StateFlow<List<ActualSpendingRow>> =
        subscriptionRepository.observeActualSpending()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currencyCode: StateFlow<String> =
        settingsRepository.currencyCode
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    val theme: StateFlow<String> =
        settingsRepository.theme
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "LIGHT")

    val remindersEnabled: StateFlow<Boolean> =
        settingsRepository.remindersEnabled
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val defaultReminderDays: StateFlow<Int> =
        settingsRepository.defaultReminderDays
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 3)

    val defaultReminderHour: StateFlow<Int> =
        settingsRepository.defaultReminderHour
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 9)

    val defaultReminderMinute: StateFlow<Int> =
        settingsRepository.defaultReminderMinute
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val defaultRepeatDaily: StateFlow<Boolean> =
        settingsRepository.defaultRepeatDaily
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val monthlyLimitMinorUnits: StateFlow<Long?> =
        settingsRepository.monthlyLimitMinorUnits
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val scenarios: StateFlow<List<ScenarioWithAdjustments>> =
        subscriptionRepository.observeScenarios()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val householdMembers =
        subscriptionRepository.observeHouseholdMembers()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeCalendarEvents(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
    ) = subscriptionRepository.observeCalendarEvents(
        fromEpochMillis = fromEpochMillis,
        untilEpochMillis = untilEpochMillis,
        todayStartEpochMillis = todayStart,
    )

    fun observeUpcomingRenewals(fromEpochMillis: Long, untilEpochMillis: Long) =
        subscriptionRepository.observeUpcomingRenewals(fromEpochMillis, untilEpochMillis)

    fun observePlans(serviceId: String) = subscriptionRepository.observePlans(serviceId)

    fun observePriceHistory(subscriptionId: String) =
        subscriptionRepository.observePriceHistory(subscriptionId)

    fun observeContributions(subscriptionId: String) =
        subscriptionRepository.observeContributions(subscriptionId)

    suspend fun createScenario(name: String): Boolean {
        _advancedError.value = null
        val normalizedName = name.trim()
        if (normalizedName.isEmpty() || normalizedName.length > 60) {
            _advancedError.value = "Scenario names must be 1–60 characters."
            return false
        }
        return try {
            subscriptionRepository.createScenario(normalizedName)
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to create scenario", exception)
            _advancedError.value = "Couldn't create this scenario."
            false
        }
    }

    suspend fun deleteScenario(scenarioId: String): Boolean =
        runAdvancedDatabaseOperation("delete scenario") {
            subscriptionRepository.deleteScenario(scenarioId)
        }

    suspend fun addScenarioAdjustment(
        scenarioId: String,
        description: String,
        currencyCode: String,
        monthlyDeltaMinorUnits: Long,
    ): Boolean {
        _advancedError.value = null
        val normalizedDescription = description.trim()
        if (normalizedDescription.isEmpty() || normalizedDescription.length > 80) {
            _advancedError.value = "Adjustment labels must be 1–80 characters."
            return false
        }
        if (monthlyDeltaMinorUnits == 0L || !isValidCurrency(currencyCode)) {
            _advancedError.value = "Enter a non-zero monthly change and valid currency."
            return false
        }
        return runAdvancedDatabaseOperation("add scenario adjustment") {
            subscriptionRepository.addScenarioAdjustment(
                scenarioId,
                normalizedDescription,
                currencyCode,
                monthlyDeltaMinorUnits,
            )
        }
    }

    suspend fun deleteScenarioAdjustment(adjustmentId: String): Boolean =
        runAdvancedDatabaseOperation("delete scenario adjustment") {
            subscriptionRepository.deleteScenarioAdjustment(adjustmentId)
        }

    suspend fun addHouseholdMember(name: String): Boolean {
        _advancedError.value = null
        val normalizedName = name.trim()
        if (normalizedName.isEmpty() || normalizedName.length > 60) {
            _advancedError.value = "Member names must be 1–60 characters."
            return false
        }
        return runAdvancedDatabaseOperation("add household member") {
            subscriptionRepository.addHouseholdMember(normalizedName)
        }
    }

    suspend fun deleteHouseholdMember(memberId: String): Boolean =
        runAdvancedDatabaseOperation("delete household member") {
            subscriptionRepository.deleteHouseholdMember(memberId)
        }

    suspend fun saveContribution(
        subscriptionId: String,
        memberId: String,
        existingContributionId: String?,
        amountMinorUnits: Long,
        currencyCode: String,
    ): Boolean {
        _advancedError.value = null
        if (amountMinorUnits <= 0L || !isValidCurrency(currencyCode)) {
            _advancedError.value = "Enter a positive contribution and valid currency."
            return false
        }
        return runAdvancedDatabaseOperation("save household contribution") {
            subscriptionRepository.saveContribution(
                subscriptionId,
                memberId,
                existingContributionId,
                amountMinorUnits,
                currencyCode,
            )
        }
    }

    suspend fun deleteContribution(contributionId: String): Boolean =
        runAdvancedDatabaseOperation("delete household contribution") {
            subscriptionRepository.deleteContribution(contributionId)
        }

    fun clearAdvancedError() {
        _advancedError.value = null
    }

    suspend fun createBackup(): ByteArray =
        subscriptionRepository.createBackup(settingsRepository.backupSettings())

    suspend fun restoreBackup(bytes: ByteArray) {
        reminderManager.cancelScheduledReminders()
        try {
            val settings = subscriptionRepository.restoreBackup(bytes)
            settingsRepository.restoreSettings(settings)
        } finally {
            reminderManager.rescheduleAll()
        }
        ensureCalendarEvents(
            fromEpochMillis = todayStart,
            untilEpochMillis = today.plusMonths(13)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli(),
        )
    }

    suspend fun exportSubscriptionsCsv(): String =
        subscriptionRepository.exportSubscriptionsCsv()

    suspend fun importSubscriptionsCsv(csv: String): Int {
        val importedCount = subscriptionRepository.importSubscriptionsCsv(csv)
        if (importedCount > 0) {
            reminderManager.rescheduleAll()
            ensureCalendarEvents(
                fromEpochMillis = todayStart,
                untilEpochMillis = today.plusMonths(13)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
            )
        }
        return importedCount
    }

    suspend fun exportCalendarIcs(): String {
        val zone = ZoneId.systemDefault()
        val fromDate = LocalDate.now(zone)
        val untilDate = fromDate.plusMonths(13)
        val fromEpochMillis = fromDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val untilEpochMillis = untilDate.atStartOfDay(zone).toInstant().toEpochMilli()
        subscriptionRepository.ensureRenewalEvents(fromEpochMillis, untilEpochMillis)
        val events = subscriptionRepository
            .upcomingRenewals(fromEpochMillis, untilEpochMillis)
            .map {
                CalendarExportEvent(
                    id = it.id,
                    serviceName = it.serviceName,
                    dueDateEpochMillis = it.dueDateEpochMillis,
                    amountMinorUnits = it.expectedAmountMinorUnits,
                    currencyCode = it.currencyCode,
                    status = it.status,
                    decision = it.renewalDecision,
                )
            }
        return IcsCalendarExporter.export(events, zone, Instant.now())
    }

    fun observeReminderRule(subscriptionId: String) =
        subscriptionRepository.observeReminderRule(subscriptionId)

    suspend fun saveReminderRule(
        subscription: SubscriptionRow,
        enabled: Boolean,
        daysBefore: Int,
        hourOfDay: Int,
        minute: Int,
        repeatDaily: Boolean,
    ): Boolean {
        _operationError.value = null
        if (daysBefore < 0 || hourOfDay !in 0..23 || minute !in 0..59) {
            _operationError.value = "Choose a valid reminder lead time and time of day."
            return false
        }
        return try {
            reminderManager.saveRule(
                ReminderRuleEntity(
                    id = subscription.id,
                    subscriptionId = subscription.id,
                    daysBefore = daysBefore,
                    hourOfDay = hourOfDay,
                    minute = minute,
                    enabled = enabled,
                    repeatDaily = repeatDaily,
                ),
            )
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to save reminder rule", exception)
            _operationError.value = "Couldn't save this reminder. Please try again."
            false
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _operationError.value = null
            try {
                reminderManager.setGlobalEnabled(enabled)
            } catch (exception: SQLiteException) {
                Log.e("SubMan", "Unable to update global reminder setting", exception)
                _operationError.value = "Couldn't update reminder settings. Please try again."
            }
        }
    }

    fun setDefaultReminderDays(days: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultReminderDays(days)
        }
    }

    fun setDefaultReminderTime(hourOfDay: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultReminderTime(hourOfDay, minute)
        }
    }

    fun setDefaultRepeatDaily(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDefaultRepeatDaily(enabled)
        }
    }

    fun setMonthlyLimitMinorUnits(limitMinorUnits: Long?) {
        viewModelScope.launch {
            settingsRepository.setMonthlyLimitMinorUnits(limitMinorUnits)
        }
    }

    suspend fun ensureCalendarEvents(fromEpochMillis: Long, untilEpochMillis: Long) {
        _calendarError.value = null
        try {
            subscriptionRepository.ensureRenewalEvents(fromEpochMillis, untilEpochMillis)
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to generate renewal events", exception)
            _calendarError.value = "Couldn't load renewal events. Please try again."
        }
    }

    fun clearCalendarError() {
        _calendarError.value = null
    }

    suspend fun saveRenewalPlan(
        subscription: SubscriptionRow,
        decision: String,
        plannedDateEpochMillis: Long,
        selectedPlan: PlanRow?,
        customPlanName: String,
        customAmountMinorUnits: Long?,
        customBillingCycle: String,
        customValidityDays: Int?,
        existingCustomPlanId: String?,
        currencyCode: String,
    ): Boolean {
        _operationError.value = null
        val customPlan = if (decision == "CUSTOM") {
            if (customPlanName.isBlank() || customAmountMinorUnits == null ||
                customAmountMinorUnits <= 0L ||
                (customValidityDays != null && customValidityDays <= 0)
            ) {
                _operationError.value = "Enter a valid custom plan name, amount, and validity."
                return false
            }
            PlanEntity(
                id = existingCustomPlanId ?: UUID.randomUUID().toString(),
                serviceId = subscription.serviceId,
                name = customPlanName.trim(),
                priceMinorUnits = customAmountMinorUnits,
                currencyCode = currencyCode,
                billingCycle = customBillingCycle,
                validityDays = customValidityDays,
                features = null,
            )
        } else {
            null
        }

        val plannedPlanId: String?
        val amountMinorUnits: Long
        val plannedCurrencyCode: String
        when (decision) {
            "REPEAT_CURRENT" -> {
                if (subscription.currentPlanId == null || subscription.priceMinorUnits == null) {
                    _operationError.value = "This subscription has no current plan to repeat."
                    return false
                }
                plannedPlanId = subscription.currentPlanId
                amountMinorUnits = subscription.priceMinorUnits
                plannedCurrencyCode = subscription.currencyCode ?: currencyCode
            }
            "CHANGE_PLAN" -> {
                if (selectedPlan == null || selectedPlan.serviceId != subscription.serviceId) {
                    _operationError.value = "Choose a saved plan for this service."
                    return false
                }
                plannedPlanId = selectedPlan.id
                amountMinorUnits = selectedPlan.priceMinorUnits
                plannedCurrencyCode = selectedPlan.currencyCode
            }
            "CUSTOM" -> {
                plannedPlanId = requireNotNull(customPlan).id
                amountMinorUnits = requireNotNull(customAmountMinorUnits)
                plannedCurrencyCode = currencyCode
            }
            "DECIDE_LATER", "SKIP", "DISCONTINUE" -> {
                plannedPlanId = null
                amountMinorUnits = 0L
                plannedCurrencyCode = currencyCode
            }
            else -> {
                _operationError.value = "Choose a renewal option."
                return false
            }
        }

        val renewalPlan = RenewalPlanEntity(
            id = subscription.id,
            subscriptionId = subscription.id,
            planId = plannedPlanId,
            plannedDateEpochMillis = plannedDateEpochMillis,
            decision = decision,
            amountMinorUnits = amountMinorUnits,
            currencyCode = plannedCurrencyCode,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
        val eventStatus = when (decision) {
            "DECIDE_LATER", "CHANGE_PLAN", "CUSTOM" -> "PLANNED"
            "SKIP", "DISCONTINUE" -> "SKIPPED"
            else -> "UPCOMING"
        }
        val event = RenewalEventEntity(
            id = RenewalEventGenerator.eventId(subscription.id, plannedDateEpochMillis),
            subscriptionId = subscription.id,
            dueDateEpochMillis = plannedDateEpochMillis,
            expectedAmountMinorUnits = amountMinorUnits,
            currencyCode = plannedCurrencyCode,
            status = eventStatus,
            renewalDecision = decision,
        )

        return try {
            if (
                subscriptionRepository.findRenewalEventStatus(
                    subscriptionId = subscription.id,
                    dueDateEpochMillis = plannedDateEpochMillis,
                ) == "PAID"
            ) {
                _operationError.value = "This renewal is already marked paid. Choose a later date."
                return false
            }
            subscriptionRepository.saveRenewalPlan(
                customPlan = customPlan,
                renewalPlan = renewalPlan,
                event = event,
                fromEpochMillis = todayStart,
            )
            reminderManager.reschedule(subscription.id, preserveSnooze = false)
            viewModelScope.launch {
                ensureCalendarEvents(
                    fromEpochMillis = today.minusDays(30)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli(),
                    untilEpochMillis = today.plusMonths(13)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli(),
                )
            }
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to save renewal plan", exception)
            _operationError.value = "Couldn't save this renewal plan. Please try again."
            false
        }
    }

    suspend fun saveSubscription(
        existing: SubscriptionRow?,
        name: String,
        category: String,
        website: String?,
        planName: String,
        priceMinorUnits: Long,
        currencyCode: String,
        billingCycle: String,
        validityDays: Int?,
        status: String,
        startDateEpochMillis: Long?,
        nextRenewalDateEpochMillis: Long?,
        autoRenew: Boolean,
        notes: String?,
        trialEndEpochMillis: Long?,
    ): Boolean {
        _operationError.value = null
        val now = System.currentTimeMillis()
        val subscriptionId = existing?.id ?: UUID.randomUUID().toString()
        val planId = existing?.currentPlanId ?: UUID.randomUUID().toString()
        val service = ServiceEntity(
            id = existing?.serviceId ?: UUID.randomUUID().toString(),
            name = name.trim(),
            category = category,
            website = website?.trim()?.takeIf(String::isNotEmpty),
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
        )
        val plan = PlanEntity(
            id = planId,
            serviceId = service.id,
            name = planName.trim().ifEmpty { billingCycle },
            priceMinorUnits = priceMinorUnits,
            currencyCode = currencyCode,
            billingCycle = billingCycle,
            validityDays = validityDays,
            features = null,
        )
        val subscription = SubscriptionEntity(
            id = subscriptionId,
            serviceId = service.id,
            currentPlanId = plan.id,
            status = status,
            startDateEpochMillis = startDateEpochMillis,
            nextRenewalDateEpochMillis = nextRenewalDateEpochMillis,
            autoRenew = autoRenew,
            notes = notes?.trim()?.takeIf(String::isNotEmpty),
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            trialEndEpochMillis = trialEndEpochMillis,
        )

        return try {
            subscriptionRepository.saveSubscription(
                service = service,
                plan = plan,
                subscription = subscription,
                fromEpochMillis = todayStart,
            )
            reminderManager.reschedule(subscription.id, preserveSnooze = false)
            viewModelScope.launch {
                ensureCalendarEvents(
                    fromEpochMillis = today.minusDays(30)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli(),
                    untilEpochMillis = today.plusMonths(13)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli(),
                )
            }
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to save subscription", exception)
            _operationError.value = "Couldn't save this subscription. Please try again."
            false
        }
    }

    suspend fun archiveSubscription(subscriptionId: String): Boolean {
        _operationError.value = null
        return try {
            subscriptionRepository.archiveSubscription(subscriptionId)
            reminderManager.reschedule(subscriptionId, preserveSnooze = false)
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to archive subscription", exception)
            _operationError.value = "Couldn't archive this subscription. Please try again."
            false
        }
    }

    fun clearOperationError() {
        _operationError.value = null
    }

    private suspend fun runAdvancedDatabaseOperation(
        operation: String,
        block: suspend () -> Unit,
    ): Boolean {
        _advancedError.value = null
        return try {
            block()
            true
        } catch (exception: SQLiteException) {
            Log.e("SubMan", "Unable to $operation", exception)
            _advancedError.value = "Couldn't $operation."
            false
        }
    }

    private fun isValidCurrency(currencyCode: String): Boolean {
        if (!currencyCode.matches(Regex("[A-Z]{3}"))) return false
        return try {
            Currency.getInstance(currencyCode)
            true
        } catch (exception: IllegalArgumentException) {
            false
        }
    }
}

class DashboardViewModelFactory(
    private val subscriptionRepository: SubscriptionRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderManager: ReminderManager,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(
                subscriptionRepository,
                settingsRepository,
                reminderManager,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
