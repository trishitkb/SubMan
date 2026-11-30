package com.subman.app.data

import com.subman.app.data.local.SubscriptionRow
import com.subman.app.data.model.PaymentRecordEntity
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.PriceHistoryEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.RenewalPlanEntity
import com.subman.app.data.model.ScenarioAdjustmentEntity
import com.subman.app.data.model.ScenarioEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionContributionEntity
import com.subman.app.data.model.SubscriptionEntity
import com.subman.app.data.model.HouseholdMemberEntity
import java.nio.ByteBuffer
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityOfLifeFormatsTest {
    @Test
    fun backupCodecPreservesAllTablesAndSettings() {
        val snapshot = AppBackupSnapshot(
            services = listOf(ServiceEntity("service", "Music", "Media", null, 1L)),
            plans = listOf(PlanEntity("plan", "service", "Monthly", 999L, "INR", "Monthly", null, null)),
            subscriptions = listOf(
                SubscriptionEntity(
                    "subscription",
                    "service",
                    "plan",
                    "ACTIVE",
                    2L,
                    3L,
                    true,
                    "note",
                    1L,
                ),
            ),
            renewalPlans = listOf(
                RenewalPlanEntity(
                    "renewal-plan",
                    "subscription",
                    "plan",
                    3L,
                    "CHANGE_PLAN",
                    999L,
                    "INR",
                    1L,
                ),
            ),
            renewalEvents = listOf(
                RenewalEventEntity("event", "subscription", 3L, 999L, "INR", "PLANNED", "CHANGE_PLAN"),
            ),
            paymentRecords = listOf(
                PaymentRecordEntity("payment", "subscription", "event", 4L, 999L, "INR", "Card"),
            ),
            reminderRules = listOf(
                ReminderRuleEntity("rule", "subscription", 3, 9, 15, true, true, 5L, 6L),
            ),
            settings = AppSettingsBackup(
                currencyCode = "USD",
                theme = "DARK",
                remindersEnabled = true,
                defaultReminderDays = 5,
                defaultReminderHour = 8,
                defaultReminderMinute = 30,
                defaultRepeatDaily = true,
            ),
            priceHistory = listOf(
                PriceHistoryEntity(
                    "history",
                    "subscription",
                    "plan",
                    "Monthly",
                    999L,
                    "INR",
                    "Monthly",
                    null,
                    1L,
                ),
            ),
            scenarios = listOf(ScenarioEntity("scenario", "Price increase", 1L)),
            scenarioAdjustments = listOf(
                ScenarioAdjustmentEntity("adjustment", "scenario", "Upgrade", "INR", 200L, 2L),
            ),
            householdMembers = listOf(HouseholdMemberEntity("member", "Alex", 1L)),
            contributions = listOf(
                SubscriptionContributionEntity("contribution", "subscription", "member", 500L, "INR", 2L),
            ),
        )

        assertEquals(snapshot, AppBackupCodec.decode(AppBackupCodec.encode(snapshot)))
    }

    @Test
    fun backupCodecReadsVersionOneWithEmptyAdvancedTables() {
        val currentBytes = AppBackupCodec.encode(emptyBackup())
        val versionOffset = Int.SIZE_BYTES + "SUBMAN-BACKUP".toByteArray(Charsets.UTF_8).size
        val versionOneBytes = currentBytes.copyOf(currentBytes.size - 5 * Int.SIZE_BYTES)
        ByteBuffer.wrap(versionOneBytes).putInt(versionOffset, 1)

        val decoded = AppBackupCodec.decode(versionOneBytes)

        assertTrue(decoded.priceHistory.isEmpty())
        assertTrue(decoded.scenarios.isEmpty())
        assertTrue(decoded.scenarioAdjustments.isEmpty())
        assertTrue(decoded.householdMembers.isEmpty())
        assertTrue(decoded.contributions.isEmpty())
    }

    @Test
    fun backupCodecRejectsCorruptAndInconsistentData() {
        val bytes = AppBackupCodec.encode(emptyBackup())

        assertThrows(IllegalArgumentException::class.java) {
            AppBackupCodec.decode(bytes + byteArrayOf(1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppBackupCodec.encode(
                emptyBackup().copy(
                    subscriptions = listOf(
                        SubscriptionEntity("subscription", "missing", null, "ACTIVE", null, null, false, null, 1L),
                    ),
                ),
            )
        }
    }

    @Test
    fun csvRoundTripEscapesCommasQuotesAndMultilineNotes() {
        val row = subscriptionRow(
            serviceName = "Music, Inc.",
            category = "Media",
            notes = "Use \"family\"\naccount",
        )

        val imported = SubscriptionCsvCodec.decode(SubscriptionCsvCodec.encode(listOf(row))).single()

        assertEquals("Music, Inc.", imported.serviceName)
        assertEquals("Use \"family\"\naccount", imported.notes)
        assertEquals(1099L, imported.amountMinorUnits)
        assertEquals("INR", imported.currencyCode)
    }

    @Test
    fun csvRejectsMalformedQuotesAndInvalidData() {
        val valid = SubscriptionCsvCodec.encode(listOf(subscriptionRow()))

        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionCsvCodec.decode(valid.replace("Music", "\"Music"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SubscriptionCsvCodec.decode(valid.replace(",10.99,", ",not-money,"))
        }
    }

    @Test
    fun calendarExportEscapesTextAndFoldsLongUtf8Lines() {
        val calendar = IcsCalendarExporter.export(
            events = listOf(
                CalendarExportEvent(
                    id = "event",
                    serviceName = "Music,;\\\n${"é".repeat(50)}",
                    dueDateEpochMillis = 0L,
                    amountMinorUnits = 1234L,
                    currencyCode = "INR",
                    status = "UPCOMING",
                    decision = null,
                ),
            ),
            zone = ZoneOffset.UTC,
            exportedAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

        assertTrue(calendar.contains("SUMMARY:Music\\,\\;\\\\\\n"))
        assertTrue(calendar.contains("DTSTART;VALUE=DATE:19700101"))
        assertTrue(calendar.split("\r\n").all { it.toByteArray(Charsets.UTF_8).size <= 75 })
    }

    private fun emptyBackup() = AppBackupSnapshot(
        services = emptyList(),
        plans = emptyList(),
        subscriptions = emptyList(),
        renewalPlans = emptyList(),
        renewalEvents = emptyList(),
        paymentRecords = emptyList(),
        reminderRules = emptyList(),
        settings = AppSettingsBackup(),
    )

    private fun subscriptionRow(
        serviceName: String = "Music",
        category: String = "Media",
        notes: String? = "A note",
    ) = SubscriptionRow(
        id = "subscription",
        serviceId = "service",
        currentPlanId = "plan",
        createdAtEpochMillis = 1L,
        startDateEpochMillis = 2L,
        autoRenew = true,
        notes = notes,
        website = "https://example.com",
        serviceName = serviceName,
        category = category,
        status = "ACTIVE",
        planName = "Monthly",
        priceMinorUnits = 1099L,
        currencyCode = "INR",
        billingCycle = "Monthly",
        validityDays = null,
        nextRenewalDateEpochMillis = 3L,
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
