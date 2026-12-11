package com.fengdoudou.ledger

import com.fengdoudou.ledger.data.RecurringFrequency
import com.fengdoudou.ledger.data.nextRecurringDate
import com.fengdoudou.ledger.ui.StatsCalculator
import com.fengdoudou.ledger.ui.StatsPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsAndDateTest {
    @Test
    fun halfOpenRange_excludesNextPeriodStartMidnight() {
        val zone = ZoneId.of("Asia/Shanghai")
        val start = LocalDate.of(2026, 11, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endExclusive = LocalDate.of(2026, 12, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dec1Midnight = endExclusive
        val nov30LastMs = endExclusive - 1

        assertTrue(nov30LastMs >= start && nov30LastMs < endExclusive)
        assertFalse(dec1Midnight >= start && dec1Midnight < endExclusive)
    }

    @Test
    fun averageDivisor_usesElapsedDaysInCurrentPeriodAndFullInPast() {
        val monthStart = LocalDate.of(2026, 12, 1)
        val monthEnd = LocalDate.of(2027, 1, 1)
        assertEquals(
            11,
            StatsCalculator.averageDivisor(
                period = StatsPeriod.MONTH,
                start = monthStart,
                endExclusive = monthEnd,
                totalUnits = 31,
                today = LocalDate.of(2026, 12, 11),
            ),
        )
        assertEquals(
            30,
            StatsCalculator.averageDivisor(
                period = StatsPeriod.MONTH,
                start = LocalDate.of(2026, 11, 1),
                endExclusive = LocalDate.of(2026, 12, 1),
                totalUnits = 30,
                today = LocalDate.of(2026, 12, 11),
            ),
        )
        assertEquals(
            12,
            StatsCalculator.averageDivisor(
                period = StatsPeriod.YEAR,
                start = LocalDate.of(2026, 1, 1),
                endExclusive = LocalDate.of(2027, 1, 1),
                totalUnits = 12,
                today = LocalDate.of(2026, 12, 11),
            ),
        )
        assertEquals(
            5,
            StatsCalculator.averageDivisor(
                period = StatsPeriod.WEEK,
                start = LocalDate.of(2026, 12, 7),
                endExclusive = LocalDate.of(2026, 12, 14),
                totalUnits = 7,
                today = LocalDate.of(2026, 12, 11),
            ),
        )
    }

    @Test
    fun nextRecurringDate_handlesMonthEndAndFrequencies() {
        assertEquals(
            LocalDate.of(2026, 12, 12),
            nextRecurringDate(LocalDate.of(2026, 12, 11), RecurringFrequency.DAILY),
        )
        assertEquals(
            LocalDate.of(2026, 12, 18),
            nextRecurringDate(LocalDate.of(2026, 12, 11), RecurringFrequency.WEEKLY),
        )
        assertEquals(
            LocalDate.of(2026, 2, 28),
            nextRecurringDate(LocalDate.of(2026, 1, 31), RecurringFrequency.MONTHLY),
        )
    }
}