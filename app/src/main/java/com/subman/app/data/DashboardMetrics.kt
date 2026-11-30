package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow
import java.math.BigDecimal
import java.math.RoundingMode

data class CurrencyTotal(
    val currencyCode: String,
    val amountMinorUnits: Long,
)

data class CategorySpend(
    val category: String,
    val currencyCode: String,
    val amountMinorUnits: Long,
)

data class SpendingSummary(
    val activeSubscriptionCount: Int,
    val plannedSubscriptionCount: Int,
    val monthlyByCurrency: List<CurrencyTotal>,
    val annualByCurrency: List<CurrencyTotal>,
    val nextPlanMonthlyByCurrency: List<CurrencyTotal>,
    val plannedMonthlyByCurrency: List<CurrencyTotal>,
    val categories: List<CategorySpend>,
)

internal object DashboardMetrics {
    fun monthlyEquivalent(
        amountMinorUnits: Long,
        billingCycle: String?,
        validityDays: Int?,
    ): Long? {
        val amount = BigDecimal.valueOf(amountMinorUnits)
        val monthlyAmount = when (billingCycle) {
            "Daily" -> amount.multiply(BigDecimal.valueOf(365))
                .divide(BigDecimal.valueOf(12), 0, RoundingMode.HALF_UP)
            "Weekly" -> amount.multiply(BigDecimal.valueOf(52))
                .divide(BigDecimal.valueOf(12), 0, RoundingMode.HALF_UP)
            "Monthly" -> amount
            "Quarterly" -> amount.divide(BigDecimal.valueOf(3), 0, RoundingMode.HALF_UP)
            "Half-yearly" -> amount.divide(BigDecimal.valueOf(6), 0, RoundingMode.HALF_UP)
            "Yearly" -> amount.divide(BigDecimal.valueOf(12), 0, RoundingMode.HALF_UP)
            "Custom" -> validityDays
                ?.takeIf { it > 0 }
                ?.let {
                    amount.multiply(BigDecimal.valueOf(30))
                        .divide(BigDecimal.valueOf(it.toLong()), 0, RoundingMode.HALF_UP)
                }
            else -> null
        }
        return monthlyAmount?.longValueExact()
    }

    fun summarize(subscriptions: List<SubscriptionRow>): SpendingSummary {
        val active = subscriptions.filter { it.status == "ACTIVE" }
        val planned = subscriptions.filter { it.status == "PLANNED" }
        val monthlyTotals = monthlyTotals(active)
        val plannedTotals = monthlyTotals(planned)
        val nextPlanTotals = active.mapNotNull { subscription ->
            val hasChosenPlan = subscription.renewalDecision in
                setOf("REPEAT_CURRENT", "CHANGE_PLAN", "CUSTOM")
            if (subscription.renewalDecision in setOf("DECIDE_LATER", "SKIP", "DISCONTINUE")) {
                return@mapNotNull null
            }
            val amount = if (hasChosenPlan) {
                subscription.plannedAmountMinorUnits ?: subscription.priceMinorUnits
            } else {
                subscription.priceMinorUnits
            } ?: return@mapNotNull null
            val currencyCode = if (hasChosenPlan) {
                subscription.plannedCurrencyCode ?: subscription.currencyCode
            } else {
                subscription.currencyCode
            } ?: return@mapNotNull null
            val monthly = monthlyEquivalent(
                amountMinorUnits = amount,
                billingCycle = if (hasChosenPlan) {
                    subscription.nextBillingCycle ?: subscription.billingCycle
                } else {
                    subscription.billingCycle
                },
                validityDays = if (hasChosenPlan) {
                    subscription.nextValidityDays ?: subscription.validityDays
                } else {
                    subscription.validityDays
                },
            ) ?: return@mapNotNull null
            CurrencyTotal(currencyCode, monthly)
        }.groupBy(CurrencyTotal::currencyCode)
            .map { (currencyCode, totals) ->
                CurrencyTotal(currencyCode, totals.sumOf { it.amountMinorUnits })
            }
            .sortedBy(CurrencyTotal::currencyCode)

        return SpendingSummary(
            activeSubscriptionCount = active.size,
            plannedSubscriptionCount = planned.size,
            monthlyByCurrency = monthlyTotals,
            annualByCurrency = monthlyTotals.map {
                it.copy(amountMinorUnits = it.amountMinorUnits * 12)
            },
            nextPlanMonthlyByCurrency = nextPlanTotals,
            plannedMonthlyByCurrency = plannedTotals,
            categories = active.mapNotNull { subscription ->
                val amount = subscription.priceMinorUnits ?: return@mapNotNull null
                val currencyCode = subscription.currencyCode ?: return@mapNotNull null
                val monthly = monthlyEquivalent(
                    amountMinorUnits = amount,
                    billingCycle = subscription.billingCycle,
                    validityDays = subscription.validityDays,
                ) ?: return@mapNotNull null
                CategorySpend(subscription.category, currencyCode, monthly)
            }.groupBy { it.category to it.currencyCode }
                .map { (key, values) ->
                    CategorySpend(key.first, key.second, values.sumOf { it.amountMinorUnits })
                }
                .sortedWith(compareBy(CategorySpend::currencyCode, CategorySpend::category)),
        )
    }

    private fun monthlyTotals(subscriptions: List<SubscriptionRow>): List<CurrencyTotal> =
        subscriptions.mapNotNull { subscription ->
            val amount = subscription.priceMinorUnits ?: return@mapNotNull null
            val currencyCode = subscription.currencyCode ?: return@mapNotNull null
            val monthly = monthlyEquivalent(
                amountMinorUnits = amount,
                billingCycle = subscription.billingCycle,
                validityDays = subscription.validityDays,
            ) ?: return@mapNotNull null
            CurrencyTotal(currencyCode, monthly)
        }
            .groupBy(CurrencyTotal::currencyCode)
            .map { (currencyCode, totals) ->
                CurrencyTotal(currencyCode, totals.sumOf { it.amountMinorUnits })
            }
            .sortedBy(CurrencyTotal::currencyCode)
}
