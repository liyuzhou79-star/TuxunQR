package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HistoryChartLogicTest {

    private val dayMs = 24L * 60 * 60 * 1000

    /** Local midnight of the given date, via the same Calendar path
     *  the screen uses, so boundaries are real natural days. */
    private fun midnight(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    /** Seven ascending midnights ending at [lastDay]. */
    private fun weekEnding(year: Int, month: Int, day: Int): List<Long> {
        val last = midnight(year, month, day)
        return (6 downTo 0).map { last - it * dayMs }
    }

    private fun entry(
        id: Long,
        kind: String = HistoryEntry.KIND_SCAN,
        timestamp: Long
    ) = HistoryEntry(id, kind, "item-$id", "QR_CODE", timestamp, false)

    @Test
    fun emptyHistoryAllZero() {
        val series = HistoryChartLogic.dailySeries(emptyList(), weekEnding(2026, Calendar.FEBRUARY, 4))
        assertEquals(7, series.size)
        assertTrue(series.all { it.scans == 0 && it.creates == 0 && it.total == 0 })
        assertEquals(0, HistoryChartLogic.maxValue(series))
    }

    @Test
    fun midnightBelongsToItsOwnDay() {
        val starts = weekEnding(2026, Calendar.FEBRUARY, 4)
        val entries = listOf(
            entry(1, timestamp = starts[6]),               // today 00:00:00.000
            entry(2, timestamp = starts[6] - 1),           // yesterday 23:59:59.999
            entry(3, timestamp = starts[0]),               // first day 00:00
            entry(4, timestamp = starts[0] + dayMs - 1)    // first day 23:59:59.999
        )
        val series = HistoryChartLogic.dailySeries(entries, starts)
        assertEquals(2, series[0].scans)
        assertEquals(1, series[5].scans)
        assertEquals(1, series[6].scans)
    }

    @Test
    fun crossMonthBoundaries() {
        // Week spanning Jan 29 .. Feb 4: buckets must follow the
        // supplied midnights, not naive month arithmetic.
        val starts = weekEnding(2026, Calendar.FEBRUARY, 4)
        assertEquals(midnight(2026, Calendar.JANUARY, 29), starts[0])
        assertEquals(midnight(2026, Calendar.FEBRUARY, 1), starts[3])
        val entries = listOf(
            entry(1, kind = HistoryEntry.KIND_CREATE, timestamp = midnight(2026, Calendar.JANUARY, 31) + 3_600_000L),
            entry(2, kind = HistoryEntry.KIND_CREATE, timestamp = midnight(2026, Calendar.FEBRUARY, 1) + 1L)
        )
        val series = HistoryChartLogic.dailySeries(entries, starts)
        assertEquals(1, series[2].creates)
        assertEquals(1, series[3].creates)
        assertEquals(0, series[2].scans)
    }

    @Test
    fun kindsCountedSeparatelyAndUnknownIgnored() {
        val starts = weekEnding(2026, Calendar.FEBRUARY, 4)
        val t = starts[6] + 1_000L
        val entries = listOf(
            entry(1, kind = HistoryEntry.KIND_SCAN, timestamp = t),
            entry(2, kind = HistoryEntry.KIND_CREATE, timestamp = t),
            entry(3, kind = HistoryEntry.KIND_CREATE, timestamp = t),
            entry(4, kind = "other", timestamp = t)
        )
        val today = HistoryChartLogic.dailySeries(entries, starts)[6]
        assertEquals(1, today.scans)
        assertEquals(2, today.creates)
        assertEquals(3, today.total)
    }

    @Test
    fun outsideWindowExcludedFutureCountsAsToday() {
        val starts = weekEnding(2026, Calendar.FEBRUARY, 4)
        val entries = listOf(
            entry(1, timestamp = starts[0] - 1),            // 8th day back: out
            entry(2, timestamp = starts[6] + 3 * dayMs)     // future: today bucket
        )
        val series = HistoryChartLogic.dailySeries(entries, starts)
        assertEquals(1, series.sumOf { it.total })
        assertEquals(1, series[6].scans)
    }

    @Test
    fun barFractionNormalization() {
        assertEquals(0f, HistoryChartLogic.barFraction(0, 0), 0.0001f)
        assertEquals(0f, HistoryChartLogic.barFraction(5, 0), 0.0001f)
        assertEquals(0f, HistoryChartLogic.barFraction(0, 5), 0.0001f)
        assertEquals(0.5f, HistoryChartLogic.barFraction(3, 6), 0.0001f)
        assertEquals(1f, HistoryChartLogic.barFraction(6, 6), 0.0001f)
        assertEquals(1f, HistoryChartLogic.barFraction(9, 6), 0.0001f)
    }

    @Test
    fun maxValueIsLargestSingleBar() {
        val starts = weekEnding(2026, Calendar.FEBRUARY, 4)
        val entries = listOf(
            entry(1, timestamp = starts[6]),
            entry(2, kind = HistoryEntry.KIND_CREATE, timestamp = starts[5]),
            entry(3, kind = HistoryEntry.KIND_CREATE, timestamp = starts[5]),
            entry(4, kind = HistoryEntry.KIND_CREATE, timestamp = starts[5])
        )
        val series = HistoryChartLogic.dailySeries(entries, starts)
        assertEquals(3, HistoryChartLogic.maxValue(series))
    }
}
