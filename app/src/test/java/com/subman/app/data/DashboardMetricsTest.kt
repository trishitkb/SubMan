package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardMetricsTest {
    @Test
    fun normalizesRecurringCyclesToMonthlyMinorUnits() {
        assertEquals(12_300L, DashboardMetrics.monthlyEquivalent(12_300, "Monthly", null))
        assertEquals(4_100L, DashboardMetrics.monthlyEquivalent(12_300, "Quarterly", null))
        assertEquals(1_025L, DashboardMetrics.monthlyEquivalent(12_300, "Yearly", null))
        assertEquals(53_290L, DashboardMetrics.monthlyEquivalent(1_752, "Daily", null))
        assertEquals(7_592L, DashboardMetrics.monthlyEquivalent(1_752, "Weekly", null))
    }

    @Test
    fun customValidityMustBePositiveAndUnknownCyclesAreExcluded() {
        assertEquals(3_000L, DashboardMetrics.monthlyEquivalent(3_000, "Custom", 30))
        assertNull(DashboardMetrics.monthlyEquivalent(3_000, "Custom", null))
        assertNull(DashboardMetrics.monthlyEquivalent(3_000, "Custom", 0))
        assertNull(DashboardMetrics.monthlyEquivalent(3_000, "Unknown", null))
    }

    @Test
    fun summarySeparatesActiveCurrentNextAndPlannedSpending() {
        val summary = DashboardMetrics.summarize(
            listOf(
                subscription(
                    id = "monthly",
                    status = "ACTIVE",
                    category = "Entertainment",
                    amount = 1_200,
                    cycle = "Monthly",
                ),
                subscription(
                    id = "annual",
                    status = "ACTIVE",
                    category = "Entertainment",
                    amount = 12_000,
                    cycle = "Yearly",
                    decision = "CHANGE_PLAN",
                    plannedAmount = 1_800,
                    nextCycle = "Monthly",
                ),
                subscription(
                    id = "planned",
                    status = "PLANNED",
                    category = "Software",
                    amount = 500,
                    cycle = "Monthly",
                ),
                subscription(
                    id = "archived",
                    status = "ARCHIVED",
                    category = "Other",
                    amount = 9_000,
                    cycle = "Monthly",
                ),
            ),
        )

        assertEquals(2, summary.activeSubscriptionCount)
        assertEquals(1, summary.plannedSubscriptionCount)
        assertEquals(listOf(CurrencyTotal("INR", 2_200)), summary.monthlyByCurrency)
        assertEquals(listOf(CurrencyTotal("INR", 26_400)), summary.annualByCurrency)
        assertEquals(listOf(CurrencyTotal("INR", 3_000)), summary.nextPlanMonthlyByCurrency)
        assertEquals(listOf(CurrencyTotal("INR", 500)), summary.plannedMonthlyByCurrency)
        assertEquals(listOf(CategorySpend("Entertainment", "INR", 2_200)), summary.categories)
    }

    private fun subscription(
        id: String,
        status: String,
        category: String,
        amount: Long,
        cycle: String,
        decision: String? = null,
        plannedAmount: Long? = null,
        nextCycle: String? = null,
    ) = SubscriptionRow(
        id = id,
        serviceId = "service-$id",
        currentPlanId = "plan-$id",
        createdAtEpochMillis = 0,
        startDateEpochMillis = null,
        autoRenew = false,
        notes = null,
        website = null,
        serviceName = id,
        category = category,
        status = status,
        planName = "Plan",
        priceMinorUnits = amount,
        currencyCode = "INR",
        billingCycle = cycle,
        validityDays = null,
        nextRenewalDateEpochMillis = null,
        renewalPlanId = null,
        plannedDateEpochMillis = null,
        renewalDecision = decision,
        plannedAmountMinorUnits = plannedAmount,
        plannedCurrencyCode = "INR",
        nextPlanName = null,
        nextBillingCycle = nextCycle,
        nextValidityDays = null,
    )
}
