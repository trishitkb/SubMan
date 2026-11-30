package com.subman.app.data

import com.subman.app.data.local.SubscriptionDao
import com.subman.app.data.local.ActualSpendingRow
import com.subman.app.data.local.CalendarRenewalRow
import com.subman.app.data.local.PlanRow
import com.subman.app.data.local.UpcomingRenewalRow
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.RenewalPlanEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class SubscriptionRepository(private val subscriptionDao: SubscriptionDao) {
    private val renewalGenerationLock = Mutex()

    fun observeActiveSubscriptionCount() = subscriptionDao.observeSubscriptionCount("ACTIVE")

    fun observeUpcomingRenewals(fromEpochMillis: Long, untilEpochMillis: Long) =
        subscriptionDao.observeUpcomingRenewals(fromEpochMillis, untilEpochMillis)

    fun observeActualSpending(): Flow<List<ActualSpendingRow>> =
        subscriptionDao.observeActualSpending()

    fun observeCalendarEvents(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
        todayStartEpochMillis: Long,
    ): Flow<List<CalendarRenewalRow>> =
        subscriptionDao.observeCalendarEvents(
            fromEpochMillis,
            untilEpochMillis,
            todayStartEpochMillis,
        )

    fun observeSubscriptions() = subscriptionDao.observeSubscriptions()

    suspend fun createBackup(settings: AppSettingsBackup): ByteArray =
        AppBackupCodec.encode(subscriptionDao.getBackupSnapshot(settings))

    suspend fun restoreBackup(bytes: ByteArray): AppSettingsBackup =
        renewalGenerationLock.withLock {
            val snapshot = AppBackupCodec.decode(bytes)
            subscriptionDao.replaceAllData(snapshot)
            snapshot.settings
        }

    suspend fun exportSubscriptionsCsv(): String =
        SubscriptionCsvCodec.encode(subscriptionDao.observeSubscriptions().first())

    suspend fun importSubscriptionsCsv(csv: String): Int =
        renewalGenerationLock.withLock {
            val imports = SubscriptionCsvCodec.decode(csv)
            val now = System.currentTimeMillis()
            val services = mutableListOf<ServiceEntity>()
            val plans = mutableListOf<PlanEntity>()
            val subscriptions = mutableListOf<SubscriptionEntity>()
            imports.forEach { row ->
                val serviceId = UUID.randomUUID().toString()
                val planId = UUID.randomUUID().toString()
                services += ServiceEntity(
                    id = serviceId,
                    name = row.serviceName,
                    category = row.category,
                    website = row.website,
                    createdAtEpochMillis = now,
                )
                plans += PlanEntity(
                    id = planId,
                    serviceId = serviceId,
                    name = row.planName?.takeIf(String::isNotBlank) ?: row.billingCycle,
                    priceMinorUnits = row.amountMinorUnits,
                    currencyCode = row.currencyCode,
                    billingCycle = row.billingCycle,
                    validityDays = row.validityDays,
                    features = null,
                )
                subscriptions += SubscriptionEntity(
                    id = UUID.randomUUID().toString(),
                    serviceId = serviceId,
                    currentPlanId = planId,
                    status = row.status,
                    startDateEpochMillis = row.startDateEpochMillis,
                    nextRenewalDateEpochMillis = row.nextRenewalDateEpochMillis,
                    autoRenew = row.autoRenew,
                    notes = row.notes,
                    createdAtEpochMillis = now,
                )
            }
            subscriptionDao.importSubscriptions(services, plans, subscriptions)
            imports.size
        }

    suspend fun upcomingRenewals(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
    ): List<UpcomingRenewalRow> =
        subscriptionDao.observeUpcomingRenewals(fromEpochMillis, untilEpochMillis).first()

    suspend fun nextWidgetRenewal(fromEpochMillis: Long): UpcomingRenewalRow? =
        subscriptionDao.getNextWidgetRenewal(fromEpochMillis)

    fun observePlans(serviceId: String): Flow<List<PlanRow>> =
        subscriptionDao.observePlans(serviceId)

    fun observeReminderRule(subscriptionId: String) =
        subscriptionDao.observeReminderRule(subscriptionId)

    suspend fun saveSubscription(
        service: ServiceEntity,
        plan: PlanEntity,
        subscription: SubscriptionEntity,
        fromEpochMillis: Long,
    ) = renewalGenerationLock.withLock {
        subscriptionDao.saveSubscription(service, plan, subscription, fromEpochMillis)
    }

    suspend fun saveRenewalPlan(
        customPlan: PlanEntity?,
        renewalPlan: RenewalPlanEntity,
        event: RenewalEventEntity,
        fromEpochMillis: Long,
    ) = renewalGenerationLock.withLock {
        subscriptionDao.saveRenewalPlan(customPlan, renewalPlan, event, fromEpochMillis)
    }

    suspend fun findRenewalEventStatus(subscriptionId: String, dueDateEpochMillis: Long) =
        subscriptionDao.findRenewalEventStatus(subscriptionId, dueDateEpochMillis)

    suspend fun ensureRenewalEvents(fromEpochMillis: Long, untilEpochMillis: Long) =
        renewalGenerationLock.withLock {
            val zone = ZoneId.systemDefault()
            val fromDate = Instant.ofEpochMilli(fromEpochMillis).atZone(zone).toLocalDate()
            val untilDate = Instant.ofEpochMilli(untilEpochMillis).atZone(zone).toLocalDate()
            val today = LocalDate.now(zone)
            val events = subscriptionDao.getRenewalSeeds().flatMap { seed ->
                RenewalEventGenerator.generate(seed, fromDate, untilDate, today)
            }
            val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            subscriptionDao.saveGeneratedRenewalEvents(events, todayStart)
        }

    suspend fun archiveSubscription(subscriptionId: String) {
        subscriptionDao.updateSubscriptionStatus(subscriptionId, "ARCHIVED")
    }
}
