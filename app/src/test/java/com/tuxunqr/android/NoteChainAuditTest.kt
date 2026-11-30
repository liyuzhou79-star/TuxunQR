package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryChartLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.UsageSummaryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.53 audit: a note is metadata about an entry, never an
 * input to anything else. These tests pin that the numbers
 * (stats / weekly chart / usage summary), the non-search filter
 * dimensions, the favourite toggles and the backup merge all
 * behave exactly the same whether entries carry notes or not.
 */
class NoteChainAuditTest {

    private val dayMs = 24L * 60 * 60 * 1000
    private val base = 1_700_000_000_000L

    private fun plain(): List<HistoryEntry> = listOf(
        HistoryEntry(5L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", base),
        HistoryEntry(4L, HistoryEntry.KIND_CREATE, "hello", "QR_CODE", base - dayMs, favorite = true),
        HistoryEntry(3L, HistoryEntry.KIND_SCAN, "6901234567892", "EAN_13", base - 2 * dayMs),
        HistoryEntry(2L, HistoryEntry.KIND_SCAN, "world", null, base - 3 * dayMs, favorite = true),
        HistoryEntry(1L, HistoryEntry.KIND_CREATE, "WIFI:T:nopass;S:Cafe;;", "QR_CODE", base - 4 * dayMs)
    )

    private fun noted(): List<HistoryEntry> = plain().mapIndexed { index, entry ->
        entry.copy(note = "備註 $index 號")
    }

    @Test
    fun statsIgnoreNotes() {
        val todayStart = base - dayMs
        assertEquals(
            HistoryLogic.stats(plain(), todayStart),
            HistoryLogic.stats(noted(), todayStart)
        )
    }

    @Test
    fun weeklyChartIgnoresNotes() {
        val dayStarts = (6 downTo 0).map { base - it * dayMs }
        assertEquals(
            HistoryChartLogic.dailySeries(plain(), dayStarts),
            HistoryChartLogic.dailySeries(noted(), dayStarts)
        )
    }

    @Test
    fun usageSummaryIgnoresNotes() {
        val epochDayOf = { ms: Long -> ms / dayMs }
        assertEquals(
            UsageSummaryLogic.summarize(plain(), base / dayMs, epochDayOf),
            UsageSummaryLogic.summarize(noted(), base / dayMs, epochDayOf)
        )
    }

    @Test
    fun nonSearchFilterDimensionsIgnoreNotes() {
        val modes = HistoryLogic.Mode.entries
        val sorts = HistoryLogic.SortOrder.entries
        for (mode in modes) {
            for (sort in sorts) {
                val a = HistoryLogic.filter(
                    plain(), mode, null, "",
                    HistoryLogic.TimeRange.ALL, base, base - dayMs, sort
                ).map { it.id }
                val b = HistoryLogic.filter(
                    noted(), mode, null, "",
                    HistoryLogic.TimeRange.ALL, base, base - dayMs, sort
                ).map { it.id }
                assertEquals("mode=$mode sort=$sort", a, b)
            }
        }
        // Format and time dimensions too.
        val a = HistoryLogic.filter(
            plain(), HistoryLogic.Mode.ALL, "EAN_13", "",
            HistoryLogic.TimeRange.LAST_7_DAYS, base, base - dayMs,
            HistoryLogic.SortOrder.NEWEST
        ).map { it.id }
        val b = HistoryLogic.filter(
            noted(), HistoryLogic.Mode.ALL, "EAN_13", "",
            HistoryLogic.TimeRange.LAST_7_DAYS, base, base - dayMs,
            HistoryLogic.SortOrder.NEWEST
        ).map { it.id }
        assertEquals(a, b)
    }

    @Test
    fun favoriteToggleCopyPreservesNote() {
        val entry = plain()[0].copy(note = "不要刪這條")
        val toggled = entry.copy(favorite = !entry.favorite)
        assertEquals("不要刪這條", toggled.note)
        assertEquals(entry.content, toggled.content)
    }

    @Test
    fun mergeKeepsExistingNoteAndImportsNewOnes() {
        val existing = listOf(
            HistoryEntry(1L, HistoryEntry.KIND_SCAN, "same", "QR_CODE", 1000L, note = "本機這條的備註")
        )
        val imported = listOf(
            // Same dedupe key (kind+timestamp+content): the
            // existing entry wins wholesale, note included.
            HistoryEntry(9L, HistoryEntry.KIND_SCAN, "same", "QR_CODE", 1000L, note = "備份裡的備註"),
            // A genuinely new entry arrives with its note.
            HistoryEntry(8L, HistoryEntry.KIND_SCAN, "fresh", "QR_CODE", 2000L, note = "新條目的備註")
        )
        val merged = HistoryBackup.merge(existing, imported)
        assertEquals(2, merged.size)
        val kept = merged.first { it.content == "same" }
        assertEquals("本機這條的備註", kept.note)
        val fresh = merged.first { it.content == "fresh" }
        assertEquals("新條目的備註", fresh.note)
        assertTrue(merged.zipWithNext().all { (a, b) -> a.timestamp >= b.timestamp })
    }
}
