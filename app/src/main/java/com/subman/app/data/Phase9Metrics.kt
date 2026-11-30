package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow

data class TrialWarning(
    val subscriptionId: String,
    val serviceName: String,
    val trialEndEpochMillis: Long,
)

object Phase9Metrics {
    fun trialWarnings(
        subscriptions: List<SubscriptionRow>,
        nowEpochMillis: Long,
        warningWindowMillis: Long = 7L * 24L * 60L * 60L * 1000L,
    ): List<TrialWarning> =
        subscriptions.mapNotNull { subscription ->
            val trialEnd = subscription.trialEndEpochMillis ?: return@mapNotNull null
            if (trialEnd >= nowEpochMillis && trialEnd <= nowEpochMillis + warningWindowMillis) {
                TrialWarning(subscription.id, subscription.serviceName, trialEnd)
            } else {
                null
            }
        }.sortedBy(TrialWarning::trialEndEpochMillis)

    fun spendingLimitExceeded(
        monthlySpend: List<CurrencyTotal>,
        currencyCode: String,
        limitMinorUnits: Long?,
    ): Boolean {
        if (limitMinorUnits == null) return false
        val spend = monthlySpend.firstOrNull { it.currencyCode == currencyCode }?.amountMinorUnits ?: 0L
        return spend > limitMinorUnits
    }
}
