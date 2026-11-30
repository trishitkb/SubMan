package com.subman.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.OnConflictStrategy
import com.subman.app.data.AppBackupSnapshot
import com.subman.app.data.AppSettingsBackup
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
import java.util.UUID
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
    suspend fun upsertRenewalPlan(plan: RenewalPlanEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGeneratedRenewalEvents(events: List<RenewalEventEntity>)

    @Query(
        """
        UPDATE renewal_events
        SET status = 'OVERDUE'
        WHERE dueDateEpochMillis < :todayStartEpochMillis
          AND status IN ('UPCOMING', 'PLANNED', 'DUE')
          AND EXISTS (
            SELECT 1 FROM subscriptions
            WHERE subscriptions.id = renewal_events.subscriptionId
              AND subscriptions.status = 'ACTIVE'
          )
        """,
    )
    suspend fun markPastUnconfirmedEventsOverdue(todayStartEpochMillis: Long)

    @Transaction
    suspend fun saveGeneratedRenewalEvents(
        events: List<RenewalEventEntity>,
        todayStartEpochMillis: Long,
    ) {
        insertGeneratedRenewalEvents(events)
        markPastUnconfirmedEventsOverdue(todayStartEpochMillis)
    }

    @Upsert
    suspend fun upsertPaymentRecord(payment: PaymentRecordEntity)

    @Upsert
    suspend fun upsertReminderRule(rule: ReminderRuleEntity)

    @Upsert
    suspend fun upsertScenario(scenario: ScenarioEntity)

    @Insert
    suspend fun insertScenarioAdjustment(adjustment: ScenarioAdjustmentEntity)

    @Query("DELETE FROM scenarios WHERE id = :scenarioId")
    suspend fun deleteScenario(scenarioId: String)

    @Query("DELETE FROM scenario_adjustments WHERE id = :adjustmentId")
    suspend fun deleteScenarioAdjustment(adjustmentId: String)

    @Insert
    suspend fun insertHouseholdMember(member: HouseholdMemberEntity)

    @Query("DELETE FROM household_members WHERE id = :memberId")
    suspend fun deleteHouseholdMember(memberId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContribution(contribution: SubscriptionContributionEntity)

    @Query("DELETE FROM subscription_contributions WHERE id = :contributionId")
    suspend fun deleteContribution(contributionId: String)

    @Query(
        """
        SELECT * FROM price_history
        WHERE subscriptionId = :subscriptionId
        ORDER BY recordedAtEpochMillis DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun findLatestPriceHistory(subscriptionId: String): PriceHistoryEntity?

    @Insert
    suspend fun insertPriceHistory(record: PriceHistoryEntity)

    @Transaction
    @Query("SELECT * FROM scenarios ORDER BY createdAtEpochMillis DESC")
    fun observeScenarios(): Flow<List<ScenarioWithAdjustments>>

    @Query("SELECT * FROM household_members ORDER BY name COLLATE NOCASE")
    fun observeHouseholdMembers(): Flow<List<HouseholdMemberEntity>>

    @Query(
        """
        SELECT subscription_contributions.id AS id,
               subscription_contributions.subscriptionId AS subscriptionId,
               subscription_contributions.householdMemberId AS householdMemberId,
               household_members.name AS memberName,
               subscription_contributions.amountMinorUnits AS amountMinorUnits,
               subscription_contributions.currencyCode AS currencyCode,
               subscription_contributions.updatedAtEpochMillis AS updatedAtEpochMillis
        FROM subscription_contributions
        INNER JOIN household_members
            ON household_members.id = subscription_contributions.householdMemberId
        WHERE subscription_contributions.subscriptionId = :subscriptionId
        ORDER BY household_members.name COLLATE NOCASE
        """,
    )
    fun observeContributions(subscriptionId: String): Flow<List<ContributionRow>>

    @Query(
        """
        SELECT * FROM price_history
        WHERE subscriptionId = :subscriptionId
        ORDER BY recordedAtEpochMillis DESC, id DESC
        """,
    )
    fun observePriceHistory(subscriptionId: String): Flow<List<PriceHistoryEntity>>

    @Insert
    suspend fun insertServices(services: List<ServiceEntity>)

    @Insert
    suspend fun insertPlans(plans: List<PlanEntity>)

    @Insert
    suspend fun insertSubscriptions(subscriptions: List<SubscriptionEntity>)

    @Insert
    suspend fun insertRenewalPlans(plans: List<RenewalPlanEntity>)

    @Insert
    suspend fun insertRenewalEvents(events: List<RenewalEventEntity>)

    @Insert
    suspend fun insertPaymentRecords(payments: List<PaymentRecordEntity>)

    @Insert
    suspend fun insertReminderRules(rules: List<ReminderRuleEntity>)

    @Insert
    suspend fun insertPriceHistory(records: List<PriceHistoryEntity>)

    @Insert
    suspend fun insertScenarios(scenarios: List<ScenarioEntity>)

    @Insert
    suspend fun insertScenarioAdjustments(adjustments: List<ScenarioAdjustmentEntity>)

    @Insert
    suspend fun insertHouseholdMembers(members: List<HouseholdMemberEntity>)

    @Insert
    suspend fun insertContributions(contributions: List<SubscriptionContributionEntity>)

    @Query("SELECT * FROM services")
    suspend fun getAllServices(): List<ServiceEntity>

    @Query("SELECT * FROM plans")
    suspend fun getAllPlans(): List<PlanEntity>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAllSubscriptions(): List<SubscriptionEntity>

    @Query("SELECT * FROM renewal_plans")
    suspend fun getAllRenewalPlans(): List<RenewalPlanEntity>

    @Query("SELECT * FROM renewal_events")
    suspend fun getAllRenewalEvents(): List<RenewalEventEntity>

    @Query("SELECT * FROM payment_records")
    suspend fun getAllPaymentRecords(): List<PaymentRecordEntity>

    @Query("SELECT * FROM reminder_rules")
    suspend fun getAllReminderRules(): List<ReminderRuleEntity>

    @Query("SELECT * FROM price_history")
    suspend fun getAllPriceHistory(): List<PriceHistoryEntity>

    @Query("SELECT * FROM scenarios")
    suspend fun getAllScenarios(): List<ScenarioEntity>

    @Query("SELECT * FROM scenario_adjustments")
    suspend fun getAllScenarioAdjustments(): List<ScenarioAdjustmentEntity>

    @Query("SELECT * FROM household_members")
    suspend fun getAllHouseholdMembers(): List<HouseholdMemberEntity>

    @Query("SELECT * FROM subscription_contributions")
    suspend fun getAllContributions(): List<SubscriptionContributionEntity>

    @Transaction
    suspend fun getBackupSnapshot(settings: AppSettingsBackup): AppBackupSnapshot =
        AppBackupSnapshot(
            services = getAllServices(),
            plans = getAllPlans(),
            subscriptions = getAllSubscriptions(),
            renewalPlans = getAllRenewalPlans(),
            renewalEvents = getAllRenewalEvents(),
            paymentRecords = getAllPaymentRecords(),
            reminderRules = getAllReminderRules(),
            settings = settings,
            priceHistory = getAllPriceHistory(),
            scenarios = getAllScenarios(),
            scenarioAdjustments = getAllScenarioAdjustments(),
            householdMembers = getAllHouseholdMembers(),
            contributions = getAllContributions(),
        )

    @Query("DELETE FROM payment_records")
    suspend fun deleteAllPaymentRecords()

    @Query("DELETE FROM renewal_events")
    suspend fun deleteAllRenewalEvents()

    @Query("DELETE FROM renewal_plans")
    suspend fun deleteAllRenewalPlans()

    @Query("DELETE FROM reminder_rules")
    suspend fun deleteAllReminderRules()

    @Query("DELETE FROM price_history")
    suspend fun deleteAllPriceHistory()

    @Query("DELETE FROM scenario_adjustments")
    suspend fun deleteAllScenarioAdjustments()

    @Query("DELETE FROM scenarios")
    suspend fun deleteAllScenarios()

    @Query("DELETE FROM subscription_contributions")
    suspend fun deleteAllContributions()

    @Query("DELETE FROM household_members")
    suspend fun deleteAllHouseholdMembers()

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAllSubscriptions()

    @Query("DELETE FROM plans")
    suspend fun deleteAllPlans()

    @Query("DELETE FROM services")
    suspend fun deleteAllServices()

    @Transaction
    suspend fun replaceAllData(snapshot: AppBackupSnapshot) {
        deleteAllPaymentRecords()
        deleteAllRenewalEvents()
        deleteAllRenewalPlans()
        deleteAllReminderRules()
        deleteAllPriceHistory()
        deleteAllContributions()
        deleteAllHouseholdMembers()
        deleteAllScenarioAdjustments()
        deleteAllScenarios()
        deleteAllSubscriptions()
        deleteAllPlans()
        deleteAllServices()
        insertServices(snapshot.services)
        insertPlans(snapshot.plans)
        insertSubscriptions(snapshot.subscriptions)
        insertRenewalPlans(snapshot.renewalPlans)
        insertRenewalEvents(snapshot.renewalEvents)
        insertPaymentRecords(snapshot.paymentRecords)
        insertReminderRules(snapshot.reminderRules)
        insertPriceHistory(snapshot.priceHistory)
        insertScenarios(snapshot.scenarios)
        insertScenarioAdjustments(snapshot.scenarioAdjustments)
        insertHouseholdMembers(snapshot.householdMembers)
        insertContributions(snapshot.contributions)
    }

    @Transaction
    suspend fun importSubscriptions(
        services: List<ServiceEntity>,
        plans: List<PlanEntity>,
        subscriptions: List<SubscriptionEntity>,
    ) {
        insertServices(services)
        insertPlans(plans)
        insertSubscriptions(subscriptions)
    }

    @Query("SELECT * FROM reminder_rules WHERE subscriptionId = :subscriptionId LIMIT 1")
    fun observeReminderRule(subscriptionId: String): Flow<ReminderRuleEntity?>

    @Query("SELECT * FROM reminder_rules WHERE subscriptionId = :subscriptionId LIMIT 1")
    suspend fun findReminderRule(subscriptionId: String): ReminderRuleEntity?

    @Query("SELECT * FROM reminder_rules")
    suspend fun getReminderRules(): List<ReminderRuleEntity>

    @Query(
        """
        SELECT subscriptions.id AS subscriptionId,
               subscriptions.status AS subscriptionStatus,
               services.name AS serviceName,
               COALESCE(
                   renewal_plans.plannedDateEpochMillis,
                   subscriptions.nextRenewalDateEpochMillis
               ) AS dueDateEpochMillis,
               renewal_plans.decision AS renewalDecision,
               COALESCE(renewal_plans.amountMinorUnits, plans.priceMinorUnits)
                   AS expectedAmountMinorUnits,
               COALESCE(renewal_plans.currencyCode, plans.currencyCode) AS currencyCode,
               renewal_events.status AS renewalEventStatus
        FROM subscriptions
        INNER JOIN services ON services.id = subscriptions.serviceId
        INNER JOIN plans ON plans.id = subscriptions.currentPlanId
        LEFT JOIN renewal_plans ON renewal_plans.subscriptionId = subscriptions.id
        LEFT JOIN renewal_events
            ON renewal_events.subscriptionId = subscriptions.id
            AND renewal_events.dueDateEpochMillis = COALESCE(
                renewal_plans.plannedDateEpochMillis,
                subscriptions.nextRenewalDateEpochMillis
            )
        WHERE subscriptions.id = :subscriptionId
        """,
    )
    suspend fun findReminderTarget(subscriptionId: String): ReminderTargetRow?

    @Transaction
    suspend fun saveSubscription(
        service: ServiceEntity,
        plan: PlanEntity,
        subscription: SubscriptionEntity,
        fromEpochMillis: Long,
    ) {
        val latestPrice = findLatestPriceHistory(subscription.id)
        deleteFutureUnconfirmedEvents(subscription.id, fromEpochMillis)
        upsertService(service)
        upsertPlan(plan)
        upsertSubscription(subscription)
        if (
            latestPrice == null ||
            latestPrice.planName != plan.name ||
            latestPrice.priceMinorUnits != plan.priceMinorUnits ||
            latestPrice.currencyCode != plan.currencyCode ||
            latestPrice.billingCycle != plan.billingCycle ||
            latestPrice.validityDays != plan.validityDays
        ) {
            val now = System.currentTimeMillis()
            insertPriceHistory(
                PriceHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    subscriptionId = subscription.id,
                    planId = plan.id,
                    planName = plan.name,
                    priceMinorUnits = plan.priceMinorUnits,
                    currencyCode = plan.currencyCode,
                    billingCycle = plan.billingCycle,
                    validityDays = plan.validityDays,
                    recordedAtEpochMillis = maxOf(
                        now,
                        (latestPrice?.recordedAtEpochMillis ?: (now - 1L)) + 1L,
                    ),
                ),
            )
        }
    }

    @Transaction
    suspend fun saveRenewalPlan(
        customPlan: PlanEntity?,
        renewalPlan: RenewalPlanEntity,
        event: RenewalEventEntity,
        fromEpochMillis: Long,
    ) {
        deleteFutureUnconfirmedEvents(renewalPlan.subscriptionId, fromEpochMillis)
        if (customPlan != null) upsertPlan(customPlan)
        upsertRenewalPlan(renewalPlan)
        upsertRenewalEvent(event)
        if (renewalPlan.decision == "DISCONTINUE") {
            deleteUnconfirmedEventsAfter(
                renewalPlan.subscriptionId,
                renewalPlan.plannedDateEpochMillis,
            )
        }
    }

    @Query(
        """
        DELETE FROM renewal_events
        WHERE subscriptionId = :subscriptionId
          AND dueDateEpochMillis >= :fromEpochMillis
          AND status IN ('UPCOMING', 'PLANNED')
        """,
    )
    suspend fun deleteFutureUnconfirmedEvents(subscriptionId: String, fromEpochMillis: Long)

    @Query(
        """
        DELETE FROM renewal_events
        WHERE subscriptionId = :subscriptionId
          AND dueDateEpochMillis > :afterEpochMillis
          AND status IN ('UPCOMING', 'PLANNED')
        """,
    )
    suspend fun deleteUnconfirmedEventsAfter(subscriptionId: String, afterEpochMillis: Long)

    @Query("UPDATE subscriptions SET status = :status WHERE id = :subscriptionId")
    suspend fun updateSubscriptionStatus(subscriptionId: String, status: String)

    @Query(
        """
        SELECT status FROM renewal_events
        WHERE subscriptionId = :subscriptionId
          AND dueDateEpochMillis = :dueDateEpochMillis
        LIMIT 1
        """,
    )
    suspend fun findRenewalEventStatus(
        subscriptionId: String,
        dueDateEpochMillis: Long,
    ): String?

    @Query("SELECT COUNT(*) FROM subscriptions WHERE status = :status")
    fun observeSubscriptionCount(status: String): Flow<Int>

    @Query(
        """
        SELECT currencyCode,
               SUM(amountMinorUnits) AS amountMinorUnits,
               COUNT(*) AS paymentCount
        FROM payment_records
        GROUP BY currencyCode
        ORDER BY currencyCode
        """,
    )
    fun observeActualSpending(): Flow<List<ActualSpendingRow>>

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
        SELECT renewal_events.id AS id,
               renewal_events.subscriptionId AS subscriptionId,
               renewal_events.dueDateEpochMillis AS dueDateEpochMillis,
               renewal_events.expectedAmountMinorUnits AS expectedAmountMinorUnits,
               renewal_events.currencyCode AS currencyCode,
               renewal_events.status AS status,
               renewal_events.renewalDecision AS renewalDecision,
               services.name AS serviceName
        FROM renewal_events
        INNER JOIN subscriptions ON subscriptions.id = renewal_events.subscriptionId
        INNER JOIN services ON services.id = subscriptions.serviceId
        WHERE renewal_events.dueDateEpochMillis >= :fromEpochMillis
          AND renewal_events.status IN ('UPCOMING', 'PLANNED', 'DUE', 'OVERDUE')
          AND subscriptions.status IN ('ACTIVE', 'PLANNED')
        ORDER BY renewal_events.dueDateEpochMillis
        LIMIT 1
        """,
    )
    suspend fun getNextWidgetRenewal(fromEpochMillis: Long): UpcomingRenewalRow?

    @Query(
        """
        SELECT renewal_events.id AS id,
               renewal_events.subscriptionId AS subscriptionId,
               renewal_events.dueDateEpochMillis AS dueDateEpochMillis,
               renewal_events.expectedAmountMinorUnits AS expectedAmountMinorUnits,
               renewal_events.currencyCode AS currencyCode,
               renewal_events.status AS status,
               renewal_events.renewalDecision AS renewalDecision,
               services.name AS serviceName
        FROM renewal_events
        INNER JOIN subscriptions ON subscriptions.id = renewal_events.subscriptionId
        INNER JOIN services ON services.id = subscriptions.serviceId
        WHERE renewal_events.dueDateEpochMillis >= :fromEpochMillis
          AND renewal_events.dueDateEpochMillis < :untilEpochMillis
          AND (
            subscriptions.status NOT IN ('ARCHIVED', 'CANCELLED', 'EXPIRED')
            OR (
              renewal_events.dueDateEpochMillis < :todayStartEpochMillis
              AND renewal_events.status IN ('PAID', 'SKIPPED', 'FAILED', 'OVERDUE')
            )
          )
        ORDER BY renewal_events.dueDateEpochMillis, services.name
        """,
    )
    fun observeCalendarEvents(
        fromEpochMillis: Long,
        untilEpochMillis: Long,
        todayStartEpochMillis: Long,
    ): Flow<List<CalendarRenewalRow>>

    @Query(
        """
        SELECT subscriptions.id AS subscriptionId,
               subscriptions.status AS subscriptionStatus,
               COALESCE(
                   renewal_plans.plannedDateEpochMillis,
                   subscriptions.nextRenewalDateEpochMillis
               ) AS nextRenewalDateEpochMillis,
               services.name AS serviceName,
               plans.priceMinorUnits AS amountMinorUnits,
               plans.currencyCode AS currencyCode,
               plans.billingCycle AS billingCycle,
               plans.validityDays AS validityDays,
               renewal_plans.decision AS renewalDecision,
               renewal_plans.planId AS renewalPlanId,
               renewal_plans.plannedDateEpochMillis AS plannedDateEpochMillis,
               renewal_plans.amountMinorUnits AS plannedAmountMinorUnits,
               renewal_plans.currencyCode AS plannedCurrencyCode,
               planned_plans.name AS plannedPlanName,
               planned_plans.priceMinorUnits AS plannedPlanPriceMinorUnits,
               planned_plans.billingCycle AS plannedBillingCycle,
               planned_plans.validityDays AS plannedValidityDays
        FROM subscriptions
        INNER JOIN services ON services.id = subscriptions.serviceId
        INNER JOIN plans ON plans.id = subscriptions.currentPlanId
        LEFT JOIN renewal_plans ON renewal_plans.subscriptionId = subscriptions.id
        LEFT JOIN plans AS planned_plans ON planned_plans.id = renewal_plans.planId
        WHERE subscriptions.status IN ('ACTIVE', 'PLANNED')
          AND (
            subscriptions.nextRenewalDateEpochMillis IS NOT NULL
            OR renewal_plans.plannedDateEpochMillis IS NOT NULL
          )
          AND (
            renewal_plans.decision IS NULL
            OR renewal_plans.decision != 'DISCONTINUE'
          )
        """,
    )
    suspend fun getRenewalSeeds(): List<RenewalSeedRow>

    @Query(
        """
        SELECT id, serviceId, name, priceMinorUnits, currencyCode, billingCycle, validityDays
        FROM plans
        WHERE serviceId = :serviceId
        ORDER BY name
        """,
    )
    fun observePlans(serviceId: String): Flow<List<PlanRow>>

    @Query(
        """
        SELECT subscriptions.id AS id,
               subscriptions.serviceId AS serviceId,
               subscriptions.currentPlanId AS currentPlanId,
               subscriptions.createdAtEpochMillis AS createdAtEpochMillis,
               subscriptions.startDateEpochMillis AS startDateEpochMillis,
               subscriptions.autoRenew AS autoRenew,
               subscriptions.notes AS notes,
               subscriptions.trialEndEpochMillis AS trialEndEpochMillis,
               services.website AS website,
               services.name AS serviceName, services.category AS category,
               subscriptions.status AS status,
               plans.name AS planName, plans.priceMinorUnits AS priceMinorUnits,
               plans.currencyCode AS currencyCode,
               plans.billingCycle AS billingCycle,
               plans.validityDays AS validityDays,
               subscriptions.nextRenewalDateEpochMillis AS nextRenewalDateEpochMillis,
               renewal_plans.planId AS renewalPlanId,
               renewal_plans.plannedDateEpochMillis AS plannedDateEpochMillis,
               renewal_plans.decision AS renewalDecision,
               renewal_plans.amountMinorUnits AS plannedAmountMinorUnits,
               renewal_plans.currencyCode AS plannedCurrencyCode,
               next_plans.name AS nextPlanName,
               next_plans.billingCycle AS nextBillingCycle,
               next_plans.validityDays AS nextValidityDays
        FROM subscriptions
        INNER JOIN services ON services.id = subscriptions.serviceId
        LEFT JOIN plans ON plans.id = subscriptions.currentPlanId
        LEFT JOIN renewal_plans ON renewal_plans.subscriptionId = subscriptions.id
        LEFT JOIN plans AS next_plans ON next_plans.id = renewal_plans.planId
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

data class ActualSpendingRow(
    val currencyCode: String,
    val amountMinorUnits: Long,
    val paymentCount: Long,
)

data class CalendarRenewalRow(
    val id: String,
    val subscriptionId: String,
    val dueDateEpochMillis: Long,
    val expectedAmountMinorUnits: Long,
    val currencyCode: String,
    val status: String,
    val renewalDecision: String?,
    val serviceName: String,
)

data class RenewalSeedRow(
    val subscriptionId: String,
    val subscriptionStatus: String,
    val nextRenewalDateEpochMillis: Long?,
    val serviceName: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val billingCycle: String,
    val validityDays: Int?,
    val renewalDecision: String? = null,
    val renewalPlanId: String? = null,
    val plannedDateEpochMillis: Long? = null,
    val plannedAmountMinorUnits: Long? = null,
    val plannedCurrencyCode: String? = null,
    val plannedPlanName: String? = null,
    val plannedPlanPriceMinorUnits: Long? = null,
    val plannedBillingCycle: String? = null,
    val plannedValidityDays: Int? = null,
)

data class PlanRow(
    val id: String,
    val serviceId: String,
    val name: String,
    val priceMinorUnits: Long,
    val currencyCode: String,
    val billingCycle: String,
    val validityDays: Int?,
)

data class ReminderTargetRow(
    val subscriptionId: String,
    val subscriptionStatus: String,
    val serviceName: String,
    val dueDateEpochMillis: Long?,
    val renewalDecision: String?,
    val expectedAmountMinorUnits: Long?,
    val currencyCode: String?,
    val renewalEventStatus: String?,
)

data class SubscriptionRow(
    val id: String,
    val serviceId: String,
    val currentPlanId: String?,
    val createdAtEpochMillis: Long,
    val startDateEpochMillis: Long?,
    val autoRenew: Boolean,
    val notes: String?,
    val trialEndEpochMillis: Long? = null,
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
    val renewalPlanId: String?,
    val plannedDateEpochMillis: Long?,
    val renewalDecision: String?,
    val plannedAmountMinorUnits: Long?,
    val plannedCurrencyCode: String?,
    val nextPlanName: String?,
    val nextBillingCycle: String?,
    val nextValidityDays: Int?,
)

data class ScenarioWithAdjustments(
    @Embedded val scenario: ScenarioEntity,
    @Relation(parentColumn = "id", entityColumn = "scenarioId")
    val adjustments: List<ScenarioAdjustmentEntity>,
)

data class ContributionRow(
    val id: String,
    val subscriptionId: String,
    val householdMemberId: String,
    val memberName: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val updatedAtEpochMillis: Long,
)
