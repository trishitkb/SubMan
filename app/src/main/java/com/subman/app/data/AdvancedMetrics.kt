package com.subman.app.data

import com.subman.app.data.model.ScenarioAdjustmentEntity

data class ScenarioProjection(
    val currencyCode: String,
    val currentMonthlyMinorUnits: Long,
    val monthlyChangeMinorUnits: Long,
    val projectedMonthlyMinorUnits: Long,
)

internal object ScenarioMetrics {
    fun project(
        currentMonthly: List<CurrencyTotal>,
        adjustments: List<ScenarioAdjustmentEntity>,
    ): List<ScenarioProjection> {
        val currentByCurrency = currentMonthly.associate { it.currencyCode to it.amountMinorUnits }
        val changesByCurrency = adjustments
            .groupBy(ScenarioAdjustmentEntity::currencyCode)
            .mapValues { (_, rows) -> rows.sumOf(ScenarioAdjustmentEntity::monthlyDeltaMinorUnits) }
        return (currentByCurrency.keys + changesByCurrency.keys)
            .distinct()
            .sorted()
            .map { currencyCode ->
                val current = currentByCurrency[currencyCode] ?: 0L
                val change = changesByCurrency[currencyCode] ?: 0L
                ScenarioProjection(
                    currencyCode = currencyCode,
                    currentMonthlyMinorUnits = current,
                    monthlyChangeMinorUnits = change,
                    projectedMonthlyMinorUnits = current + change,
                )
            }
    }
}
