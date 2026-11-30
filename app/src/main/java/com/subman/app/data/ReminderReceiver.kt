package com.subman.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.subman.app.data.local.DatabaseProvider
import com.subman.app.data.preferences.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val subscriptionId = intent.getStringExtra(EXTRA_SUBSCRIPTION_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val manager = ReminderManager(
            appContext,
            DatabaseProvider.get(appContext).subscriptionDao(),
            SettingsRepository(appContext),
        )

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> {
                        if (!intent.hasExtra(EXTRA_TRIGGER_AT)) return@launch
                        manager.onAlarm(
                            subscriptionId,
                            intent.getLongExtra(EXTRA_TRIGGER_AT, 0L),
                        )
                    }
                    ACTION_SNOOZE -> manager.snooze(subscriptionId)
                    ACTION_DISABLE -> manager.disable(subscriptionId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.subman.app.action.REMINDER_FIRE"
        const val ACTION_SNOOZE = "com.subman.app.action.REMINDER_SNOOZE"
        const val ACTION_DISABLE = "com.subman.app.action.REMINDER_DISABLE"
        const val EXTRA_SUBSCRIPTION_ID = "subscription_id"
        const val EXTRA_TRIGGER_AT = "trigger_at"
    }
}

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
            )
        ) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val manager = ReminderManager(
            appContext,
            DatabaseProvider.get(appContext).subscriptionDao(),
            SettingsRepository(appContext),
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                manager.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
