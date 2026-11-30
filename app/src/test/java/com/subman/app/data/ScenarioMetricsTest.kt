package com.subman.app.data

import com.subman.app.data.model.ScenarioAdjustmentEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ScenarioMetricsTest {
    @Test
    fun projectionGroupsAdjustmentsByCurrencyAndKeepsUnchangedBaselineCurrencies() {
        val projection = ScenarioMetrics.project(
            currentMonthly = listOf(
                CurrencyTotal("EUR", 2_500L),
                CurrencyTotal("USD", 4_000L),
            ),
            adjustments = listOf(
                adjustment("EUR", 500L),
                adjustment("USD", -1_000L),
                adjustment("USD", 250L),
                adjustment("GBP", 900L),
            ),
        )

        assertEquals(
            listOf(
                ScenarioProjection("EUR", 2_500L, 500L, 3_000L),
                ScenarioProjection("GBP", 0L, 900L, 900L),
                ScenarioProjection("USD", 4_000L, -750L, 3_250L),
            ),
            projection,
        )
    }

    @Test
    fun projectionRetainsCurrencyWithZeroNetChange() {
        val projection = ScenarioMetrics.project(
            currentMonthly = listOf(CurrencyTotal("INR", 1_200L)),
            adjustments = listOf(adjustment("INR", -300L), adjustment("INR", 300L)),
        )

        assertEquals(listOf(ScenarioProjection("INR", 1_200L, 0L, 1_200L)), projection)
    }

    private fun adjustment(currencyCode: String, deltaMinorUnits: Long) =
        ScenarioAdjustmentEntity(
            id = "$currencyCode-$deltaMinorUnits",
            scenarioId = "scenario",
            description = "Adjustment",
            currencyCode = currencyCode,
            monthlyDeltaMinorUnits = deltaMinorUnits,
            createdAtEpochMillis = 1L,
        )
}
