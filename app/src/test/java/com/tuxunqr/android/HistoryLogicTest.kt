package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryLogicTest {

    private fun entry(
        id: Long,
        kind: String = HistoryEntry.KIND_SCAN,
        content: String = "item-$id",
        format: String? = "QR_CODE",
        timestamp: Long = 0L,
        favorite: Boolean = false
    ) = HistoryEntry(id, kind, content, format, timestamp, favorite)

    @Test
    fun statsCountsRealNumbers() {
        val todayStart = 1_000L
        val entries = listOf(
            entry(1, timestamp = 500L),
            entry(2, timestamp = 1_500L, favorite = true),
            entry(3, timestamp = 2_000L, favorite = true),
            entry(4, timestamp = 999L)
        )
        val stats = HistoryLogic.stats(entries, todayStart)
        assertEquals(4, stats.total)
        assertEquals(2, stats.favorites)
        assertEquals(2, stats.today)
    }

    @Test
    fun statsEmptyHistory() {
        val stats = HistoryLogic.stats(emptyList(), 0L)
        assertEquals(0, stats.total)
        assertEquals(0, stats.favorites)
        assertEquals(0, stats.today)
    }

    @Test
    fun distinctFormatsNewestFirstDedupedSkipsNull() {
        val entries = listOf(
            entry(1, format = "EAN_13"),
            entry(2, format = "QR_CODE"),
            entry(3, format = "EAN_13"),
            entry(4, format = null),
            entry(5, format = "DATA_MATRIX")
        )
        assertEquals(
            listOf("EAN_13", "QR_CODE", "DATA_MATRIX"),
            HistoryLogic.distinctFormats(entries)
        )
    }

    @Test
    fun filterStacksModeFormatAndQuery() {
        val entries = listOf(
            entry(1, content = "Hello World", format = "QR_CODE"),
            entry(2, kind = HistoryEntry.KIND_CREATE, content = "hello again", format = "QR_CODE"),
            entry(3, content = "hello barcode", format = "EAN_13"),
            entry(4, content = "other", format = "QR_CODE", favorite = true)
        )
        assertEquals(
            listOf(1L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.SCANS, "QR_CODE", "hello"
            ).map { it.id }
        )
        assertEquals(
            listOf(4L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.FAVORITES, null, ""
            ).map { it.id }
        )
        assertEquals(
            listOf(3L),
            HistoryLogic.filter(
                entries, HistoryLogic.Mode.ALL, "EAN_13", ""
            ).map { it.id }
        )
        assertEquals(
            4,
            HistoryLogic.filter(entries, HistoryLogic.Mode.ALL, null, "").size
        )
    }
}
