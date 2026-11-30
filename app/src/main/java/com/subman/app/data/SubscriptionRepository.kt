package com.subman.app.data

import com.subman.app.data.local.SubscriptionDao

class SubscriptionRepository(private val subscriptionDao: SubscriptionDao) {
    fun observeActiveSubscriptionCount() = subscriptionDao.observeSubscriptionCount("ACTIVE")

    fun observeUpcomingRenewals(fromEpochMillis: Long, untilEpochMillis: Long) =
        subscriptionDao.observeUpcomingRenewals(fromEpochMillis, untilEpochMillis)

    fun observeSubscriptions() = subscriptionDao.observeSubscriptions()
}
