package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.TodayCardLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * v1.0.60: the home page's today card — today's scan/create
 * counts split by kind over the same local-day boundary the
 * history stats use, plus the newest entry overall. The entries
 * list is newest-first, exactly as the app keeps it.
 */
class TodayCardLogicTest {

    private val todayStart = 1_700_000_000_000L

    private fun entry(id: Long, kind: String, timestamp: Long) = HistoryEntry(
        id = id,
        kind = kind,
        content = "content-$id",
        format = "QR_CODE",
        timestamp = timestamp
    )

    @Test
    fun emptyHistoryHasNoCard() {
        assertNull(TodayCardLogic.aggregate(emptyList(), todayStart))
    }

    @Test
    fun countsTodayByKindOnly() {
        val entries = listOf(
            entry(5, HistoryEntry.KIND_SCAN, todayStart + 5_000),
            entry(4, HistoryEntry.KIND_CREATE, todayStart + 4_000),
            entry(3, HistoryEntry.KIND_SCAN, todayStart + 3_000),
            entry(2, HistoryEntry.KIND_SCAN, todayStart - 1),
            entry(1, HistoryEntry.KIND_CREATE, todayStart - 60_000)
        )
        val summary = TodayCardLogic.aggregate(entries, todayStart)!!
        assertEquals(2, summary.scansToday)
        assertEquals(1, summary.createsToday)
    }

    @Test
    fun boundaryTimestampCountsAsToday() {
        val entries = listOf(
            entry(2, HistoryEntry.KIND_SCAN, todayStart),
            entry(1, HistoryEntry.KIND_CREATE, todayStart - 1)
        )
        val summary = TodayCardLogic.aggregate(entries, todayStart)!!
        assertEquals(1, summary.scansToday)
        assertEquals(0, summary.createsToday)
    }

    @Test
    fun historyWithoutTodayStillHasCardWithZeroCounts() {
        val entries = listOf(
            entry(1, HistoryEntry.KIND_SCAN, todayStart - 86_400_000)
        )
        val summary = TodayCardLogic.aggregate(entries, todayStart)!!
        assertEquals(0, summary.scansToday)
        assertEquals(0, summary.createsToday)
    }

    @Test
    fun latestIsTheNewestEntryOverall() {
        val newest = entry(9, HistoryEntry.KIND_CREATE, todayStart - 86_400_000)
        val entries = listOf(
            newest,
            entry(8, HistoryEntry.KIND_SCAN, todayStart - 90_000_000)
        )
        val summary = TodayCardLogic.aggregate(entries, todayStart)!!
        assertSame(newest, summary.latest)
    }

    @Test
    fun unknownKindsAreNotCounted() {
        val entries = listOf(
            entry(1, "other", todayStart + 1_000)
        )
        val summary = TodayCardLogic.aggregate(entries, todayStart)!!
        assertEquals(0, summary.scansToday)
        assertEquals(0, summary.createsToday)
    }
}
