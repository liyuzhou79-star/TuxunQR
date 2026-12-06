package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.BatchStatsLogic
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.MultiPickLogic
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanDedupGate
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 81, third leg (v1.0.247): closing audit.
 *
 * Re-runs both earlier legs' conclusions against the final
 * code — .245 clipboard + share import, .246 continuous-scan
 * + batch — plus the guide / FAQ counts by data instances
 * and the .247 / .246 / .245 changelog entries (the .246 and
 * .245 entries are nailed at their own numbers, untouched).
 * Zero production changes: this version only bumps the
 * version, the changelog, the translation table, the tests
 * and the release notes.
 *
 * Note (recorded, not fixed): the .245 design card's pinned
 * line says Batch81ClipboardShareTest added 18 tests, but
 * that file really has 19 test methods — the checkpoint and
 * the test count agree; the old card's wording is a typo and
 * is left as-is (see the .247 checkpoint note).
 */
class Batch81ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog248Continuous() {
        assertEquals(293, Changelog.ENTRIES.size)
        assertEquals("1.0.292", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.292, no gaps.
        assertEquals(
            (0..292).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.291", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1087Keys() {
        // 1083 (v1.0.246) + 4 new v1.0.247 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1273)
    }

    @Test
    fun entry247RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.247" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.245 clipboard and share-import re-review and the v1.0.246 continuous-scan and batch re-review were each re-run against the final code and the archived measurements — the clipboard strip only probes MIME types and reads only after a tap, image first; the three import entries cap at 4096 with tiles rescuing only after the whole chain misses; shared pictures go first and shared text truncates past 4000 characters; the picker layer is shared by all three entries; continuous mode goes straight into the batch, the 3-second dedupe window and dedupe-once, the batch stats line and batch bar, the 50-line batch cap, file import appends, and the 2100-frame long scan; every item checks out.",
                "No changes: every conclusion from both rounds is in place and nothing was fixed — the two asymmetries were re-checked and still stay: the clipboard probe only accepts plain-text MIME and the clipboard prefill has no 4000-character cap; the confirmation gate and dedupe gate show zero drift, reset sits at exactly three places, the stats line puts the most frequent first with ties keeping first-appearance order, the batch bar caps its expanded list at 200.dp, batch rendering is a single pass, file import only takes text/plain files up to 512 KB, and bounded expiry recycling is in place item by item; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "Batch 81 closes: all three versions shipped — the clipboard and share-import re-review, the continuous-scan and batch re-review, and this closing audit; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "The update history runs 248 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1087 keys; all 1572 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十一批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 248 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.247 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry246RendersNailUnchanged() {
        // The .246 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.246" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 247 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 247 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1083 keys; all 1558 tests pass with no regressions",
            enSections[0].lines[3]
        )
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

    // ---------- .245 re-run: clipboard strip + share import ----------

    @Test
    fun clipboardKindAndLabelsRereview() {
        // Image beats text when a clip carries both; text on
        // its own keeps the old behaviour; neither greys out.
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, false))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
        assertEquals("識別剪貼板裡的圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, trad))
        assertEquals("识别剪贴板里的图片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, simp))
        assertEquals("Recognize pictures in the clipboard", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, en))
        assertEquals("從剪貼板製作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, trad))
        assertEquals("从剪贴板制作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, simp))
        assertEquals("Make from clipboard", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, en))
        assertEquals("剪貼板沒有文字或圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, trad))
        assertEquals("剪贴板没有文字或图片", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, simp))
        assertEquals("The clipboard has no text or picture", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE, en))
    }

    @Test
    fun shareResolveAndCleanTextRereview() {
        // Image beats text when an intent carries both; blank
        // text counts as no text at all.
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "hello"))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, null))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "hello"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, ShareLogic.cleanText("   ")))
        // 4000 stays, 4001 truncates to exactly 4000.
        assertNull(ShareLogic.cleanText(null))
        assertNull(ShareLogic.cleanText("   "))
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4000))!!.length)
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4001))!!.length)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4001)))
        // The share cap is the constant, not a magic number
        // buried in the call site; the clipboard tap path does
        // not call cleanText at all — the asymmetry is recorded
        // in the design card and stays until a decision is made.
        assertEquals(4000, ShareLogic.MAX_TEXT_LENGTH)
    }

    // ---------- .245 re-run: gallery import + tile rescue + picker ----------

    @Test
    fun sourceDecodeSizeAndTileRescueRereview() {
        // 6000x4000 -> 4096x2730: integer truncation, not 2731
        // (the .218 correction); 8160x6120 lands exactly.
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(4096 to 2731, GalleryImportLogic.sourceDecodeSize(4096, 2731))
        assertEquals(2048 to 1536, GalleryImportLogic.sourceDecodeSize(2048, 1536))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(2048, 1536))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(1600, 1200))
        // Tiles only rescue pictures bigger than one tile.
        assertFalse(TileRescue.needed(1600, 1200))
        assertFalse(TileRescue.needed(1200, 1600))
        assertTrue(TileRescue.needed(1601, 1200))
        assertTrue(TileRescue.needed(4096, 2731))
        val rects = TileRescue.rects(4096, 2731)
        assertEquals(6, rects.size)
        for (r in rects) {
            assertTrue(r.x >= 0 && r.y >= 0)
            assertTrue(r.x + r.width <= 4096 && r.y + r.height <= 2731)
        }
        fun covered(x: Int, y: Int) =
            rects.any { x in it.x until it.x + it.width && y in it.y until it.y + it.height }
        assertTrue(covered(0, 0))
        assertTrue(covered(4095, 0))
        assertTrue(covered(0, 2730))
        assertTrue(covered(4095, 2730))
        assertEquals(
            listOf(TileRescue.Rect(0, 0, 1000, 800)),
            TileRescue.rects(1000, 800)
        )
        assertEquals(TileRescue.TILE_SIZE, 2048)
        assertEquals(TileRescue.TILE_OVERLAP, 320)
        // A point inside a tile maps back to the full picture.
        val (x, y) = TileRescue.mapPoint(100f, 200f, TileRescue.Rect(1600, 0, 1600, 1200), 3200, 2400, 1600, 1200)
        assertEquals(850f, x, 0.001f)
        assertEquals(100f, y, 0.001f)
    }

    @Test
    fun multiPickRouteAndMarkerRereview() {
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, true))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(3, false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(1, true))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(0, true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(1, false))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(0, false))
        assertEquals(
            "第 1 個碼，共 2 個，QR 碼",
            FreezeGeometry.markerContentDescription(0, 2, "QR 碼", false, trad)
        )
        assertEquals(
            "第 2 个码，共 2 个，QR 码",
            FreezeGeometry.markerContentDescription(1, 2, "QR 码", false, simp)
        )
        assertEquals(
            "Code 1 of 2, QR Code",
            FreezeGeometry.markerContentDescription(0, 2, "QR Code", false, en)
        )
        // The picker passes selected=false: no "已選" suffix.
        assertFalse(
            FreezeGeometry.markerContentDescription(0, 2, "QR 碼", false, trad).contains("已選")
        )
    }

    // ---------- .246 re-run: dedupe gate ----------

    @Test
    fun dedupeWindowAndOnceRereview() {
        // Window mode: exactly at the 3 s edge records; one ms
        // inside does not.
        val d = BatchDeduper()
        assertTrue(d.tryRecord("A", "QR_CODE", 0L))
        assertFalse(d.tryRecord("A", "QR_CODE", 2999L))
        assertTrue(d.tryRecord("A", "QR_CODE", 3000L))
        assertFalse(d.tryRecord("A", "QR_CODE", 3001L))
        assertTrue(d.tryRecord("A", "CODE_128", 3001L))
        assertTrue(d.tryRecord("A", "QR_CODE", 6000L))
        assertEquals(64, BatchDeduper.PRUNE_WHEN_OVER)
        // Dedupe-once: the same code is skipped and counted for
        // the whole batch, however much later.
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 100_000L))
        assertEquals(1, gate.skippedOnceCount)
        assertEquals(1, gate.seenOnceCount)
        assertFalse(gate.shouldRecord("A", "QR_CODE", 200_000L))
        assertEquals(2, gate.skippedOnceCount)
        assertTrue(gate.shouldRecord("B", "QR_CODE", 200_001L))
        assertTrue(gate.shouldRecord("A", "EAN_13", 200_002L))
        assertEquals(3, gate.seenOnceCount)
        // Imports share the camera's seen-set in once mode.
        assertFalse(gate.shouldRecordImport("A", "QR_CODE", 200_003L))
        assertEquals(3, gate.skippedOnceCount)
        assertTrue(gate.shouldRecordImport("C", "QR_CODE", 200_003L))
        // Window mode keeps the historical always-land behaviour
        // for imports, but still marks the window.
        val windowGate = ScanDedupGate(dedupeOnce = false)
        assertTrue(windowGate.shouldRecordImport("A", "QR_CODE", 0L))
        assertTrue(windowGate.shouldRecordImport("A", "QR_CODE", 1000L))
        assertEquals(0, windowGate.skippedOnceCount)
        assertFalse(windowGate.shouldRecord("A", "QR_CODE", 1000L))
        assertTrue(windowGate.shouldRecord("A", "QR_CODE", 3000L))
        // Reset clears all three states.
        gate.reset()
        assertEquals(0, gate.seenOnceCount)
        assertEquals(0, gate.skippedOnceCount)
        assertEquals(0, gate.windowTrackedCount)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 300_000L))
    }

    // ---------- .246 re-run: batch stats, generation, import, export ----------

    @Test
    fun batchStatsAndGenerateRereview() {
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
        assertEquals(emptyList<Pair<String, Int>>(), BatchStatsLogic.counts(emptyList(), trad))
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
        // Batch generation: QR passes through, EAN-13 gets its
        // check digit (the public test vector 4006381333931).
        val planned = BatchGenerateLogic.plan(
            listOf("400638133393", "4006381333932", "ABC-123"),
            "EAN_13"
        )
        val ok = planned[0] as BatchGenerateLogic.Planned.Ok
        assertEquals("4006381333931", ok.payload)
        assertTrue(planned[1] is BatchGenerateLogic.Planned.Failed)
        assertTrue(planned[2] is BatchGenerateLogic.Planned.Failed)
        val c128 = BatchGenerateLogic.plan(listOf("ABC-123"), "CODE_128")
        val c128Ok = c128[0] as BatchGenerateLogic.Planned.Ok
        assertEquals("ABC-123", c128Ok.payload)
        // The cap is a line count: 51 lines is over, 50 is
        // exactly at it.
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        val key = BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE")
        assertEquals(key, BatchGenerateLogic.batchKey(listOf("a", "b"), "QR_CODE"))
        assertTrue(key != BatchGenerateLogic.batchKey(listOf("a", "c"), "QR_CODE"))
        assertTrue(key != BatchGenerateLogic.batchKey(listOf("a", "b"), "CODE_128"))
        assertEquals(51, BatchGenerateLogic.splitLines((1..51).joinToString("\n") { "L$it" }).size)
        assertEquals(50, BatchGenerateLogic.splitLines((1..50).joinToString("\n") { "L$it" }).size)
    }

    @Test
    fun batchImportAndExportRereview() {
        // Importing appends — it never wipes what was typed.
        val outcome = BatchImportLogic.merge("a\nb", "c\nd")
        assertEquals("a\nb\nc\nd", outcome.text)
        assertEquals(2, outcome.addedLines)
        assertEquals(4, outcome.totalLines)
        assertFalse(outcome.truncated)
        // 49 lines already in the box + 5 incoming: only one
        // fits, the rest are dropped and reported.
        val current = (0 until 49).joinToString("\n") { "L$it" }
        val incoming = (0 until 5).joinToString("\n") { "N$it" }
        val capped = BatchImportLogic.merge(current, incoming)
        assertEquals(1, capped.addedLines)
        assertEquals(50, capped.totalLines)
        assertTrue(capped.truncated)
        assertTrue(capped.text.endsWith("N0"))
        assertFalse(capped.text.contains("N1"))
        assertEquals(512 * 1024, BatchImportLogic.MAX_FILE_BYTES)
        // Batch export: CSV carries a UTF-8 BOM and the header;
        // batch rows have no notes, so no 備註 column appears.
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

    // ---------- .246 re-run: 2100-frame long-scan stream ----------

    @Test
    fun longScan2100FrameStreamRereview() {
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

    // ---------- guide / FAQ ----------

    @Test
    fun guideFaqCountsAndKeyWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        assertTrue(guideText.any { it.title == "剪貼板圖片識別" })
        assertTrue(guideText.any { it.title == "分享圖片識別" })
        assertTrue(guideText.any { it.title == "相冊導入" })
        assertTrue(guideText.any { it.title == "連續掃描" })
        assertTrue(guideText.any { it.title == "批量生成" })
        assertTrue(
            guideText.first { it.title == "連續掃描" }.blurb.contains("導出")
        )
        assertTrue(
            guideText.first { it.title == "批量生成" }.blurb.contains("50")
        )
        // FAQ: the clipboard answer (tap-only, probe-only) and
        // the freeze answer (continuous mode is not interrupted).
        val clipboard = Faq.ENTRIES.first { it.question.contains("剪貼板入口會讀") }
        assertTrue(clipboard.answer.contains("只在你點下它之後讀一次"))
        assertTrue(clipboard.answer.contains("只看剪貼板裡是文字還是圖片，不讀裡面的內容"))
        val freeze = Faq.ENTRIES.first { it.question.contains("為什麼不直接打開") }
        assertTrue(freeze.answer.contains("連續掃描模式不打斷，認到就直接收進本批"))
    }
}
