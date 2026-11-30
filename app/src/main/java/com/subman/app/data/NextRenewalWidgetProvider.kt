package com.subman.app.data

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.subman.app.MainActivity
import com.subman.app.R
import com.subman.app.data.SubscriptionRepository
import com.subman.app.data.local.DatabaseProvider
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NextRenewalWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val fromEpochMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
                val untilEpochMillis = today.plusMonths(13)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
                val repository = SubscriptionRepository(
                    DatabaseProvider.get(context).subscriptionDao(),
                )
                repository.ensureRenewalEvents(fromEpochMillis, untilEpochMillis)
                val nextRenewal = repository.nextWidgetRenewal(fromEpochMillis)
                val views = RemoteViews(context.packageName, R.layout.widget_next_renewal)
                if (nextRenewal == null) {
                    views.setTextViewText(R.id.widget_service, "No upcoming renewals")
                    views.setTextViewText(R.id.widget_date, "You're all caught up")
                    views.setTextViewText(R.id.widget_amount, "")
                } else {
                    views.setTextViewText(R.id.widget_service, nextRenewal.serviceName)
                    views.setTextViewText(
                        R.id.widget_date,
                        Instant.ofEpochMilli(nextRenewal.dueDateEpochMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                    )
                    views.setTextViewText(
                        R.id.widget_amount,
                        if (nextRenewal.renewalDecision == "DECIDE_LATER") {
                            "Amount undecided"
                        } else {
                            formatAmount(
                                nextRenewal.expectedAmountMinorUnits,
                                nextRenewal.currencyCode,
                            )
                        },
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
                appWidgetManager.updateAppWidget(appWidgetIds, views)
            } catch (exception: android.database.sqlite.SQLiteException) {
                Log.e("SubMan", "Unable to update renewal widget", exception)
                showError(context, appWidgetManager, appWidgetIds)
            } catch (exception: IllegalArgumentException) {
                Log.e("SubMan", "Invalid renewal data for widget", exception)
                showError(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            val component = ComponentName(context, NextRenewalWidgetProvider::class.java)
            val widgetIds = AppWidgetManager.getInstance(context).getAppWidgetIds(component)
            if (widgetIds.isNotEmpty()) {
                context.sendBroadcast(
                    Intent(context, NextRenewalWidgetProvider::class.java)
                        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds),
                )
            }
        }

        private fun showError(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_next_renewal)
            views.setTextViewText(R.id.widget_service, "Renewal unavailable")
            views.setTextViewText(R.id.widget_date, "Open SubMan to try again")
            views.setTextViewText(R.id.widget_amount, "")
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }

        private fun openAppIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun formatAmount(amountMinorUnits: Long, currencyCode: String): String {
            val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
                currency = Currency.getInstance(currencyCode)
            }
            return formatter.format(BigDecimal.valueOf(amountMinorUnits, 2))
        }
    }
}
