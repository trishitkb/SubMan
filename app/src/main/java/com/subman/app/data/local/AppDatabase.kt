package com.subman.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.subman.app.data.model.PaymentRecordEntity
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.ReminderRuleEntity
import com.subman.app.data.model.RenewalEventEntity
import com.subman.app.data.model.RenewalPlanEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity

@Database(
    entities = [
        ServiceEntity::class,
        PlanEntity::class,
        SubscriptionEntity::class,
        RenewalPlanEntity::class,
        RenewalEventEntity::class,
        PaymentRecordEntity::class,
        ReminderRuleEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE subscriptions ADD COLUMN notes TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS renewal_plans (
                        id TEXT NOT NULL,
                        subscriptionId TEXT NOT NULL,
                        planId TEXT,
                        plannedDateEpochMillis INTEGER NOT NULL,
                        decision TEXT NOT NULL,
                        amountMinorUnits INTEGER NOT NULL,
                        currencyCode TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(subscriptionId) REFERENCES subscriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(planId) REFERENCES plans(id)
                            ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_renewal_plans_subscriptionId " +
                        "ON renewal_plans(subscriptionId)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_renewal_plans_planId " +
                        "ON renewal_plans(planId)",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE reminder_rules ADD COLUMN repeatDaily INTEGER NOT NULL DEFAULT 0",
                )
                database.execSQL(
                    "ALTER TABLE reminder_rules ADD COLUMN nextTriggerEpochMillis INTEGER DEFAULT NULL",
                )
                database.execSQL(
                    "ALTER TABLE reminder_rules ADD COLUMN snoozedUntilEpochMillis INTEGER DEFAULT NULL",
                )
                database.execSQL("DROP INDEX IF EXISTS index_reminder_rules_subscriptionId")
                database.execSQL(
                    "CREATE UNIQUE INDEX index_reminder_rules_subscriptionId " +
                        "ON reminder_rules(subscriptionId)",
                )
            }
        }
    }
}
