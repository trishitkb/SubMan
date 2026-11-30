package com.subman.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Database(
    entities = [
        ServiceEntity::class,
        PlanEntity::class,
        SubscriptionEntity::class,
        RenewalPlanEntity::class,
        RenewalEventEntity::class,
        PaymentRecordEntity::class,
        ReminderRuleEntity::class,
        PriceHistoryEntity::class,
        ScenarioEntity::class,
        ScenarioAdjustmentEntity::class,
        HouseholdMemberEntity::class,
        SubscriptionContributionEntity::class,
    ],
    version = 6,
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

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS price_history (
                        id TEXT NOT NULL,
                        subscriptionId TEXT NOT NULL,
                        planId TEXT,
                        planName TEXT NOT NULL,
                        priceMinorUnits INTEGER NOT NULL,
                        currencyCode TEXT NOT NULL,
                        billingCycle TEXT NOT NULL,
                        validityDays INTEGER,
                        recordedAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(subscriptionId) REFERENCES subscriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(planId) REFERENCES plans(id)
                            ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_price_history_subscriptionId " +
                        "ON price_history(subscriptionId)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_price_history_planId ON price_history(planId)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_price_history_recordedAtEpochMillis " +
                        "ON price_history(recordedAtEpochMillis)",
                )
                database.execSQL(
                    """
                    INSERT INTO price_history (
                        id,
                        subscriptionId,
                        planId,
                        planName,
                        priceMinorUnits,
                        currencyCode,
                        billingCycle,
                        validityDays,
                        recordedAtEpochMillis
                    )
                    SELECT lower(hex(randomblob(16))),
                           subscriptions.id,
                           plans.id,
                           plans.name,
                           plans.priceMinorUnits,
                           plans.currencyCode,
                           plans.billingCycle,
                           plans.validityDays,
                           subscriptions.createdAtEpochMillis
                    FROM subscriptions
                    INNER JOIN plans ON plans.id = subscriptions.currentPlanId
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scenarios (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scenario_adjustments (
                        id TEXT NOT NULL,
                        scenarioId TEXT NOT NULL,
                        description TEXT NOT NULL,
                        currencyCode TEXT NOT NULL,
                        monthlyDeltaMinorUnits INTEGER NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(scenarioId) REFERENCES scenarios(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_scenario_adjustments_scenarioId " +
                        "ON scenario_adjustments(scenarioId)",
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS household_members (
                        id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subscription_contributions (
                        id TEXT NOT NULL,
                        subscriptionId TEXT NOT NULL,
                        householdMemberId TEXT NOT NULL,
                        amountMinorUnits INTEGER NOT NULL,
                        currencyCode TEXT NOT NULL,
                        updatedAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(subscriptionId) REFERENCES subscriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(householdMemberId) REFERENCES household_members(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_subscription_contributions_subscriptionId " +
                        "ON subscription_contributions(subscriptionId)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_subscription_contributions_householdMemberId " +
                        "ON subscription_contributions(householdMemberId)",
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_subscription_contributions_subscriptionId_householdMemberId " +
                        "ON subscription_contributions(subscriptionId, householdMemberId)",
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE subscriptions ADD COLUMN trialEndEpochMillis INTEGER DEFAULT NULL",
                )
            }
        }
    }
}
