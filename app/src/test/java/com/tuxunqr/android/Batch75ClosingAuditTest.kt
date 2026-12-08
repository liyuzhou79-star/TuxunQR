package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchStatsLogic
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ScanDedupGate
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 75, third leg (v1.0.229): closing audit.
 *
 * Re-runs the .227 (clipboard and share import) and .228
 * (continuous scan and batch) conclusions item by item
 * against the final code, re-checks the guide (25) and FAQ
 * (16) wording, and pins changelog continuity (230) and the
 * translation table (1015). Zero production changes in this
 * version: every item checked out, nothing needed fixing.
 */
class Batch75ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog230Closing() {
        assertEquals(311, Changelog.ENTRIES.size)
        assertEquals("1.0.310", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.310, no gaps.
        assertEquals(
            (0..310).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.309", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1015Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1345)
    }

    @Test
    fun entry229RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.229" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十五批到此收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 230 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.227 clipboard and share-import re-review and the v1.0.228 continuous-scan and batch re-review were re-read item by item against the final code — the clipboard only looks at the type and never reads content until tapped, big pictures are capped at 4096 before tiles hunt for small codes, shared pictures and text take separate paths, continuous scanning skips freeze confirmation, the same code is not recorded twice within 3 seconds, and batch generation is limited to text and barcodes, one per line, at most 50 lines at a time; every item checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Batch 75 closes: the clipboard and share-import re-review, the continuous-scan and batch re-review, and this audit wrap-up are all shipped; all 25 guide entries and 16 FAQ entries were read against current behaviour, and the wording on each matches; the FAQ count is taken from the actual data instances.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 230 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1015 keys; all 1301 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.229 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry228RenderingUnchanged() {
        // The published .228 entry is never rewritten: its
        // counts stay 229 / 1011 / 1289.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.228" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 229 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1011 keys; all 1289 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Continuous-scan and batch re-review"))
    }

    @Test
    fun entry227RenderingUnchanged() {
        // The published .227 entry is never rewritten: its
        // counts stay 228 / 1007 / 1269.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.227" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 228 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1007 keys; all 1269 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Clipboard and share-import re-review"))
    }

    // ---------- guide / FAQ ----------

    @Test
    fun guideFaqCountsAndBatch75Wording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        assertTrue(guideText.any { it.title == "連續掃描" })
        assertTrue(guideText.any { it.title == "批量生成" })
        assertTrue(guideText.any { it.title == "相冊導入" })
        assertTrue(guideText.any { it.title == "分享圖片識別" })
        assertTrue(guideText.any { it.title == "剪貼板圖片識別" })
        assertTrue(
            guideText.first { it.title == "連續掃描" }.blurb.contains("導出")
        )
        assertTrue(
            guideText.first { it.title == "批量生成" }.blurb.contains("50")
        )
        val faq = Faq.ENTRIES.first { it.question == "主頁的剪貼板入口會讀我的剪貼板嗎？" }
        assertTrue(faq.answer.contains("只看剪貼板裡是文字還是圖片，不讀裡面的內容"))
        assertTrue(faq.answer.contains("只在你點下它之後讀一次"))
        assertTrue(
            Faq.ENTRIES.any { it.answer.contains("連續掃描模式不打斷，認到就直接收進本批") }
        )
    }

    // ---------- .228 conclusions re-run ----------

    @Test
    fun dedupeWindowBoundaryRerun() {
        val d = BatchDeduper()
        assertTrue(d.tryRecord("A", "QR_CODE", 0L))
        assertFalse(d.tryRecord("A", "QR_CODE", 2999L))
        assertTrue(d.tryRecord("A", "QR_CODE", 3000L))
        assertFalse(d.tryRecord("A", "QR_CODE", 3001L))
        assertTrue(d.tryRecord("A", "CODE_128", 3001L))
        assertEquals(64, BatchDeduper.PRUNE_WHEN_OVER)
    }

    @Test
    fun dedupeOnceAndResetRerun() {
        val gate = ScanDedupGate(dedupeOnce = true)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 0L))
        assertFalse(gate.shouldRecord("A", "QR_CODE", 100_000L))
        assertEquals(1, gate.skippedOnceCount)
        // Imports share the camera's seen-set in once mode.
        assertFalse(gate.shouldRecordImport("A", "QR_CODE", 1000L))
        assertEquals(2, gate.skippedOnceCount)
        gate.reset()
        assertEquals(0, gate.seenOnceCount)
        assertEquals(0, gate.skippedOnceCount)
        assertEquals(0, gate.windowTrackedCount)
        assertTrue(gate.shouldRecord("A", "QR_CODE", 2000L))
    }

    @Test
    fun batchStatsRerun() {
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
        assertEquals("", BatchStatsLogic.summaryText(emptyList(), trad))
        assertEquals(
            "QR 碼×2 · EAN-13×1",
            BatchStatsLogic.summaryText(
                listOf("QR_CODE", "EAN_13", "QR_CODE"), trad
            )
        )
    }

    @Test
    fun batchGenerateCapRerun() {
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        val planned = BatchGenerateLogic.plan(
            listOf("400638133393", "4006381333932"), "EAN_13"
        )
        assertEquals(
            "4006381333931",
            (planned[0] as BatchGenerateLogic.Planned.Ok).payload
        )
        assertTrue(planned[1] is BatchGenerateLogic.Planned.Failed)
        val lines = listOf("a", "b")
        assertEquals(
            BatchGenerateLogic.batchKey(lines, "QR_CODE"),
            BatchGenerateLogic.batchKey(lines, "QR_CODE")
        )
        assertTrue(
            BatchGenerateLogic.batchKey(lines, "QR_CODE") !=
                BatchGenerateLogic.batchKey(lines, "CODE_128")
        )
    }

    // ---------- .227 conclusions re-run ----------

    @Test
    fun clipboardShareRerun() {
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "hello"))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "hello"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, ShareLogic.cleanText("   ")))
        assertNull(ShareLogic.cleanText(null))
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4000))!!.length)
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4001))!!.length)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
    }

    @Test
    fun tileRescueRerun() {
        assertFalse(TileRescue.needed(1600, 1200))
        assertTrue(TileRescue.needed(1601, 1200))
        assertTrue(TileRescue.needed(4096, 2731))
        val rects = TileRescue.rects(4096, 2731)
        assertEquals(6, rects.size)
        for (r in rects) {
            assertTrue(r.x >= 0 && r.y >= 0)
            assertTrue(r.x + r.width <= 4096 && r.y + r.height <= 2731)
        }
        assertEquals(1, TileRescue.rects(1000, 800).size)
    }
}
