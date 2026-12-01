package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFormatDistributionTest {

    private fun entry(id: Long, format: String?) = HistoryEntry(
        id = id,
        kind = HistoryEntry.KIND_SCAN,
        content = "item-$id",
        format = format,
        timestamp = id
    )

    @Test
    fun countsEveryEntryExactlyOnce() {
        val entries = listOf(
            entry(1, "QR_CODE"),
            entry(2, "EAN_13"),
            entry(3, "QR_CODE"),
            entry(4, null),
            entry(5, "EAN_13"),
            entry(6, "DATA_MATRIX"),
            entry(7, "QR_CODE")
        )
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals(entries.size, dist.sumOf { it.count })
        val byFormat = dist.associate { it.format to it.count }
        // The null-format entry joins the QR bucket: 3 + 1.
        assertEquals(4, byFormat["QR_CODE"])
        assertEquals(2, byFormat["EAN_13"])
        assertEquals(1, byFormat["DATA_MATRIX"])
    }

    @Test
    fun nullAndBlankFormatsJoinTheQrBucket() {
        val dist = HistoryLogic.formatDistribution(
            listOf(entry(1, null), entry(2, ""), entry(3, "  "))
        )
        assertEquals(1, dist.size)
        assertEquals("QR_CODE", dist[0].format)
        assertEquals(3, dist[0].count)
        assertEquals("QR 碼", dist[0].displayName)
    }

    @Test
    fun sortedByCountDescendingTiesKeepFirstAppearance() {
        val entries = listOf(
            entry(1, "EAN_13"),
            entry(2, "QR_CODE"),
            entry(3, "CODE_128"),
            entry(4, "QR_CODE"),
            entry(5, "EAN_13"),
            entry(6, "QR_CODE"),
            entry(7, "CODE_128")
        )
        val dist = HistoryLogic.formatDistribution(entries)
        // QR 3 first; EAN_13 and CODE_128 tie at 2 — EAN_13 was
        // seen first in the (newest-first) list, so it stays ahead.
        assertEquals(
            listOf("QR_CODE", "EAN_13", "CODE_128"),
            dist.map { it.format }
        )
        assertEquals(listOf(3, 2, 2), dist.map { it.count })
        assertEquals(
            listOf("QR 碼", "EAN-13", "Code 128"),
            dist.map { it.displayName }
        )
    }

    @Test
    fun emptyHistoryHasNoDistribution() {
        assertTrue(HistoryLogic.formatDistribution(emptyList()).isEmpty())
    }

    @Test
    fun distributionFractionBoundaries() {
        assertEquals(0f, HistoryLogic.distributionFraction(0, 5), 0.0001f)
        assertEquals(0f, HistoryLogic.distributionFraction(3, 0), 0.0001f)
        assertEquals(0.5f, HistoryLogic.distributionFraction(2, 4), 0.0001f)
        assertEquals(1f, HistoryLogic.distributionFraction(9, 4), 0.0001f)
    }
}
