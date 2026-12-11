package com.fengdoudou.ledger

import com.fengdoudou.ledger.util.evaluateAmountExpression
import com.fengdoudou.ledger.util.hasMathOperator
import com.fengdoudou.ledger.util.toCompactYuan
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    @Test
    fun yuanToCents_parsesIntegersAndDecimals() {
        assertEquals(0L, "0".yuanToCents())
        assertEquals(2800L, "28".yuanToCents())
        assertEquals(2850L, "28.5".yuanToCents())
        assertEquals(1999L, "19.99".yuanToCents())
        assertEquals(-500L, "-5".yuanToCents())
        assertNull("".yuanToCents())
        assertNull("abc".yuanToCents())
    }

    @Test
    fun toYuanString_formatsNegativeAndPositive() {
        assertEquals("0.00", 0L.toYuanString())
        assertEquals("28.50", 2850L.toYuanString())
        assertEquals("-12.05", (-1205L).toYuanString())
    }

    @Test
    fun toCompactYuan_avoidsClippingInNarrowCells() {
        assertEquals("28", 2800L.toCompactYuan())
        assertEquals("28.5", 2850L.toCompactYuan())
        assertEquals("28.55", 2855L.toCompactYuan())
        assertEquals("1k", 100_000L.toCompactYuan())
        assertEquals("1.2k", 128_000L.toCompactYuan())
        assertEquals("1w", 1_000_000L.toCompactYuan())
        assertEquals("1.2w", 1_250_000L.toCompactYuan())
    }

    @Test
    fun evaluateAmountExpression_handlesSingleAndChainedOps() {
        assertEquals(2850L, evaluateAmountExpression("28.5"))
        assertEquals(4430L, evaluateAmountExpression("28.5+15.8"))
        assertEquals(3930L, evaluateAmountExpression("28.5+15.8-5"))
        assertEquals(8766L, evaluateAmountExpression("100-12.34"))
        assertEquals(0L, evaluateAmountExpression("10-10"))
        assertEquals(-200L, evaluateAmountExpression("3-5"))
        assertNull(evaluateAmountExpression(""))
        assertNull(evaluateAmountExpression("28.5+"))
        assertNull(evaluateAmountExpression("28++5"))
        assertNull(evaluateAmountExpression("12*3"))
    }

    @Test
    fun hasMathOperator_ignoresLeadingMinus() {
        assertFalse(hasMathOperator("28.5"))
        assertFalse(hasMathOperator("-28.5"))
        assertTrue(hasMathOperator("28.5+1"))
        assertTrue(hasMathOperator("100-20"))
    }
}