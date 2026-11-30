package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.UsageSummaryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.50: the data page's usage summary — counts, inclusive
 * local-day span and most-scanned format, all derived from the
 * history entries. The epoch-day converter here is plain UTC
 * day math so timestamps land on exact day boundaries.
 */
class UsageSummaryLogicTest {

    private val dayMs = 24L * 60 * 60 * 1000
    private val epochDayOf: (Long) -> Long = { it / dayMs }

    private fun entry(
        id: Long,
        kind: String,
        format: String?,
        epochDay: Long,
        favorite: Boolean = false
    ) = HistoryEntry(
        id = id,
        kind = kind,
        content = "content-$id",
        format = format,
        timestamp = epochDay * dayMs + 3_600_000L,
        favorite = favorite
    )

    @Test
    fun emptyHistoryHasNoSummary() {
        assertNull(UsageSummaryLogic.summarize(emptyList(), 100L, epochDayOf))
    }

    @Test
    fun sameDayIsDayOne() {
        val entries = listOf(
            entry(1, HistoryEntry.KIND_SCAN, "QR_CODE", 100L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 100L, epochDayOf)!!
        assertEquals(1, summary.daysUsed)
        assertEquals(1, summary.scans)
        assertEquals(0, summary.creates)
    }

    @Test
    fun daySpanCrossesMonthsByNaturalDays() {
        // Epoch day 19753 is 2024-01-31 and 19755 is 2024-02-02 in
        // UTC: Jan 31 -> Feb 2 inclusive is 3 days used.
        val entries = listOf(
            entry(2, HistoryEntry.KIND_SCAN, "QR_CODE", 19755L),
            entry(1, HistoryEntry.KIND_CREATE, "QR_CODE", 19753L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 19755L, epochDayOf)!!
        assertEquals(3, summary.daysUsed)
    }

    @Test
    fun countsSplitByKindAndFavoritesSpanBoth() {
        val entries = listOf(
            entry(4, HistoryEntry.KIND_CREATE, "QR_CODE", 100L, favorite = true),
            entry(3, HistoryEntry.KIND_SCAN, "QR_CODE", 100L),
            entry(2, HistoryEntry.KIND_SCAN, "EAN_13", 99L, favorite = true),
            entry(1, HistoryEntry.KIND_CREATE, "CODE_128", 99L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 100L, epochDayOf)!!
        assertEquals(2, summary.scans)
        assertEquals(2, summary.creates)
        assertEquals(2, summary.favorites)
        assertEquals(2, summary.daysUsed)
    }

    @Test
    fun topFormatCountsScansOnlyAndBreaksTiesByFirstOccurrence() {
        // List order is newest first: EAN_13 occurs before QR_CODE
        // in the list, both scanned twice — EAN_13 wins the tie.
        // The creates' QR_CODE must not inflate the scan count.
        val entries = listOf(
            entry(6, HistoryEntry.KIND_CREATE, "QR_CODE", 100L),
            entry(5, HistoryEntry.KIND_SCAN, "EAN_13", 100L),
            entry(4, HistoryEntry.KIND_SCAN, "QR_CODE", 100L),
            entry(3, HistoryEntry.KIND_SCAN, "QR_CODE", 100L),
            entry(2, HistoryEntry.KIND_SCAN, "EAN_13", 99L),
            entry(1, HistoryEntry.KIND_CREATE, "QR_CODE", 99L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 100L, epochDayOf)!!
        assertEquals("EAN_13", summary.topScanFormat)
        assertEquals(2, summary.topScanFormatCount)
    }

    @Test
    fun scansWithoutFormatsLeaveTopNull() {
        val entries = listOf(
            entry(2, HistoryEntry.KIND_SCAN, null, 100L),
            entry(1, HistoryEntry.KIND_SCAN, " ", 100L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 100L, epochDayOf)!!
        assertNull(summary.topScanFormat)
        assertEquals(0, summary.topScanFormatCount)
        assertEquals(2, summary.scans)
    }

    @Test
    fun futureTimestampsClampToDayOne() {
        val entries = listOf(
            entry(1, HistoryEntry.KIND_SCAN, "QR_CODE", 105L)
        )
        val summary = UsageSummaryLogic.summarize(entries, 100L, epochDayOf)!!
        assertEquals(1, summary.daysUsed)
    }
}
