package com.subman.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyParserTest {
    @Test
    fun parsesWholeAndFractionalRupeeAmountsIntoPaise() {
        assertEquals(19_900L, MoneyParser.parseMinorUnits("199"))
        assertEquals(19_950L, MoneyParser.parseMinorUnits("199.5"))
        assertEquals(19_999L, MoneyParser.parseMinorUnits(" 199.99 "))
    }

    @Test
    fun rejectsInvalidPrecisionAndOverflow() {
        assertNull(MoneyParser.parseMinorUnits("199.999"))
        assertNull(MoneyParser.parseMinorUnits("not an amount"))
        assertNull(MoneyParser.parseMinorUnits("999999999999999999999"))
    }
}
