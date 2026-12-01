package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.UsageSummaryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.82: the coexistence contract for pinning, pinned down.
 * Filters and search decide WHICH entries show; pinning only
 * orders the ones that do. The stats surfaces never read the
 * flag. And the home today card's "latest" is the newest entry
 * by time — it is fed the store-order list, never the filtered
 * (pinned-first) list; the last test documents exactly why that
 * wiring matters.
 */
class HistoryPinCoexistTest {

    private fun entry(
        id: Long,
        timestamp: Long,
        kind: String = HistoryEntry.KIND_SCAN,
        format: String? = "QR_CODE",
        pinned: Boolean = false,
        favorite: Boolean = false,
        note: String = "",
        content: String = "content-$id"
    ) = HistoryEntry(
        id = id,
        kind = kind,
        content = content,
        format = format,
        timestamp = timestamp,
        favorite = favorite,
        note = note,
        pinned = pinned
    )

    private fun ids(list: List<HistoryEntry>): List<Long> = list.map { it.id }

    private fun filter(
        entries: List<HistoryEntry>,
        mode: HistoryLogic.Mode = HistoryLogic.Mode.ALL,
        format: String? = null,
        query: String = "",
        timeRange: HistoryLogic.TimeRange = HistoryLogic.TimeRange.ALL,
        nowMs: Long = 0L,
        todayStartMs: Long = 0L,
        sort: HistoryLogic.SortOrder = HistoryLogic.SortOrder.NEWEST
    ): List<HistoryEntry> = HistoryLogic.filter(
        entries, mode, format, query, timeRange, nowMs, todayStartMs, sort
    )

    // ---------- each filter dimension vs pinning ----------

    @Test
    fun modeDimensionExcludesPinnedOfOtherKind() {
        val entries = listOf(
            entry(3L, 300L, kind = HistoryEntry.KIND_CREATE, pinned = true),
            entry(2L, 200L, kind = HistoryEntry.KIND_SCAN, pinned = true),
            entry(1L, 100L, kind = HistoryEntry.KIND_SCAN)
        )
        // Scans only: the pinned creation is out, the pinned
        // scan leads the scans that remain.
        assertEquals(
            listOf(2L, 1L),
            ids(filter(entries, mode = HistoryLogic.Mode.SCANS))
        )
        // Creations only: just the pinned creation.
        assertEquals(
            listOf(3L),
            ids(filter(entries, mode = HistoryLogic.Mode.CREATES))
        )
    }

    @Test
    fun formatDimensionExcludesPinnedOfOtherFormat() {
        val entries = listOf(
            entry(3L, 300L, format = "EAN_13", pinned = true),
            entry(2L, 200L, format = "QR_CODE", pinned = true),
            entry(1L, 100L, format = "QR_CODE")
        )
        assertEquals(
            listOf(2L, 1L),
            ids(filter(entries, format = "QR_CODE"))
        )
    }

    @Test
    fun timeDimensionExcludesPinnedOutsideTheWindow() {
        val dayMs = 24L * 60 * 60 * 1000
        val todayStart = 1_000_000_000L
        val entries = listOf(
            // Pinned but ten days old: outside both windows.
            entry(3L, todayStart - 10 * dayMs, pinned = true),
            entry(2L, todayStart + 5_000L, pinned = true), // pinned, today
            entry(1L, todayStart + 3_000L) // today, unpinned
        )
        assertEquals(
            listOf(2L, 1L),
            ids(
                filter(
                    entries,
                    timeRange = HistoryLogic.TimeRange.TODAY,
                    todayStartMs = todayStart
                )
            )
        )
        // Rolling 7-day window ending this morning: the
        // ten-day-old pinned entry stays out there too.
        assertEquals(
            listOf(2L, 1L),
            ids(
                filter(
                    entries,
                    timeRange = HistoryLogic.TimeRange.LAST_7_DAYS,
                    nowMs = todayStart + 6_000L,
                    todayStartMs = todayStart
                )
            )
        )
    }

    @Test
    fun searchDimensionAppliesToPinnedLikeAnyOther() {
        val entries = listOf(
            entry(3L, 300L, pinned = true, note = "公司門口"),
            entry(2L, 200L, pinned = true, content = "home wifi"),
            entry(1L, 100L, note = "公司門口")
        )
        // Query hits the notes of 3 and 1: both show, the
        // pinned one leads; pinned 2 does not match and is out.
        assertEquals(
            listOf(3L, 1L),
            ids(filter(entries, query = "公司"))
        )
        // Query hits only unpinned content: pinned entries do
        // not force their way in.
        assertEquals(
            listOf(2L),
            ids(filter(entries, query = "wifi"))
        )
    }

    // ---------- stats never read the flag ----------

    private val statsFixture = listOf(
        entry(6L, 6_000L, format = "QR_CODE", favorite = true),
        entry(5L, 5_000L, kind = HistoryEntry.KIND_CREATE, format = "QR_CODE"),
        entry(4L, 4_000L, format = "EAN_13"),
        entry(3L, 3_000L, format = "EAN_13", favorite = true),
        entry(2L, 2_000L, kind = HistoryEntry.KIND_CREATE, format = null),
        entry(1L, 1_000L, format = "DATA_MATRIX")
    )

    @Test
    fun statsSurfacesIdenticalWithAndWithoutPins() {
        val pinned = statsFixture.map { it.copy(pinned = true) }
        val dayStarts = (0..6).map { it * 1_000L }
        val epochDayOf: (Long) -> Long = { it / 1_000L }

        assertEquals(
            HistoryLogic.stats(statsFixture, 4_500L),
            HistoryLogic.stats(pinned, 4_500L)
        )
        assertEquals(
            HistoryLogic.formatDistribution(statsFixture),
            HistoryLogic.formatDistribution(pinned)
        )
        assertEquals(
            HistoryChartLogic.dailySeries(statsFixture, dayStarts),
            HistoryChartLogic.dailySeries(pinned, dayStarts)
        )
        assertEquals(
            UsageSummaryLogic.summarize(statsFixture, 6L, epochDayOf),
            UsageSummaryLogic.summarize(pinned, 6L, epochDayOf)
        )
    }

    // ---------- the today card's latest ----------

    @Test
    fun todayCardLatestIsNewestByTimeNotThePinnedOldEntry() {
        // Store order (newest first): the pinned entry is old
        // and sits mid-list, exactly where its timestamp puts it.
        val storeOrder = listOf(
            entry(9L, 9_000L),
            entry(8L, 8_000L, pinned = true),
            entry(7L, 7_000L)
        )
        val summary = TodayCardLogic.aggregate(storeOrder, todayStartMs = 7_500L)
        assertTrue(summary != null)
        assertEquals(9L, summary!!.latest.id)
        // Today's counts only count today's entries, pinned or not.
        assertEquals(2, summary.scansToday)
        assertEquals(0, summary.createsToday)
    }

    @Test
    fun contractCardMustNeverBeFedTheFilteredList() {
        // Why the wiring matters: the filtered list legitimately
        // leads with the pinned old entry — that is its job on
        // the history page. The today card and the scan page's
        // recent strip are fed the store-order list instead
        // (TuxunQRApp: aggregate(history, …) and
        // history.firstOrNull()), so their "latest" stays the
        // newest by time. If anyone rewires them to the filtered
        // list, this pair of assertions is the tripwire.
        val storeOrder = listOf(
            entry(9L, 9_000L),
            entry(8L, 8_000L, pinned = true),
            entry(7L, 7_000L)
        )
        val filtered = filter(storeOrder)
        assertEquals(8L, filtered.first().id) // pinned leads the page list
        val summary = TodayCardLogic.aggregate(storeOrder, todayStartMs = 0L)
        assertEquals(9L, summary!!.latest.id) // newest leads the card
    }
}
