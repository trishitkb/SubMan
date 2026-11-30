package com.subman.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.subman.app.data.model.PaymentRecordEntity
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity

@Database(
    entities = [
        ServiceEntity::class,
        PlanEntity::class,
        SubscriptionEntity::class,
        RenewalEventEntity::class,
        PaymentRecordEntity::class,
        ReminderRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao
}
