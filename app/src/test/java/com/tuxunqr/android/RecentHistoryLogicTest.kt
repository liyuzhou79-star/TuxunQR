package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.RecentHistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** v1.0.39: the scan page's most-recent-entry strip summary. */
class RecentHistoryLogicTest {

    private fun entry(
        kind: String = HistoryEntry.KIND_SCAN,
        content: String = "https://example.com",
        format: String? = "QR_CODE"
    ) = HistoryEntry(
        id = 1, kind = kind, content = content, format = format, timestamp = 1000
    )

    @Test
    fun noHistoryNoStrip() {
        assertNull(RecentHistoryLogic.summaryFor(null, "12-01 14:32"))
    }

    @Test
    fun scanSummaryMetaLine() {
        val summary = RecentHistoryLogic.summaryFor(entry(), "12-01 14:32")!!
        assertEquals(HistoryEntry.KIND_SCAN, summary.kind)
        assertEquals("https://example.com", summary.contentPreview)
        assertEquals("掃描 · QR 碼 · 12-01 14:32", summary.metaLine)
    }

    @Test
    fun createSummaryUsesCreateLabelAndFormatName() {
        val summary = RecentHistoryLogic.summaryFor(
            entry(kind = HistoryEntry.KIND_CREATE, format = "EAN_13"),
            "12-01 09:05"
        )!!
        assertEquals("製作 · EAN-13 · 12-01 09:05", summary.metaLine)
    }

    @Test
    fun missingFormatLeavesNoEmptySegment() {
        val summary = RecentHistoryLogic.summaryFor(
            entry(format = null), "12-01 14:32"
        )!!
        assertEquals("掃描 · 12-01 14:32", summary.metaLine)
    }

    @Test
    fun newlinesAreFlattenedInPreview() {
        assertEquals(
            "第一行 第二行",
            RecentHistoryLogic.contentPreview("第一行\n第二行\r\n")
        )
        assertEquals(
            "a b c",
            RecentHistoryLogic.contentPreview("a\nb\tc")
        )
    }

    @Test
    fun previewTruncatesAtBoundary() {
        val exact = "x".repeat(RecentHistoryLogic.MAX_PREVIEW_CHARS)
        assertEquals(exact, RecentHistoryLogic.contentPreview(exact))
        val over = "x".repeat(RecentHistoryLogic.MAX_PREVIEW_CHARS + 1)
        assertEquals(
            exact + "…",
            RecentHistoryLogic.contentPreview(over)
        )
    }
}
