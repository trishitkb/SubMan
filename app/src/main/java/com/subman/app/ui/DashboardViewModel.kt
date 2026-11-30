package com.subman.app.ui

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.local.CalendarRenewalRow
import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.local.UpcomingRenewalRow
import com.subman.app.data.model.PlanEntity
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
import java.time.ZoneId
import java.util.UUID

class DashboardViewModel(
    subscriptionRepository: SubscriptionRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    private val today = LocalDate.now()
    private val todayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val nextWeekStart = today.plusDays(7)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    private val _operationError = MutableStateFlow<String?>(null)
    val operationError = _operationError.asStateFlow()
    private val _calendarError = MutableStateFlow<String?>(null)
    val calendarError = _calendarError.asStateFlow()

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

    val activeSubscriptionCount: StateFlow<Int> =
        subscriptionRepository.observeActiveSubscriptionCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val upcomingRenewals: StateFlow<List<UpcomingRenewalRow>> =
        subscriptionRepository.observeUpcomingRenewals(
            fromEpochMillis = todayStart,
            untilEpochMillis = nextWeekStart,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionRow>> =
        subscriptionRepository.observeSubscriptions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currencyCode: StateFlow<String> =
        settingsRepository.currencyCode
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    val theme: StateFlow<String> =
        settingsRepository.theme
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "LIGHT")

    fun observeCalendarEvents(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
    ) = subscriptionRepository.observeCalendarEvents(
        fromEpochMillis = fromEpochMillis,
        untilEpochMillis = untilEpochMillis,
        todayStartEpochMillis = todayStart,
    )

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
        )

        return try {
            subscriptionRepository.saveSubscription(
                service = service,
                plan = plan,
                subscription = subscription,
                fromEpochMillis = todayStart,
            )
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
}

class DashboardViewModelFactory(
    private val subscriptionRepository: SubscriptionRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(subscriptionRepository, settingsRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
