package com.subman.app.data

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.subman.app.MainActivity
import com.subman.app.data.local.ReminderTargetRow
import com.subman.app.data.local.SubscriptionDao
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.preferences.SettingsRepository
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.flow.first

class ReminderManager(
    context: Context,
    private val subscriptionDao: SubscriptionDao,
    private val settingsRepository: SettingsRepository,
) {
    private val appContext = context.applicationContext
    private val alarmManager = checkNotNull(appContext.getSystemService(AlarmManager::class.java))
    private val notificationManager =
        checkNotNull(appContext.getSystemService(NotificationManager::class.java))

    suspend fun saveRule(rule: ReminderRuleEntity) {
        subscriptionDao.upsertReminderRule(
            rule.copy(nextTriggerEpochMillis = null, snoozedUntilEpochMillis = null),
        )
        reschedule(rule.subscriptionId)
    }

    suspend fun setGlobalEnabled(enabled: Boolean) {
        settingsRepository.setRemindersEnabled(enabled)
        rescheduleAll()
    }

    suspend fun reschedule(subscriptionId: String, preserveSnooze: Boolean = true) {
        val rule = subscriptionDao.findReminderRule(subscriptionId)
        if (rule == null) {
            cancelAlarm(subscriptionId)
            notificationManager.cancel(notificationId(subscriptionId))
            return
        }

        val target = subscriptionDao.findReminderTarget(subscriptionId)
        val globallyEnabled = settingsRepository.remindersEnabled.first()
        val dueDate = target?.dueDateEpochMillis
        val shouldSchedule = rule.enabled &&
            globallyEnabled &&
            target != null &&
            target.subscriptionStatus in setOf("ACTIVE", "PLANNED") &&
            target.renewalDecision !in setOf("SKIP", "DISCONTINUE") &&
            target.renewalEventStatus !in setOf("PAID", "SKIPPED") &&
            dueDate != null
        val now = System.currentTimeMillis()
        val snoozedUntil = rule.snoozedUntilEpochMillis.takeIf { preserveSnooze }
        val triggerAt = if (shouldSchedule && snoozedUntil != null && snoozedUntil > now) {
            snoozedUntil
        } else if (shouldSchedule) {
            ReminderSchedule.initialTrigger(
                dueDateEpochMillis = requireNotNull(dueDate),
                daysBefore = rule.daysBefore,
                hourOfDay = rule.hourOfDay,
                minute = rule.minute,
                nowEpochMillis = now,
                repeatDaily = rule.repeatDaily,
            )
        } else {
            null
        }

        subscriptionDao.upsertReminderRule(
            rule.copy(
                nextTriggerEpochMillis = triggerAt,
                snoozedUntilEpochMillis = snoozedUntil?.takeIf { it == triggerAt },
            ),
        )
        if (triggerAt == null) {
            cancelAlarm(subscriptionId)
            notificationManager.cancel(notificationId(subscriptionId))
        } else {
            scheduleAlarm(subscriptionId, triggerAt)
        }
    }

    suspend fun rescheduleAll() {
        subscriptionDao.getReminderRules().forEach { rule ->
            reschedule(rule.subscriptionId)
        }
    }

    suspend fun cancelScheduledReminders() {
        subscriptionDao.getReminderRules().forEach { rule ->
            cancelAlarm(rule.subscriptionId)
            notificationManager.cancel(notificationId(rule.subscriptionId))
        }
    }

    suspend fun onAlarm(subscriptionId: String, triggerAtEpochMillis: Long) {
        val rule = subscriptionDao.findReminderRule(subscriptionId) ?: return
        if (!rule.enabled || rule.nextTriggerEpochMillis != triggerAtEpochMillis) return
        if (!settingsRepository.remindersEnabled.first()) {
            subscriptionDao.upsertReminderRule(
                rule.copy(nextTriggerEpochMillis = null, snoozedUntilEpochMillis = null),
            )
            cancelAlarm(subscriptionId)
            return
        }

        val target = subscriptionDao.findReminderTarget(subscriptionId)
        if (!target.canBeReminded()) {
            subscriptionDao.upsertReminderRule(
                rule.copy(nextTriggerEpochMillis = null, snoozedUntilEpochMillis = null),
            )
            cancelAlarm(subscriptionId)
            return
        }
        if (!canPostNotifications()) {
            subscriptionDao.upsertReminderRule(
                rule.copy(nextTriggerEpochMillis = null, snoozedUntilEpochMillis = null),
            )
            cancelAlarm(subscriptionId)
            return
        }

        showNotification(subscriptionId, requireNotNull(target))
        val nextTrigger = if (rule.repeatDaily) {
            ReminderSchedule.nextDailyTrigger(
                nowEpochMillis = System.currentTimeMillis(),
                hourOfDay = rule.hourOfDay,
                minute = rule.minute,
            )
        } else {
            null
        }
        subscriptionDao.upsertReminderRule(
            rule.copy(
                nextTriggerEpochMillis = nextTrigger,
                snoozedUntilEpochMillis = null,
            ),
        )
        if (nextTrigger != null) scheduleAlarm(subscriptionId, nextTrigger)
    }

    suspend fun snooze(subscriptionId: String) {
        val rule = subscriptionDao.findReminderRule(subscriptionId) ?: return
        if (!rule.enabled || !settingsRepository.remindersEnabled.first()) return
        val target = subscriptionDao.findReminderTarget(subscriptionId)
        if (!target.canBeReminded()) return

        val triggerAt = ReminderSchedule.snoozeTrigger(System.currentTimeMillis())
        subscriptionDao.upsertReminderRule(
            rule.copy(
                nextTriggerEpochMillis = triggerAt,
                snoozedUntilEpochMillis = triggerAt,
            ),
        )
        scheduleAlarm(subscriptionId, triggerAt)
        notificationManager.cancel(notificationId(subscriptionId))
    }

    suspend fun disable(subscriptionId: String) {
        val rule = subscriptionDao.findReminderRule(subscriptionId) ?: return
        subscriptionDao.upsertReminderRule(
            rule.copy(
                enabled = false,
                nextTriggerEpochMillis = null,
                snoozedUntilEpochMillis = null,
            ),
        )
        cancelAlarm(subscriptionId)
        notificationManager.cancel(notificationId(subscriptionId))
    }

    private fun showNotification(subscriptionId: String, target: ReminderTargetRow) {
        createNotificationChannel()
        val dueDate = Instant.ofEpochMilli(requireNotNull(target.dueDateEpochMillis))
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
        val detail = when (target.renewalDecision) {
            "DECIDE_LATER" -> "Choose a plan for the renewal on $dueDate."
            else -> "Renewal on $dueDate · ${formatAmount(target)}"
        }
        val notification = Notification.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("${target.serviceName} renewal")
            .setContentText(detail)
            .setStyle(Notification.BigTextStyle().bigText(detail))
            .setContentIntent(contentIntent(subscriptionId))
            .setAutoCancel(true)
            .addAction(
                0,
                "Snooze 1 hour",
                actionIntent(subscriptionId, ReminderReceiver.ACTION_SNOOZE),
            )
            .addAction(
                0,
                "Turn off",
                actionIntent(subscriptionId, ReminderReceiver.ACTION_DISABLE),
            )
            .build()
        notificationManager.notify(notificationId(subscriptionId), notification)
    }

    private fun formatAmount(target: ReminderTargetRow): String {
        val amount = target.expectedAmountMinorUnits ?: return "amount undecided"
        val currencyCode = target.currencyCode ?: return "amount undecided"
        val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
            currency = Currency.getInstance(currencyCode)
        }
        return formatter.format(amount / 100.0)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Renewal reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Reminders for upcoming subscription renewals"
                },
            )
        }
    }

    private fun canPostNotifications(): Boolean {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return notificationManager.areNotificationsEnabled()
    }

    private fun scheduleAlarm(subscriptionId: String, triggerAtEpochMillis: Long) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtEpochMillis,
            alarmIntent(subscriptionId, triggerAtEpochMillis),
        )
    }

    private fun cancelAlarm(subscriptionId: String) {
        val pendingIntent = alarmIntent(subscriptionId, 0L)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun alarmIntent(subscriptionId: String, triggerAtEpochMillis: Long): PendingIntent =
        PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, ReminderReceiver::class.java)
                .setAction(ReminderReceiver.ACTION_FIRE)
                .setData(Uri.parse("subman://reminder/$subscriptionId/alarm"))
                .putExtra(ReminderReceiver.EXTRA_SUBSCRIPTION_ID, subscriptionId)
                .putExtra(ReminderReceiver.EXTRA_TRIGGER_AT, triggerAtEpochMillis),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun contentIntent(subscriptionId: String): PendingIntent =
        PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java)
                .setData(Uri.parse("subman://reminder/$subscriptionId/open")),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun actionIntent(subscriptionId: String, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, ReminderReceiver::class.java)
                .setAction(action)
                .setData(Uri.parse("subman://reminder/$subscriptionId/$action"))
                .putExtra(ReminderReceiver.EXTRA_SUBSCRIPTION_ID, subscriptionId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun notificationId(subscriptionId: String): Int = subscriptionId.hashCode()

    private fun ReminderTargetRow?.canBeReminded(): Boolean =
        this != null &&
            subscriptionStatus in setOf("ACTIVE", "PLANNED") &&
            dueDateEpochMillis != null &&
            renewalDecision !in setOf("SKIP", "DISCONTINUE") &&
            renewalEventStatus !in setOf("PAID", "SKIPPED")

    companion object {
        const val CHANNEL_ID = "renewal_reminders"
    }
}
