package com.subman.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.local.UpcomingRenewalRow
import com.subman.app.data.preferences.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class DashboardViewModel(
    subscriptionRepository: SubscriptionRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    private val now = System.currentTimeMillis()

    val activeSubscriptionCount: StateFlow<Int> =
        subscriptionRepository.observeActiveSubscriptionCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val upcomingRenewals: StateFlow<List<UpcomingRenewalRow>> =
        subscriptionRepository.observeUpcomingRenewals(
            fromEpochMillis = now,
            untilEpochMillis = now + 7L * 24 * 60 * 60 * 1000,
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
