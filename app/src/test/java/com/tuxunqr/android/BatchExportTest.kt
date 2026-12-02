package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.qr.BatchStatsLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.27: continuous-scan batch stats + batch export sharing. */
class BatchExportTest {

    // ---------- Batch format stats ----------

    @Test
    fun countsSortByFrequencyThenFirstAppearance() {
        val counts = BatchStatsLogic.counts(
            listOf("EAN_13", "QR_CODE", "QR_CODE", "EAN_13", "QR_CODE", "CODE_128")
        )
        // QR 3 first, EAN 2 second, Code128 1 last; display names.
        assertEquals(listOf("QR 碼" to 3, "EAN-13" to 2, "Code 128" to 1), counts)
    }

    @Test
    fun countsKeepFirstAppearanceOrderOnTies() {
        val counts = BatchStatsLogic.counts(listOf("CODE_128", "QR_CODE"))
        assertEquals(listOf("Code 128" to 1, "QR 碼" to 1), counts)
    }

    @Test
    fun summaryTextJoinsCountsAndIsEmptyForEmptyBatch() {
        assertEquals("", BatchStatsLogic.summaryText(emptyList()))
        assertEquals(
            "QR 碼×2 · EAN-13×1",
            BatchStatsLogic.summaryText(listOf("QR_CODE", "EAN_13", "QR_CODE"))
        )
    }

    // ---------- Batch export shares the history formatting ----------

    private fun batchRows() = listOf(
        HistoryExport.ExportRow(
            HistoryEntry.KIND_SCAN, "QR_CODE", "https://a.com", 1_700_000_000_000L
        ),
        HistoryExport.ExportRow(
            HistoryEntry.KIND_SCAN, "EAN_13", "4006381333931", 1_700_000_060_000L
        )
    )

    @Test
    fun batchCsvMatchesHistoryCsvForSameRows() {
        val entries = listOf(
            HistoryEntry(2L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", 1_700_000_000_000L),
            HistoryEntry(1L, HistoryEntry.KIND_SCAN, "4006381333931", "EAN_13", 1_700_000_060_000L)
        )
        assertEquals(
            HistoryExport.formatCsv(entries),
            HistoryExport.formatCsvRows(batchRows())
        )
        val csv = HistoryExport.formatCsvRows(batchRows())
        assertTrue(csv.startsWith("\uFEFF類型,格式,內容,時間,收藏"))
        assertTrue(csv.contains("\"掃描\""))
        assertTrue(csv.contains("\"EAN-13\""))
    }

    @Test
    fun batchTxtUsesBatchHeaderAndSameBlocks() {
        val txt = HistoryExport.formatTxtRows(batchRows(), "TuxunQR 連續掃描本批（共 2 條）")
        assertTrue(txt.startsWith("TuxunQR 連續掃描本批（共 2 條）"))
        assertTrue(txt.contains("類型：掃描 · QR 碼 · "))
        assertTrue(txt.contains("4006381333931"))
    }

    @Test
    fun batchFileNameShape() {
        val name = HistoryExport.batchFileName(1_700_000_000_000L, "txt")
        assertTrue(name.startsWith("tuxunqr-batch-"))
        assertTrue(name.endsWith(".txt"))
    }
}
