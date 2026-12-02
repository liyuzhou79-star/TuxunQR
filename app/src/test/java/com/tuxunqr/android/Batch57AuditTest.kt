package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.ScanInfoLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.175: audit of the batch-57 chain — the GS1 DataBar
 * trio (v1.0.173) across the history meta surfaces, and the
 * engine fault guard (v1.0.174) left standing. The display
 * names come from the single FormatNames source every
 * surface shares (grep-verified in the checkpoint: freeze
 * markers, result badge, history rows, recent strip, search,
 * statistics, batch stats, result cards and exports all call
 * FormatNames.displayName); this test pins the pure-logic
 * invariants of the surfaces that are JVM-reachable.
 */
class Batch57AuditTest {

    private fun entry(id: Long, format: String, content: String) =
        HistoryEntry(
            id = id,
            kind = HistoryEntry.KIND_SCAN,
            content = content,
            format = format,
            timestamp = id * 1000
        )

    private val trioEntries = listOf(
        entry(1, "DATA_BAR", "09521101530001"),
        entry(2, "DATA_BAR", "09521101530002"),
        entry(3, "DATA_BAR_EXPANDED", "010952110153000117260131"),
        entry(4, "DATA_BAR_LIMITED", "09521101530003"),
        entry(5, "QR_CODE", "https://example.com")
    )

    @Test
    fun trioInStatisticsWithSingleSourceNames() {
        val dist = HistoryLogic.formatDistribution(trioEntries)
        assertEquals(trioEntries.size, dist.sumOf { it.count })
        assertEquals(2, dist.first { it.format == "DATA_BAR" }.count)
        assertEquals(
            "GS1 DataBar",
            dist.first { it.format == "DATA_BAR" }.displayName
        )
        assertEquals(
            "GS1 DataBar 擴展",
            dist.first { it.format == "DATA_BAR_EXPANDED" }.displayName
        )
        assertEquals(
            "GS1 DataBar 有限",
            dist.first { it.format == "DATA_BAR_LIMITED" }.displayName
        )
        assertTrue(
            HistoryLogic.distinctFormats(trioEntries).containsAll(
                listOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED")
            )
        )
    }

    @Test
    fun trioInExportsRawAndDisplay() {
        // Export documents carry the display name (the format
        // column has always been FormatNames output — for ITF
        // raw and display coincide, for the trio they differ,
        // which is exactly what this pins).
        val csv = HistoryExport.formatCsv(trioEntries)
        assertTrue(csv.contains("GS1 DataBar"))
        assertTrue(csv.contains("GS1 DataBar 擴展"))
        assertTrue(csv.contains("GS1 DataBar 有限"))
        val txt = HistoryExport.formatTxt(trioEntries)
        assertTrue(txt.contains("GS1 DataBar"))
        assertTrue(txt.contains("GS1 DataBar 擴展"))
        assertTrue(txt.contains("GS1 DataBar 有限"))
        // Serialisation, by contrast, keeps the raw format
        // strings untouched.
        val back = HistoryEntry.listFromJson(
            HistoryEntry.listToJson(trioEntries)
        )
        assertEquals(
            trioEntries.map { it.format }, back.map { it.format }
        )
    }

    @Test
    fun gs1RetailLinesStaySilentForDataBar() {
        // Registration place and check-digit verdicts belong
        // to the EAN/UPC family only (the v1.0.172 overlap
        // discipline): a DataBar GTIN must not grow those
        // lines, and no scan-info lines appear without
        // metadata.
        for (format in listOf(
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
        )) {
            assertNull(Gs1CheckDigit.verdict(format, "09521101530001"))
            assertNull(Gs1CheckDigit.cardValue(format, "09521101530001"))
            assertNull(Gs1Prefix.registrationPlace(format, "09521101530001"))
            assertNull(Gs1Prefix.specialKind(format, "09521101530001"))
            assertTrue(
                ScanInfoLogic.displayLines(format, emptyMap()).isEmpty()
            )
        }
    }
}
