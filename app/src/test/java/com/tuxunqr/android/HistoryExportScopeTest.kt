package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.45: history export scope — all vs the current filter result. */
class HistoryExportScopeTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_700_000_000_000L

    // Store order: newest first, mixed kinds / formats / favourites.
    private fun entries() = listOf(
        HistoryEntry(5L, HistoryEntry.KIND_SCAN, "https://shop.example", "QR_CODE", now, true),
        HistoryEntry(4L, HistoryEntry.KIND_CREATE, "hello world", "QR_CODE", now - day),
        HistoryEntry(3L, HistoryEntry.KIND_SCAN, "4006381333931", "EAN_13", now - 2 * day),
        HistoryEntry(2L, HistoryEntry.KIND_CREATE, "hello again", "CODE_128", now - 3 * day, true),
        HistoryEntry(1L, HistoryEntry.KIND_SCAN, "hello scan", "QR_CODE", now - 10 * day)
    )

    @Test
    fun allScopeKeepsStoreOrderAndMatchesLegacyOutput() {
        val all = entries()
        val rows = HistoryExport.rowsForScope(all, emptyList(), HistoryExport.ExportScope.ALL)
        assertEquals(all.map { it.content }, rows.map { it.content })
        // The ALL path is byte-identical to the pre-scope export.
        assertEquals(
            HistoryExport.formatCsv(all),
            HistoryExport.textFor("csv", rows)
        )
        assertEquals(
            HistoryExport.formatTxt(all),
            HistoryExport.textFor("txt", rows)
        )
    }

    @Test
    fun filteredScopeMatchesFilterOutputEntryForEntry() {
        val all = entries()
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "hello",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.OLDEST
        )
        val rows = HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.FILTERED)
        // Same set, same order as the list on screen (sort included).
        assertEquals(visible.map { it.content }, rows.map { it.content })
        assertEquals(
            listOf("hello scan", "hello again", "hello world"),
            rows.map { it.content }
        )
        // Favourite flags ride along into the rows.
        assertEquals(visible.map { it.favorite }, rows.map { it.favorite })
    }

    @Test
    fun filteredScopeRespectsModeAndFormatDimensions() {
        val all = entries()
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.FAVORITES,
            format = "QR_CODE",
            query = "",
            timeRange = HistoryLogic.TimeRange.LAST_7_DAYS,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        val rows = HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.FILTERED)
        assertEquals(listOf("https://shop.example"), rows.map { it.content })
    }

    @Test
    fun emptyFilteredSetExportsHeadersOnly() {
        val rows = HistoryExport.rowsForScope(
            entries(), emptyList(), HistoryExport.ExportScope.FILTERED
        )
        assertTrue(rows.isEmpty())
        assertEquals("\uFEFF類型,格式,內容,時間,收藏\n", HistoryExport.textFor("csv", rows))
        assertEquals(
            "TuxunQR 歷史記錄（共 0 條）\n",
            HistoryExport.textFor("txt", rows)
        )
    }

    @Test
    fun txtHeaderCountFollowsTheChosenScope() {
        val all = entries()
        val visible = all.take(2)
        val filteredTxt = HistoryExport.textFor(
            "txt",
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.FILTERED)
        )
        assertTrue(filteredTxt.startsWith("TuxunQR 歷史記錄（共 2 條）"))
        val allTxt = HistoryExport.textFor(
            "txt",
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.ALL)
        )
        assertTrue(allTxt.startsWith("TuxunQR 歷史記錄（共 5 條）"))
    }
}
