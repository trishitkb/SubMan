package com.subman.app.data

import com.subman.app.data.local.SubscriptionDao
import com.subman.app.data.model.PlanEntity
import com.subman.app.data.model.ServiceEntity
import com.subman.app.data.model.SubscriptionEntity

class SubscriptionRepository(private val subscriptionDao: SubscriptionDao) {
    fun observeActiveSubscriptionCount() = subscriptionDao.observeSubscriptionCount("ACTIVE")

    fun observeUpcomingRenewals(fromEpochMillis: Long, untilEpochMillis: Long) =
        subscriptionDao.observeUpcomingRenewals(fromEpochMillis, untilEpochMillis)

    fun observeSubscriptions() = subscriptionDao.observeSubscriptions()

    suspend fun saveSubscription(
        service: ServiceEntity,
        plan: PlanEntity,
        subscription: SubscriptionEntity,
    ) = subscriptionDao.saveSubscription(service, plan, subscription)

    suspend fun archiveSubscription(subscriptionId: String) {
        subscriptionDao.updateSubscriptionStatus(subscriptionId, "ARCHIVED")
    }
}
