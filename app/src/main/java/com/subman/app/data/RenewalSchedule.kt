package com.subman.app.data

import com.subman.app.data.local.RenewalSeedRow
import com.subman.app.data.model.RenewalEventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal object RenewalSchedule {
    fun datesBetween(
        firstDate: LocalDate,
        fromDate: LocalDate,
        untilDate: LocalDate,
        billingCycle: String,
        validityDays: Int?,
    ): List<LocalDate> {
        if (fromDate >= untilDate) return emptyList()

        val intervalDays = when (billingCycle) {
            "Daily" -> 1
            "Weekly" -> 7
            "Custom" -> validityDays
            else -> null
        }
        val intervalMonths = when (billingCycle) {
            "Monthly" -> 1
            "Quarterly" -> 3
            "Half-yearly" -> 6
            "Yearly" -> 12
            else -> null
        }
        if (intervalDays != null && intervalDays <= 0) return emptyList()

        if (intervalDays == null && intervalMonths == null) {
            return if (billingCycle == "Custom" && validityDays == null &&
                firstDate >= fromDate && firstDate < untilDate
            ) {
                listOf(firstDate)
            } else {
                emptyList()
            }
        }

        var index = 0L
        if (firstDate < fromDate) {
            if (intervalDays != null) {
                val days = ChronoUnit.DAYS.between(firstDate, fromDate)
                index = (days + intervalDays - 1) / intervalDays
            } else if (intervalMonths != null) {
                val months = ChronoUnit.MONTHS.between(firstDate.withDayOfMonth(1), fromDate.withDayOfMonth(1))
                index = months / intervalMonths
                while (firstDate.plusMonths(index * intervalMonths).isBefore(fromDate)) {
                    index++
                }
            }
        }

        val dates = mutableListOf<LocalDate>()
        while (true) {
            val date = when {
                intervalDays != null -> firstDate.plusDays(index * intervalDays)
                else -> firstDate.plusMonths(index * intervalMonths!!)
            }
            if (date >= untilDate) break
            if (date >= fromDate) dates += date
            index++
        }
        return dates
    }
}

internal object RenewalEventGenerator {
    fun generate(
        seed: RenewalSeedRow,
        fromDate: LocalDate,
        untilDate: LocalDate,
        today: LocalDate,
    ): List<RenewalEventEntity> {
        val decision = seed.renewalDecision
        if (decision == "DISCONTINUE") return emptyList()

        val zone = ZoneId.systemDefault()
        val firstDateEpochMillis = seed.plannedDateEpochMillis
            ?: seed.nextRenewalDateEpochMillis
            ?: return emptyList()
        val firstDate = Instant.ofEpochMilli(firstDateEpochMillis)
            .atZone(zone)
            .toLocalDate()
        val hasPlannedPlan = seed.renewalPlanId != null
        val billingCycle = if (hasPlannedPlan) {
            seed.plannedBillingCycle ?: seed.billingCycle
        } else {
            seed.billingCycle
        }
        val validityDays = if (hasPlannedPlan) {
            seed.plannedValidityDays
        } else {
            seed.validityDays
        }
        val futureAmount = if (hasPlannedPlan) {
            seed.plannedPlanPriceMinorUnits ?: seed.plannedAmountMinorUnits ?: seed.amountMinorUnits
        } else {
            seed.amountMinorUnits
        }
        val currencyCode = seed.plannedCurrencyCode ?: seed.currencyCode

        val renewalDates = if (decision == "DECIDE_LATER") {
            listOf(firstDate).filter { it >= fromDate && it < untilDate }
        } else {
            RenewalSchedule.datesBetween(
                firstDate = firstDate,
                fromDate = fromDate,
                untilDate = untilDate,
                billingCycle = billingCycle,
                validityDays = validityDays,
            )
        }

        return renewalDates.map { dueDate ->
            val dueDateEpochMillis = dueDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val isPlannedDate = dueDate == firstDate
            val eventStatus = when {
                isPlannedDate && decision == "SKIP" -> "SKIPPED"
                seed.subscriptionStatus == "PLANNED" -> "PLANNED"
                dueDate < today -> "OVERDUE"
                isPlannedDate && decision in setOf("CHANGE_PLAN", "CUSTOM", "DECIDE_LATER") ->
                    "PLANNED"
                else -> "UPCOMING"
            }
            RenewalEventEntity(
                id = eventId(seed.subscriptionId, dueDateEpochMillis),
                subscriptionId = seed.subscriptionId,
                dueDateEpochMillis = dueDateEpochMillis,
                expectedAmountMinorUnits = if (isPlannedDate) {
                    seed.plannedAmountMinorUnits ?: futureAmount
                } else {
                    futureAmount
                },
                currencyCode = currencyCode,
                status = eventStatus,
                renewalDecision = if (isPlannedDate) decision else null,
            )
        }
    }

    fun eventId(subscriptionId: String, dueDateEpochMillis: Long): String =
        "$subscriptionId@$dueDateEpochMillis"
}
