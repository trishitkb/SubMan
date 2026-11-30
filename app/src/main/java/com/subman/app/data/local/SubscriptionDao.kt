package com.subman.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.subman.app.data.model.PaymentRecordEntity
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Upsert
    suspend fun upsertService(service: ServiceEntity)

    @Upsert
    suspend fun upsertPlan(plan: PlanEntity)

    @Upsert
    suspend fun upsertSubscription(subscription: SubscriptionEntity)

    @Upsert
    suspend fun upsertRenewalEvent(event: RenewalEventEntity)

    @Upsert
    suspend fun upsertPaymentRecord(payment: PaymentRecordEntity)

    @Upsert
    suspend fun upsertReminderRule(rule: ReminderRuleEntity)

    @Transaction
    suspend fun saveSubscription(
        service: ServiceEntity,
        plan: PlanEntity,
        subscription: SubscriptionEntity,
    ) {
        upsertService(service)
        upsertPlan(plan)
        upsertSubscription(subscription)
    }

    @Query("UPDATE subscriptions SET status = :status WHERE id = :subscriptionId")
    suspend fun updateSubscriptionStatus(subscriptionId: String, status: String)

    @Query("SELECT COUNT(*) FROM subscriptions WHERE status = :status")
    fun observeSubscriptionCount(status: String): Flow<Int>

    @Query(
        """
        SELECT renewal_events.*, services.name AS serviceName
        FROM renewal_events
        INNER JOIN subscriptions ON subscriptions.id = renewal_events.subscriptionId
        INNER JOIN services ON services.id = subscriptions.serviceId
        WHERE renewal_events.dueDateEpochMillis >= :fromEpochMillis
          AND renewal_events.dueDateEpochMillis < :untilEpochMillis
          AND renewal_events.status IN ('UPCOMING', 'PLANNED', 'DUE', 'OVERDUE')
          AND subscriptions.status NOT IN ('ARCHIVED', 'CANCELLED', 'EXPIRED')
        ORDER BY renewal_events.dueDateEpochMillis
        """,
    )
    fun observeUpcomingRenewals(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
    ): Flow<List<UpcomingRenewalRow>>

    @Query(
        """
        SELECT subscriptions.id AS id,
               subscriptions.serviceId AS serviceId,
               subscriptions.currentPlanId AS currentPlanId,
               subscriptions.createdAtEpochMillis AS createdAtEpochMillis,
               subscriptions.startDateEpochMillis AS startDateEpochMillis,
               subscriptions.autoRenew AS autoRenew,
               subscriptions.notes AS notes,
               services.website AS website,
               services.name AS serviceName, services.category AS category,
               subscriptions.status AS status,
               plans.name AS planName, plans.priceMinorUnits AS priceMinorUnits,
               plans.currencyCode AS currencyCode,
               plans.billingCycle AS billingCycle,
               plans.validityDays AS validityDays,
               subscriptions.nextRenewalDateEpochMillis AS nextRenewalDateEpochMillis
        FROM subscriptions
        INNER JOIN services ON services.id = subscriptions.serviceId
        LEFT JOIN plans ON plans.id = subscriptions.currentPlanId
        ORDER BY subscriptions.nextRenewalDateEpochMillis
        """,
    )
    fun observeSubscriptions(): Flow<List<SubscriptionRow>>

    @Transaction
    @Query("SELECT * FROM services WHERE id = :serviceId")
    suspend fun findService(serviceId: String): ServiceEntity?
}

data class UpcomingRenewalRow(
    val id: String,
    val subscriptionId: String,
    val dueDateEpochMillis: Long,
    val expectedAmountMinorUnits: Long,
    val currencyCode: String,
    val status: String,
    val renewalDecision: String?,
    val serviceName: String,
)

data class SubscriptionRow(
    val id: String,
    val serviceId: String,
    val currentPlanId: String?,
    val createdAtEpochMillis: Long,
    val startDateEpochMillis: Long?,
    val autoRenew: Boolean,
    val notes: String?,
    val website: String?,
    val serviceName: String,
    val category: String,
    val status: String,
    val planName: String?,
    val priceMinorUnits: Long?,
    val currencyCode: String?,
    val billingCycle: String?,
    val validityDays: Int?,
    val nextRenewalDateEpochMillis: Long?,
)
