package com.subman.app.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val website: String?,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "plans",
    foreignKeys = [
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("serviceId")],
)
data class PlanEntity(
    @PrimaryKey val id: String,
    val serviceId: String,
    val name: String,
    val priceMinorUnits: Long,
    val currencyCode: String = "INR",
    val billingCycle: String,
    val validityDays: Int?,
    val features: String?,
)

@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["currentPlanId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("serviceId"), Index("currentPlanId"), Index("status")],
)
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    val serviceId: String,
    val currentPlanId: String?,
    val status: String,
    val startDateEpochMillis: Long?,
    val nextRenewalDateEpochMillis: Long?,
    val autoRenew: Boolean,
    val notes: String?,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "renewal_plans",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["subscriptionId"], unique = true),
        Index("planId"),
    ],
)
data class RenewalPlanEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val planId: String?,
    val plannedDateEpochMillis: Long,
    val decision: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "renewal_events",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subscriptionId"), Index("dueDateEpochMillis"), Index("status")],
)
data class RenewalEventEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val dueDateEpochMillis: Long,
    val expectedAmountMinorUnits: Long,
    val currencyCode: String = "INR",
    val status: String,
    val renewalDecision: String?,
)

@Entity(
    tableName = "payment_records",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RenewalEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["renewalEventId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("subscriptionId"), Index("renewalEventId")],
)
data class PaymentRecordEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val renewalEventId: String?,
    val paidAtEpochMillis: Long,
    val amountMinorUnits: Long,
    val currencyCode: String = "INR",
    val paymentMethod: String?,
)

@Entity(
    tableName = "reminder_rules",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["subscriptionId"], unique = true)],
)
data class ReminderRuleEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val daysBefore: Int,
    val hourOfDay: Int,
    val minute: Int,
    val enabled: Boolean,
    @ColumnInfo(defaultValue = "0") val repeatDaily: Boolean = false,
    @ColumnInfo(defaultValue = "NULL") val nextTriggerEpochMillis: Long? = null,
    @ColumnInfo(defaultValue = "NULL") val snoozedUntilEpochMillis: Long? = null,
)
