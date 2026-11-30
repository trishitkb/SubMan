package com.subman.app.data

import com.subman.app.data.local.RenewalSeedRow
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RenewalScheduleTest {
    @Test
    fun monthlyDatesStayAnchoredAtMonthEnd() {
        assertEquals(
            listOf(
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30),
            ),
            RenewalSchedule.datesBetween(
                firstDate = LocalDate.of(2026, 1, 31),
                fromDate = LocalDate.of(2026, 2, 1),
                untilDate = LocalDate.of(2026, 5, 1),
                billingCycle = "Monthly",
                validityDays = null,
            ),
        )
    }

    @Test
    fun customValidityUsesDaysAndUnknownCustomPlanDoesNotRepeat() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val fromDate = LocalDate.of(2026, 1, 1)
        val untilDate = LocalDate.of(2026, 1, 10)

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 4),
                LocalDate.of(2026, 1, 7),
            ),
            RenewalSchedule.datesBetween(firstDate, fromDate, untilDate, "Custom", 3),
        )
        assertEquals(
            listOf(firstDate),
            RenewalSchedule.datesBetween(firstDate, fromDate, untilDate, "Custom", null),
        )
    }

    @Test
    fun generatedRenewalsStayExpectedUntilPaymentIsConfirmed() {
        val firstDate = LocalDate.of(2026, 12, 1)
        val firstDateEpochMillis = firstDate.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val seed = RenewalSeedRow(
            subscriptionId = "subscription-1",
            subscriptionStatus = "ACTIVE",
            nextRenewalDateEpochMillis = firstDateEpochMillis,
            serviceName = "Example",
            amountMinorUnits = 12_300,
            currencyCode = "INR",
            billingCycle = "Monthly",
            validityDays = null,
        )

        val generated = RenewalEventGenerator.generate(
            seed = seed,
            fromDate = firstDate,
            untilDate = LocalDate.of(2027, 2, 1),
            today = LocalDate.of(2026, 11, 30),
        )

        assertEquals(listOf("UPCOMING", "UPCOMING"), generated.map { it.status })
        assertEquals(2, generated.map { it.id }.distinct().size)
    }

    @Test
    fun plannedPackChangesApplyToTheSelectedRenewalAndLaterCycles() {
        val firstDate = LocalDate.of(2026, 12, 1)
        val dateEpochMillis = firstDate.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val seed = RenewalSeedRow(
            subscriptionId = "subscription-1",
            subscriptionStatus = "ACTIVE",
            nextRenewalDateEpochMillis = null,
            serviceName = "Example",
            amountMinorUnits = 12_300,
            currencyCode = "INR",
            billingCycle = "Monthly",
            validityDays = null,
            renewalDecision = "CHANGE_PLAN",
            renewalPlanId = "new-plan",
            plannedDateEpochMillis = dateEpochMillis,
            plannedAmountMinorUnits = 15_900,
            plannedCurrencyCode = "INR",
            plannedPlanPriceMinorUnits = 15_900,
            plannedBillingCycle = "Monthly",
        )

        val generated = RenewalEventGenerator.generate(
            seed,
            firstDate,
            LocalDate.of(2027, 3, 1),
            LocalDate.of(2026, 11, 30),
        )

        assertEquals(listOf(15_900L, 15_900L, 15_900L), generated.map { it.expectedAmountMinorUnits })
        assertEquals(listOf("PLANNED", "UPCOMING", "UPCOMING"), generated.map { it.status })
    }

    @Test
    fun skipKeepsTheNextCycleAndDiscontinueStopsGeneration() {
        val firstDate = LocalDate.of(2026, 12, 1)
        val dateEpochMillis = firstDate.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val seed = RenewalSeedRow(
            subscriptionId = "subscription-1",
            subscriptionStatus = "ACTIVE",
            nextRenewalDateEpochMillis = dateEpochMillis,
            serviceName = "Example",
            amountMinorUnits = 12_300,
            currencyCode = "INR",
            billingCycle = "Monthly",
            validityDays = null,
            renewalDecision = "SKIP",
            plannedDateEpochMillis = dateEpochMillis,
        )

        val skipped = RenewalEventGenerator.generate(
            seed,
            firstDate,
            LocalDate.of(2027, 2, 1),
            LocalDate.of(2026, 11, 30),
        )

        assertEquals(listOf("SKIPPED", "UPCOMING"), skipped.map { it.status })
        assertTrue(
            RenewalEventGenerator.generate(
                seed.copy(renewalDecision = "DISCONTINUE"),
                firstDate,
                LocalDate.of(2027, 2, 1),
                LocalDate.of(2026, 11, 30),
            ).isEmpty(),
        )
    }

    @Test
    fun decideLaterRetainsAnUndecidedPlaceholderWithoutProjectingRecurrences() {
        val firstDate = LocalDate.of(2026, 12, 1)
        val dateEpochMillis = firstDate.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val seed = RenewalSeedRow(
            subscriptionId = "subscription-1",
            subscriptionStatus = "ACTIVE",
            nextRenewalDateEpochMillis = null,
            serviceName = "Example",
            amountMinorUnits = 12_300,
            currencyCode = "INR",
            billingCycle = "Monthly",
            validityDays = null,
            renewalDecision = "DECIDE_LATER",
            plannedDateEpochMillis = dateEpochMillis,
            plannedAmountMinorUnits = 0,
        )

        val generated = RenewalEventGenerator.generate(
            seed,
            firstDate,
            LocalDate.of(2027, 3, 1),
            LocalDate.of(2026, 11, 30),
        )

        assertEquals(1, generated.size)
        assertEquals(0L, generated.single().expectedAmountMinorUnits)
        assertEquals("PLANNED", generated.single().status)
        assertEquals("DECIDE_LATER", generated.single().renewalDecision)
    }
}
