package com.subman.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.room.Room
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.local.AppDatabase
import com.subman.app.data.preferences.SettingsRepository
import com.subman.app.ui.SubManApp
import com.subman.app.ui.DashboardViewModel
import com.subman.app.ui.DashboardViewModelFactory
import com.subman.app.ui.theme.SubManTheme

class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "subman.db")
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .addMigrations(AppDatabase.MIGRATION_2_3)
            .build()
    }

    private val dashboardViewModel: DashboardViewModel by viewModels {
        DashboardViewModelFactory(
            SubscriptionRepository(database.subscriptionDao()),
            SettingsRepository(applicationContext),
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
}
