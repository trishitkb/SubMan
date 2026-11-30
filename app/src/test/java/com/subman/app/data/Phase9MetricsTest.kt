package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase9MetricsTest {
    @Test
    fun trialWarningsIncludeOnlyUpcomingTrialsInSevenDayWindow() {
        val now = 1_000L
        val subscriptions = listOf(
            subscription("soon", "Soon", now + 3L),
            subscription("later", "Later", now + 8L),
            subscription("expired", "Expired", now - 1L),
            subscription("none", "No trial", null),
        )

        val warnings = Phase9Metrics.trialWarnings(
            subscriptions,
            nowEpochMillis = now,
            warningWindowMillis = 7L,
        )

        assertEquals(listOf("Soon"), warnings.map(TrialWarning::serviceName))
    }

    @Test
    fun spendingLimitUsesMatchingCurrencyOnly() {
        val monthly = listOf(CurrencyTotal("INR", 5_000L), CurrencyTotal("USD", 8_000L))

        assertTrue(
            Phase9Metrics.spendingLimitExceeded(monthly, "INR", 4_999L),
        )
        assertFalse(
            Phase9Metrics.spendingLimitExceeded(monthly, "INR", null),
        )
        assertFalse(
            Phase9Metrics.spendingLimitExceeded(monthly, "EUR", 100L),
        )
    }

    private fun subscription(
        id: String,
        name: String,
        trialEndEpochMillis: Long?,
    ) = SubscriptionRow(
        id = id,
        serviceId = "service-$id",
        currentPlanId = "plan-$id",
        createdAtEpochMillis = 1L,
        startDateEpochMillis = null,
        autoRenew = true,
        notes = null,
        trialEndEpochMillis = trialEndEpochMillis,
        website = null,
        serviceName = name,
        category = "Media",
        status = "ACTIVE",
        planName = "Monthly",
        priceMinorUnits = 100L,
        currencyCode = "INR",
        billingCycle = "Monthly",
        validityDays = null,
        nextRenewalDateEpochMillis = null,
        renewalPlanId = null,
        plannedDateEpochMillis = null,
        renewalDecision = null,
        plannedAmountMinorUnits = null,
        plannedCurrencyCode = null,
        nextPlanName = null,
        nextBillingCycle = null,
        nextValidityDays = null,
    )
}
