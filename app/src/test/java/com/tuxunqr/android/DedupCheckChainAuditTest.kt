package com.tuxunqr.android

import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.ScanDedupGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.77 audit of the two chains added in v1.0.75/v1.0.76:
 * the dedupe gate's full decision table (including the
 * camera/import interleavings the feature tests did not walk)
 * and the check-digit verdict's coherence across the three
 * surfaces that render it. The wiring half of the audit (call
 * sites branch on the gate before touching batch or history;
 * the result page's actions never read the verdict) is pinned
 * in the checkpoint's inspection table — this file pins every
 * part a JVM test can reach.
 */
class DedupCheckChainAuditTest {

    /** Mirrors the scan page's branch structure exactly: a hit
     *  joins the batch (and history, when auto-save is on) only
     *  when the gate says so. */
    private class FakeScanSink {
        val batch = mutableListOf<String>()
        val history = mutableListOf<String>()

        fun camera(gate: ScanDedupGate, text: String, nowMs: Long, autoSave: Boolean) {
            if (!gate.shouldRecord(text, "QR_CODE", nowMs)) return
            batch += text
            if (autoSave) history += text
        }

        fun import(gate: ScanDedupGate, text: String, nowMs: Long, autoSave: Boolean) {
            if (!gate.shouldRecordImport(text, "QR_CODE", nowMs)) return
            batch += text
            if (autoSave) history += text
        }
    }

    @Test
    fun onceModeMixedSequenceRecordsEachCodeOnceAndSkipsWriteNothing() {
        val gate = ScanDedupGate(dedupeOnce = true)
        val sink = FakeScanSink()
        sink.camera(gate, "A", 0L, autoSave = true)
        sink.import(gate, "B", 100L, autoSave = true)
        sink.camera(gate, "A", 200L, autoSave = true) // duplicate
        sink.import(gate, "A", 300L, autoSave = true) // duplicate
        sink.import(gate, "B", 400L, autoSave = true) // duplicate
        sink.camera(gate, "C", 500L, autoSave = true)
        // Batch and history hold each code exactly once, in
        // arrival order; the three duplicates are only a count.
        assertEquals(listOf("A", "B", "C"), sink.batch)
        assertEquals(listOf("A", "B", "C"), sink.history)
        assertEquals(3, gate.skippedOnceCount)
    }

    @Test
    fun onceModeWithoutAutoSaveSkipsStayOutOfTheBatchToo() {
        val gate = ScanDedupGate(dedupeOnce = true)
        val sink = FakeScanSink()
        sink.camera(gate, "A", 0L, autoSave = false)
        sink.camera(gate, "A", 10_000L, autoSave = false)
        // The batch is what finish-batch later writes to
        // history, so a skip here means history never sees it.
        assertEquals(listOf("A"), sink.batch)
        assertTrue(sink.history.isEmpty())
        assertEquals(1, gate.skippedOnceCount)
    }

    @Test
    fun windowModeImportAfterCameraStillLands() {
        // Decision-table row: switch off + import — the import
        // always lands even inside the window a camera hit of
        // the same code just opened (historical behaviour).
        val gate = ScanDedupGate(dedupeOnce = false)
        val sink = FakeScanSink()
        sink.camera(gate, "A", 0L, autoSave = true)
        sink.import(gate, "A", 100L, autoSave = true)
        assertEquals(listOf("A", "A"), sink.batch)
        assertEquals(0, gate.skippedOnceCount)
    }

    @Test
    fun resetMidSequenceReopensEveryCode() {
        val gate = ScanDedupGate(dedupeOnce = true)
        val sink = FakeScanSink()
        sink.camera(gate, "A", 0L, autoSave = true)
        sink.camera(gate, "A", 1_000L, autoSave = true)
        gate.reset() // finish / discard / continuous off
        sink.camera(gate, "A", 2_000L, autoSave = true)
        assertEquals(listOf("A", "A"), sink.batch)
        assertEquals(0, gate.skippedOnceCount)
    }

    // ---------- check-digit chain ----------

    private data class CheckCase(
        val format: String?,
        val content: String,
        val card: String?,
        val warning: String?
    )

    @Test
    fun threeSurfacesAgreeOnEveryVerdict() {
        val cases = listOf(
            CheckCase("EAN_13", "9780201379624", "已核對", null),
            CheckCase("EAN_13", "9780201379625", "對不上，可能是誤讀（正確應為 4）", "校驗位對不上"),
            CheckCase("UPC_A", "036000291452", "已核對", null),
            CheckCase("UPC_A", "036000291450", "對不上，可能是誤讀（正確應為 2）", "校驗位對不上"),
            CheckCase("EAN_8", "96385074", "已核對", null),
            CheckCase("EAN_8", "96385071", "對不上，可能是誤讀（正確應為 4）", "校驗位對不上"),
            CheckCase("QR_CODE", "9780201379624", null, null),
            CheckCase("UPC_E", "01234565", null, null),
            CheckCase("CODE_128", "036000291452", null, null)
        )
        for (case in cases) {
            assertEquals(
                "cardValue ${case.format}/${case.content}", case.card,
                Gs1CheckDigit.cardValue(case.format, case.content)
            )
            assertEquals(
                "historyWarning ${case.format}/${case.content}", case.warning,
                Gs1CheckDigit.historyWarning(case.format, case.content)
            )
        }
    }

    @Test
    fun restrictedRangeCodeShowsOnlyTheCheckRow() {
        // 020–029 are restricted-circulation (in-store) numbers:
        // no registration place and no special kind, but the
        // check digit still applies — the result page's card
        // must be able to appear carrying only the check row.
        assertNull(Gs1Prefix.registrationPlace("EAN_13", "0201234567899"))
        assertNull(Gs1Prefix.specialKind("EAN_13", "0201234567899"))
        assertEquals(
            "已核對",
            Gs1CheckDigit.cardValue("EAN_13", "0201234567899")
        )
    }

    @Test
    fun checkDigitNeverDisturbsTheGs1Suffix() {
        // The history GS1 suffix depends on the prefix only:
        // a valid and an invalid twin render the same suffix,
        // the check warning rides separately.
        assertEquals(
            Gs1Prefix.historySuffix("EAN_13", "9780201379624"),
            Gs1Prefix.historySuffix("EAN_13", "9780201379625")
        )
        assertEquals(
            "圖書（ISBN）",
            Gs1Prefix.historySuffix("EAN_13", "9780201379625")
        )
    }
}
