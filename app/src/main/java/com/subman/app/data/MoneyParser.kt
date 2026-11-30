package com.subman.app.data

import java.math.RoundingMode

internal object MoneyParser {
    fun parseMinorUnits(value: String): Long? {
        val amount = value.trim().toBigDecimalOrNull() ?: return null
        return try {
            amount.setScale(2, RoundingMode.UNNECESSARY)
                .movePointRight(2)
                .longValueExact()
        } catch (exception: ArithmeticException) {
            null
        }
    }
}
