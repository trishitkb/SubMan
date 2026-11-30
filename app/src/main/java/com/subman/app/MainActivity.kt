package com.subman.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.subman.app.data.ReminderManager
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.NextRenewalWidgetProvider
import com.subman.app.data.local.DatabaseProvider
import com.subman.app.data.preferences.SettingsRepository
import com.subman.app.ui.SubManApp
import com.subman.app.ui.DashboardViewModel
import com.subman.app.ui.DashboardViewModelFactory
import com.subman.app.ui.theme.SubManTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val database by lazy { DatabaseProvider.get(applicationContext) }
    private val settingsRepository by lazy { SettingsRepository(applicationContext) }
    private val reminderManager by lazy {
        ReminderManager(applicationContext, database.subscriptionDao(), settingsRepository)
    }

    private val dashboardViewModel: DashboardViewModel by viewModels {
        DashboardViewModelFactory(
            SubscriptionRepository(database.subscriptionDao()),
            settingsRepository,
            reminderManager,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SubManTheme {
                SubManApp(dashboardViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            reminderManager.rescheduleAll()
        }
        NextRenewalWidgetProvider.requestRefresh(applicationContext)
    }
}
