package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTimeSortTest {

    private fun entry(
        id: Long,
        kind: String = HistoryEntry.KIND_SCAN,
        content: String = "item-$id",
        format: String? = "QR_CODE",
        timestamp: Long = 0L,
        favorite: Boolean = false
    ) = HistoryEntry(id, kind, content, format, timestamp, favorite)

    private val now = 10L * 24 * 60 * 60 * 1000 // day 10, ms epoch style
    private val todayStart = 10L * 24 * 60 * 60 * 1000 - 3_600_000L

    @Test
    fun timeRangeTodayKeepsOnlyToday() {
        val entries = listOf(
            entry(1, timestamp = todayStart - 1),
            entry(2, timestamp = todayStart),
            entry(3, timestamp = now)
        )
        val out = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.TODAY, now, todayStart,
            HistoryLogic.SortOrder.NEWEST
        )
        assertEquals(listOf(3L, 2L), out.map { it.id })
    }

    @Test
    fun timeRangeLast7DaysUsesRollingWindow() {
        val weekAgo = now - HistoryLogic.WEEK_MS
        val entries = listOf(
            entry(1, timestamp = weekAgo - 1),
            entry(2, timestamp = weekAgo),
            entry(3, timestamp = now - 3L * 24 * 3600 * 1000)
        )
        val out = HistoryLogic.filter(
            entries, HistoryLogic.Mode.ALL, null, "",
            HistoryLogic.TimeRange.LAST_7_DAYS, now, todayStart,
            HistoryLogic.SortOrder.NEWEST
        )
        assertEquals(listOf(3L, 2L), out.map { it.id })
    }

    @Test
    fun timeRangeStacksWithModeFormatAndQuery() {
        val entries = listOf(
            entry(1, content = "hello", timestamp = now, favorite = true),
            entry(
                2, kind = HistoryEntry.KIND_CREATE, content = "hello",
                timestamp = now, favorite = true
            ),
            entry(3, content = "hello", format = "EAN_13", timestamp = now),
            entry(4, content = "hello", timestamp = todayStart - 1)
        )
        val out = HistoryLogic.filter(
            entries, HistoryLogic.Mode.SCANS, "QR_CODE", "hello",
            HistoryLogic.TimeRange.TODAY, now, todayStart,
            HistoryLogic.SortOrder.NEWEST
        )
        assertEquals(listOf(1L), out.map { it.id })
    }

    @Test
    fun sortOrders() {
        val entries = listOf(
            entry(1, timestamp = 100L),
            entry(2, timestamp = 300L, favorite = true),
            entry(3, timestamp = 200L),
            entry(4, timestamp = 50L, favorite = true)
        )
        assertEquals(
            listOf(2L, 3L, 1L, 4L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.ALL, null, "",
                HistoryLogic.TimeRange.ALL, now, todayStart,
                HistoryLogic.SortOrder.NEWEST
            ).map { it.id }
        )
        assertEquals(
            listOf(4L, 1L, 3L, 2L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.ALL, null, "",
                HistoryLogic.TimeRange.ALL, now, todayStart,
                HistoryLogic.SortOrder.OLDEST
            ).map { it.id }
        )
        // Favourites first; inside each group still newest first.
        assertEquals(
            listOf(2L, 4L, 3L, 1L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.ALL, null, "",
                HistoryLogic.TimeRange.ALL, now, todayStart,
                HistoryLogic.SortOrder.FAVORITES_FIRST
            ).map { it.id }
        )
    }

    @Test
    fun emptyKindDistinguishesFilteredFromNoHistory() {
        assertEquals(
            HistoryLogic.EmptyKind.NO_HISTORY,
            HistoryLogic.emptyKind(totalCount = 0, visibleCount = 0)
        )
        assertEquals(
            HistoryLogic.EmptyKind.FILTERED,
            HistoryLogic.emptyKind(totalCount = 5, visibleCount = 0)
        )
        assertEquals(
            HistoryLogic.EmptyKind.NONE,
            HistoryLogic.emptyKind(totalCount = 5, visibleCount = 2)
        )
    }
}
