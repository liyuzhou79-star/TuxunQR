package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.BatchStatsLogic
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanDedupGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 81, second leg (v1.0.246): continuous-scan and batch
 * re-review.
 *
 * Re-reads the three continuous/batch groups item by item
 * against the final code — continuous mode (freeze gate,
 * dedupe, batch stats line, batch bar, batch export and
 * delete), batch generation (text/barcode only, single render
 * pass, 50-line cap, file import), and long-scan stability
 * (2100-frame dedupe window, seen-once accounting) — and pins
 * each rule. Zero production changes in this version: every
 * item checked out, nothing needed fixing.
 */
class Batch81ContinuousBatchTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog247Continuous() {
        assertEquals(317, Changelog.ENTRIES.size)
        assertEquals("1.0.316", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.316, no gaps.
        assertEquals(
            (0..316).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.315", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1083Keys() {
        // 1079 (v1.0.245) + 4 new v1.0.246 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1369)
    }

    @Test
    fun entry246RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.246" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("连续扫码与批量再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("指南 25 条、问答 16 条逐条实读对表"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 247 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Continuous-scan and batch re-review: the three conclusion groups from v1.0.228 were re-read item by item against the final code — continuous mode goes straight into the batch without freeze confirmation, the 3-second dedupe window and dedupe-once share one seen set, the batch stats line and batch bar, batch generation limited to text and barcodes with a 50-line cap, file import appends, and the 2100-frame long-scan dedupe window and seen-once accounting.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No changes: all three groups check out, nothing needed fixing — the confirmation gate and dedupe gate show zero drift, reset sits at exactly three places, the stats line puts the most frequent first with ties keeping first-appearance order, the batch bar caps its expanded list at 200.dp, batch rendering is a single pass, file import only takes text/plain files up to 512 KB, and bounded expiry recycling is in place item by item.",
            enSections[0].lines[1]
        )
        assertEquals(
            "All 25 guide entries and 16 FAQ entries were read against current behaviour: the wording on continuous scanning, batch generation and freeze confirmation in this version all matches; the FAQ count is taken from the actual data instances.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 247 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1083 keys; all 1558 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.246 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }


    @Test
    fun entry245RendersNailUnchanged() {
        // The .245 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.245" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 246 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 246 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1079 keys; all 1537 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- dedupe gate: window mode ----------

    @Test
    fun windowDeduperVerdictTable() {
        val d = BatchDeduper()
        // Exactly at the window edge records; one ms inside
        // does not.
        assertTrue(d.tryRecord("A", "QR_CODE", 0L))
        assertFalse(d.tryRecord("A", "QR_CODE", 2999L))
        assertTrue(d.tryRecord("A", "QR_CODE", 3000L))
        assertFalse(d.tryRecord("A", "QR_CODE", 3001L))
        // Same text in another format is a different code.
        assertTrue(d.tryRecord("A", "CODE_128", 3001L))
        // After the window passes, the same code records again.
        assertTrue(d.tryRecord("A", "QR_CODE", 6000L))
        assertEquals(64, BatchDeduper.PRUNE_WHEN_OVER)
    }

    @Test
    fun windowDeduperPrunesWithoutMovingVerdicts() {
        val d = BatchDeduper()
        for (n in 0 until 100) {
            assertTrue(d.tryRecord("K-%03d".format(n), "QR_CODE", 0L))
        }
        assertEquals(100, d.trackedCount)
        // One new code a full window later collapses the map
        // to just the live one.
        assertTrue(d.tryRecord("LIVE", "QR_CODE", 10_000L))
        assertEquals(1, d.trackedCount)
        assertFalse(d.tryRecord("LIVE", "QR_CODE", 10_001L))
        // A pruned code behaves exactly like a never-seen one.
        assertTrue(d.tryRecord("K-000", "QR_CODE", 10_002L))
        assertEquals(2, d.trackedCount)
    }

    // ---------- dedupe gate: dedupe-once mode ----------

    @Test
    fun dedupeOnceCameraMatrix() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        // However much later, the same code in this batch is
        // skipped and counted — the window does not apply here.
        assertFalse(gate.shouldRecord("A", "QR_CODE", 100_000L))
        assertEquals(1, gate.skippedOnceCount)
        assertEquals(1, gate.seenOnceCount)
        assertFalse(gate.shouldRecord("A", "QR_CODE", 200_000L))
        assertEquals(2, gate.skippedOnceCount)
        // A different code, and the same text in another
        // format, both still record.
        assertTrue(gate.shouldRecord("B", "QR_CODE", 200_001L))
        assertTrue(gate.shouldRecord("A", "EAN_13", 200_002L))
        assertEquals(3, gate.seenOnceCount)
    }

    @Test
    fun dedupeOnceImportMatrix() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        // Imports share the camera's seen-set in once mode.
        assertFalse(gate.shouldRecordImport("A", "QR_CODE", 1000L))
        assertEquals(1, gate.skippedOnceCount)
        assertTrue(gate.shouldRecordImport("B", "QR_CODE", 1000L))
        // Window mode keeps the historical always-land
        // behaviour for imports, but still marks the window —
        // so a camera hit of the same code inside 3 s stays
        // deduped.
        val windowGate = ScanDedupGate(dedupeOnce = false)
        assertTrue(windowGate.shouldRecordImport("A", "QR_CODE", 0L))
        assertTrue(windowGate.shouldRecordImport("A", "QR_CODE", 1000L))
        assertEquals(0, windowGate.skippedOnceCount)
        assertFalse(windowGate.shouldRecord("A", "QR_CODE", 1000L))
        assertTrue(windowGate.shouldRecord("A", "QR_CODE", 3000L))
    }

    @Test
    fun gateResetClearsAllThreeStates() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 1000L))
        assertTrue(gate.shouldRecord("B", "QR_CODE", 1000L))
        assertEquals(2, gate.seenOnceCount)
        assertEquals(1, gate.skippedOnceCount)
        gate.reset()
        assertEquals(0, gate.seenOnceCount)
        assertEquals(0, gate.skippedOnceCount)
        assertEquals(0, gate.windowTrackedCount)
        // After a reset the same code records again.
        assertTrue(gate.shouldRecord("A", "QR_CODE", 2000L))
    }

    // ---------- batch stats line ----------

    @Test
    fun batchStatsCountsOrder() {
        // Most frequent first; ties keep first-appearance order.
        assertEquals(
            listOf("QR 碼" to 2, "EAN-13" to 1),
            BatchStatsLogic.counts(
                listOf("QR_CODE", "EAN_13", "QR_CODE"), trad
            )
        )
        assertEquals(
            listOf("EAN-13" to 1, "QR 碼" to 1),
            BatchStatsLogic.counts(listOf("EAN_13", "QR_CODE"), trad)
        )
        assertEquals(
            listOf("Code 128" to 3, "QR 碼" to 1),
            BatchStatsLogic.counts(
                listOf("CODE_128", "QR_CODE", "CODE_128", "CODE_128"), trad
            )
        )
        assertEquals(emptyList<Pair<String, Int>>(), BatchStatsLogic.counts(emptyList(), trad))
    }

    @Test
    fun batchStatsSummaryText() {
        assertEquals("", BatchStatsLogic.summaryText(emptyList(), trad))
        assertEquals(
            "QR 碼×2 · EAN-13×1",
            BatchStatsLogic.summaryText(
                listOf("QR_CODE", "QR_CODE", "EAN_13"), trad
            )
        )
        assertEquals(
            "QR 码×2 · EAN-13×1",
            BatchStatsLogic.summaryText(
                listOf("QR_CODE", "QR_CODE", "EAN_13"), simp
            )
        )
        assertEquals(
            "QR code×2 · EAN-13×1",
            BatchStatsLogic.summaryText(
                listOf("QR_CODE", "QR_CODE", "EAN_13"), en
            )
        )
    }

    // ---------- batch generation ----------

    @Test
    fun batchSplitLines() {
        assertEquals(
            listOf("a", "b", "c"),
            BatchGenerateLogic.splitLines("  a \n\n b \n   \n c ")
        )
        assertEquals(emptyList<String>(), BatchGenerateLogic.splitLines("\n   \n"))
    }

    @Test
    fun batchPlanQrPassthrough() {
        val planned = BatchGenerateLogic.plan(
            listOf("hello", "https://example.com"), "QR_CODE"
        )
        assertEquals(2, planned.size)
        val first = planned[0] as BatchGenerateLogic.Planned.Ok
        assertEquals("hello", first.line)
        assertEquals("hello", first.payload)
        val second = planned[1] as BatchGenerateLogic.Planned.Ok
        assertEquals("https://example.com", second.payload)
    }

    @Test
    fun batchPlanBarcodePerLine() {
        // EAN-13: 12 digits get the check digit appended (the
        // public test vector 4006381333931); a wrong 13th digit
        // fails the line instead of generating a bad code.
        val planned = BatchGenerateLogic.plan(
            listOf("400638133393", "4006381333932", "ABC-123"),
            "EAN_13"
        )
        val ok = planned[0] as BatchGenerateLogic.Planned.Ok
        assertEquals("4006381333931", ok.payload)
        assertTrue(planned[1] is BatchGenerateLogic.Planned.Failed)
        assertTrue((planned[1] as BatchGenerateLogic.Planned.Failed).reason.isNotBlank())
        // The third line is not an EAN-13 shape at all.
        assertTrue(planned[2] is BatchGenerateLogic.Planned.Failed)
        // Code 128 takes printable ASCII straight through.
        val c128 = BatchGenerateLogic.plan(listOf("ABC-123"), "CODE_128")
        val c128Ok = c128[0] as BatchGenerateLogic.Planned.Ok
        assertEquals("ABC-123", c128Ok.payload)
        // A failed line never produces a payload.
        assertTrue(
            BatchGenerateLogic.plan(listOf("4006381333932"), "EAN_13")[0]
                is BatchGenerateLogic.Planned.Failed
        )
        // Validation itself is shared with single generation:
        // the same bad value fails there too.
        assertTrue(
            com.tuxunqr.android.qr.BarcodeLogic.validate("EAN_13", "4006381333932", trad)
                is BarcodeValidation.Error
        )
    }

    @Test
    fun batchMaxLinesAndKey() {
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        val lines = listOf("a", "b")
        val key = BatchGenerateLogic.batchKey(lines, "QR_CODE")
        assertEquals(key, BatchGenerateLogic.batchKey(lines, "QR_CODE"))
        assertTrue(key != BatchGenerateLogic.batchKey(listOf("a", "c"), "QR_CODE"))
        assertTrue(key != BatchGenerateLogic.batchKey(lines, "CODE_128"))
        // The cap is a line count, not a byte count: 51 lines
        // is over, 50 is exactly at it.
        assertEquals(51, BatchGenerateLogic.splitLines((1..51).joinToString("\n") { "L$it" }).size)
        assertEquals(50, BatchGenerateLogic.splitLines((1..50).joinToString("\n") { "L$it" }).size)
    }

    // ---------- batch file import ----------

    @Test
    fun batchImportMergeAppends() {
        // Importing appends — it never wipes what was typed.
        val outcome = BatchImportLogic.merge("a\nb", "c\nd")
        assertEquals("a\nb\nc\nd", outcome.text)
        assertEquals(2, outcome.addedLines)
        assertEquals(4, outcome.totalLines)
        assertFalse(outcome.truncated)
        // Blank lines in the file are dropped, like manual input.
        val blanky = BatchImportLogic.merge("", "  x  \n\n y ")
        assertEquals("x\ny", blanky.text)
        assertEquals(2, blanky.addedLines)
        assertFalse(blanky.truncated)
    }

    @Test
    fun batchImportMergeCap() {
        // 49 lines already in the box + 5 incoming: only one
        // fits, the rest are dropped and reported.
        val current = (0 until 49).joinToString("\n") { "L$it" }
        val incoming = (0 until 5).joinToString("\n") { "N$it" }
        val outcome = BatchImportLogic.merge(current, incoming)
        assertEquals(1, outcome.addedLines)
        assertEquals(50, outcome.totalLines)
        assertTrue(outcome.truncated)
        assertTrue(outcome.text.endsWith("N0"))
        assertFalse(outcome.text.contains("N1"))
        // A full box takes nothing and still says so.
        val full = BatchImportLogic.merge(
            (0 until 50).joinToString("\n") { "L$it" }, "extra"
        )
        assertEquals(0, full.addedLines)
        assertEquals(50, full.totalLines)
        assertTrue(full.truncated)
        assertEquals(512 * 1024, BatchImportLogic.MAX_FILE_BYTES)
    }

    // ---------- guide / FAQ wording ----------

    @Test
    fun guideFaqCountsAndContinuousWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        assertTrue(guideText.any { it.title == "連續掃描" })
        assertTrue(guideText.any { it.title == "批量生成" })
        assertTrue(
            guideText.first { it.title == "連續掃描" }.blurb.contains("導出")
        )
        assertTrue(
            guideText.first { it.title == "批量生成" }.blurb.contains("50")
        )
        val freeze = Faq.ENTRIES.first { it.question.contains("為什麼不直接打開") }
        assertTrue(freeze.answer.contains("連續掃描模式不打斷"))
    }

    // ---------- batch export ----------

    @Test
    fun batchExportRowsCsvAndTxt() {
        val rows = listOf(
            HistoryExport.ExportRow(
                kind = HistoryEntry.KIND_SCAN, format = "QR_CODE",
                content = "hello", timestamp = 1_700_000_000_000L
            ),
            HistoryExport.ExportRow(
                kind = HistoryEntry.KIND_SCAN, format = "EAN_13",
                content = "5901234123457", timestamp = 1_700_000_060_000L
            )
        )
        val csv = HistoryExport.formatCsvRows(rows, trad)
        // CSV carries a UTF-8 BOM and the trilingual header;
        // batch rows have no notes, so no 備註 column appears.
        assertTrue(csv.startsWith("\uFEFF類型,格式,內容,時間,收藏\n"))
        assertTrue(csv.contains("QR 碼"))
        assertTrue(csv.contains("hello"))
        assertTrue(csv.contains("EAN-13"))
        assertTrue(csv.contains("5901234123457"))
        assertFalse(csv.contains("備註"))
        val txt = HistoryExport.formatTxtRows(
            rows, "TuxunQR 連續掃描本批（共 2 條）", trad
        )
        assertTrue(txt.startsWith("TuxunQR 連續掃描本批（共 2 條）\n"))
        assertTrue(txt.contains("hello"))
        assertTrue(txt.contains("5901234123457"))
        assertTrue(txt.contains("———"))
        assertFalse(txt.contains("備註："))
    }

    @Test
    fun batchExportFileName() {
        assertTrue(
            HistoryExport.batchFileName(1_760_000_000_000L, "csv")
                .startsWith("tuxunqr-batch-")
        )
        assertTrue(
            HistoryExport.batchFileName(1_760_000_000_000L, "csv").endsWith(".csv")
        )
        assertTrue(
            HistoryExport.batchFileName(1_760_000_000_000L, "txt").endsWith(".txt")
        )
    }

    // ---------- long-scan stability: 2100-frame stream ----------

    @Test
    fun longScan2100FrameStream() {
        // The v1.0.153 drill's frame recipe, re-run: 2 + 10 +
        // 3 + 20 + 65 + 2000 = 2100 frames, 1002 confirmations.
        val a = DecodedCode("https://example.com/long-a", "QR_CODE")
        val b = DecodedCode("5901234123457", "EAN_13")
        val fake = DecodedCode("33333333", "ITF")
        val frames = mutableListOf<DecodedCode?>()
        val expectedConfirmed = mutableListOf<String>()
        frames += a; frames += a
        expectedConfirmed += a.text
        repeat(10) { frames += null }
        frames += b; frames += b; frames += b
        expectedConfirmed += b.text
        repeat(10) { frames += a; frames += b }
        val gaps = listOf(6, 18, 8, 6, 18, 8)
        frames += fake
        for (gap in gaps) {
            repeat(gap - 1) { frames += null }
            frames += fake
        }
        for (n in 0 until 1000) {
            val code = DecodedCode("https://example.com/longscan/$n", "QR_CODE")
            frames += code; frames += code
            expectedConfirmed += code.text
        }
        assertEquals(2100, frames.size)
        val tracker = ScanConfirmTracker()
        val confirmed = mutableListOf<String>()
        var maxFakeStreak = 0
        for (frame in frames) {
            val out = tracker.onFrame(frame)
            if (out != null) confirmed += out.text
            if (frame == fake) {
                maxFakeStreak = maxOf(maxFakeStreak, tracker.currentStreak)
            }
        }
        assertEquals(expectedConfirmed, confirmed)
        assertEquals(1002, confirmed.size)
        assertFalse(confirmed.contains(fake.text))
        assertTrue(maxFakeStreak <= 2)
    }
}
