package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.96: export the multi-select slice — checked ∩ visible,
 *  in the visible list's display order. */
class HistoryExportSelectedTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_700_000_000_000L

    private fun entries() = listOf(
        HistoryEntry(5L, HistoryEntry.KIND_SCAN, "https://shop.example", "QR_CODE", now, true),
        HistoryEntry(4L, HistoryEntry.KIND_CREATE, "hello world", "QR_CODE", now - day),
        HistoryEntry(3L, HistoryEntry.KIND_SCAN, "4006381333931", "EAN_13", now - 2 * day),
        HistoryEntry(2L, HistoryEntry.KIND_CREATE, "hello again", "CODE_128", now - 3 * day, true),
        HistoryEntry(1L, HistoryEntry.KIND_SCAN, "hello scan", "QR_CODE", now - 10 * day)
    )

    @Test
    fun selectedRowsAreTheCheckedSubsetInVisibleOrder() {
        val visible = entries()
        // Checked in reverse tap order; export order follows the
        // list, not the tapping.
        val rows = HistoryExport.selectedRows(visible, setOf(1L, 4L, 3L))
        assertEquals(
            listOf("hello world", "4006381333931", "hello scan"),
            rows.map { it.content }
        )
    }

    @Test
    fun selectedRowsFollowTheFilteredDisplayOrderPinnedFirst() {
        // One old entry pinned: filter output leads with it, and
        // the export slice inherits that order.
        val all = entries().map {
            if (it.id == 1L) it.copy(pinned = true) else it
        }
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        val rows = HistoryExport.selectedRows(visible, setOf(5L, 1L, 3L))
        assertEquals(
            listOf("hello scan", "https://shop.example", "4006381333931"),
            rows.map { it.content }
        )
    }

    @Test
    fun checkedIdsNoLongerVisibleAreIgnoredNotPulledBack() {
        val all = entries()
        val visible = HistoryLogic.filter(
            all,
            HistoryLogic.Mode.ALL,
            format = null,
            query = "hello",
            timeRange = HistoryLogic.TimeRange.ALL,
            nowMs = now,
            todayStartMs = now,
            sort = HistoryLogic.SortOrder.NEWEST
        )
        // Id 3 (the EAN) is checked but filtered out by the query.
        val rows = HistoryExport.rowsForScope(
            all, visible, HistoryExport.ExportScope.SELECTED, setOf(3L, 4L)
        )
        assertEquals(listOf("hello world"), rows.map { it.content })
    }

    @Test
    fun emptySelectionExportsHeadersOnly() {
        val rows = HistoryExport.rowsForScope(
            entries(), entries(), HistoryExport.ExportScope.SELECTED, emptySet()
        )
        assertTrue(rows.isEmpty())
        assertEquals("\uFEFF類型,格式,內容,時間,收藏\n", HistoryExport.textFor("csv", rows))
        assertEquals(
            "TuxunQR 歷史記錄（共 0 條）\n",
            HistoryExport.textFor("txt", rows)
        )
    }

    @Test
    fun selectedScopeTextCarriesTheSelectedCount() {
        val all = entries()
        val rows = HistoryExport.rowsForScope(
            all, all, HistoryExport.ExportScope.SELECTED, setOf(5L, 2L)
        )
        val txt = HistoryExport.textFor("txt", rows)
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 2 條）"))
        val csv = HistoryExport.textFor("csv", rows)
        assertEquals(
            HistoryExport.formatCsvRows(
                HistoryExport.rowsOf(listOf(all[0], all[3]))
            ),
            csv
        )
    }
}
