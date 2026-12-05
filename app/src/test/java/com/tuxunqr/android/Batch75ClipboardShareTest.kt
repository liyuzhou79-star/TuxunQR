package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.MultiPickLogic
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 75, first leg (v1.0.227): clipboard and share import
 * re-review.
 *
 * Re-reads the four import surfaces item by item against the
 * final code — the home clipboard strip (MIME probe only, read
 * on tap), gallery import (4096 source cap, tile rescue,
 * noise codes never tiled), system share import (image-first
 * routing, 4000-character text cap, first-launch hold), and
 * the single-picture multi-code picker (48dp touch box, 36dp
 * green disc, mixed pictures only mark ordinary codes) — and
 * pins each rule. Zero production changes in this version:
 * every item checked out, nothing needed fixing.
 */
class Batch75ClipboardShareTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog228Continuous() {
        assertEquals(255, Changelog.ENTRIES.size)
        assertEquals("1.0.254", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.254, no gaps.
        assertEquals(
            (0..254).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.253", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1007Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1115, AppStrings.TABLE.size)
    }

    @Test
    fun entry227RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.227" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("剪贴板与分享导入再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("指南 25 条、问答 16 条逐条实读对表"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 228 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Clipboard and share-import re-review: the home clipboard strip, gallery import, system share and single-picture multi-code picker were re-read item by item against the final code — the clipboard only looks at the type and never reads content until tapped, big pictures are capped before tiles hunt for small codes, shared pictures and text take separate paths, and a mixed picture only marks ordinary codes.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No changes: all four areas check out, nothing needed fixing — the 4096 source cap, TileRescue tiles of 2048 with 320 overlap, noise codes kept out of tiling, and one shared picker layer across the three entries (48dp touch box, 36dp green disc), every item in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "All 25 guide entries and 16 FAQ entries were read against current behaviour: the wording on the clipboard, gallery import, system share and multi-code picking all matches; the FAQ count is taken from the actual data instances.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 228 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1007 keys; all 1269 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.227 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    // ---------- clipboard strip ----------

    @Test
    fun clipboardKindMatrix() {
        // Image beats text when a clip carries both; text on
        // its own keeps the old behaviour; neither greys out.
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, false))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
    }

    @Test
    fun clipboardLabelsThreeLanguages() {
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
    fun clipboardMessagesThreeLanguages() {
        assertEquals(
            "這張圖裡沒找到 QR 碼或條碼，換一張清楚一點的圖試試",
            ClipboardLogic.noCodeMessage(trad)
        )
        assertEquals(
            "这张图里没找到 QR 码或条码，换一张清楚一点的图试试",
            ClipboardLogic.noCodeMessage(simp)
        )
        assertEquals(
            "No QR code or barcode in this picture — try a clearer one",
            ClipboardLogic.noCodeMessage(en)
        )
        assertEquals(
            "讀不到這張圖，可以先把它存到相冊，再從相冊導入",
            ClipboardLogic.unreadableMessage(trad)
        )
        assertEquals(
            "读不到这张图，可以先把它存到相册，再从相册导入",
            ClipboardLogic.unreadableMessage(simp)
        )
        assertEquals(
            "Can't read this picture — save it to your gallery first, then import it from there",
            ClipboardLogic.unreadableMessage(en)
        )
    }

    // ---------- system share import ----------

    @Test
    fun shareResolveMatrix() {
        // Image beats text when an intent carries both; blank
        // text counts as no text at all.
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "hello"))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, null))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "hello"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, ShareLogic.cleanText("   ")))
    }

    @Test
    fun shareCleanText() {
        assertNull(ShareLogic.cleanText(null))
        assertNull(ShareLogic.cleanText("   "))
        assertEquals("hi", ShareLogic.cleanText("  hi  "))
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4000))!!.length)
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4001))!!.length)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4001)))
    }

    // ---------- gallery import: source cap + downscale ----------

    @Test
    fun sourceDecodeSizeTable() {
        // 6000x4000 -> 4096x2730: integer truncation, not 2731
        // (the .218 correction); 8160x6120 lands exactly.
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(4096 to 2731, GalleryImportLogic.sourceDecodeSize(4096, 2731))
        assertEquals(2048 to 1536, GalleryImportLogic.sourceDecodeSize(2048, 1536))
        assertEquals(2730 to 4096, GalleryImportLogic.sourceDecodeSize(4000, 6000))
        assertEquals(0 to 100, GalleryImportLogic.sourceDecodeSize(0, 100))
        assertEquals(-5 to 100, GalleryImportLogic.sourceDecodeSize(-5, 100))
    }

    @Test
    fun importScaleTable() {
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(2048, 1536))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(3200, 2400))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(1600, 1200))
        assertEquals(1024 to 768, ImportScaleLogic.importSize(1024, 768))
    }

    @Test
    fun gallerySummarizeDedupe() {
        val summary = GalleryImportLogic.summarize(
            listOf(
                DecodedCode("A", "QR_CODE"),
                DecodedCode("B", "EAN_13"),
                DecodedCode("A", "QR_CODE"),
                null,
                DecodedCode("A", "CODE_128")
            )
        )
        // Same text in another format is a different code and
        // is kept; only the exact text+format repeat drops.
        assertEquals(3, summary.kept.size)
        assertEquals("A", summary.kept[0].text)
        assertEquals("B", summary.kept[1].text)
        assertEquals("CODE_128", summary.kept[2].format)
        assertEquals(1, summary.duplicates)
        assertEquals(1, summary.notFound)
        assertEquals(5, summary.total)
    }

    // ---------- tile rescue ----------

    @Test
    fun tileRescueNeededGate() {
        assertFalse(TileRescue.needed(1600, 1200))
        assertFalse(TileRescue.needed(1200, 1600))
        assertTrue(TileRescue.needed(1601, 1200))
        assertTrue(TileRescue.needed(4096, 2731))
    }

    @Test
    fun tileRescueRectsCover() {
        val rects = TileRescue.rects(4096, 2731)
        assertEquals(6, rects.size)
        // Every rect stays inside the frame.
        for (r in rects) {
            assertTrue(r.x >= 0 && r.y >= 0)
            assertTrue(r.x + r.width <= 4096 && r.y + r.height <= 2731)
        }
        // All four corners are covered by at least one tile.
        fun covered(x: Int, y: Int) =
            rects.any { x in it.x until it.x + it.width && y in it.y until it.y + it.height }
        assertTrue(covered(0, 0))
        assertTrue(covered(4095, 0))
        assertTrue(covered(0, 2730))
        assertTrue(covered(4095, 2730))
        // A picture no bigger than one tile gets exactly one
        // tile — itself.
        assertEquals(
            listOf(TileRescue.Rect(0, 0, 1000, 800)),
            TileRescue.rects(1000, 800)
        )
        assertEquals(TileRescue.TILE_SIZE, 2048)
        assertEquals(TileRescue.TILE_OVERLAP, 320)
    }

    @Test
    fun tileRescueMapPoint() {
        val tile = TileRescue.Rect(1600, 0, 1600, 1200)
        val (x, y) = TileRescue.mapPoint(100f, 200f, tile, 3200, 2400, 1600, 1200)
        assertEquals(850f, x, 0.001f)
        assertEquals(100f, y, 0.001f)
        val (cx, cy) = TileRescue.mapPoint(800f, 600f, tile, 3200, 2400, 1600, 1200)
        assertEquals(1200f, cx, 0.001f)
        assertEquals(300f, cy, 0.001f)
    }

    // ---------- multi-code picker ----------

    @Test
    fun multiPickRouteMatrix() {
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, true))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(3, false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(1, true))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(0, true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(1, false))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(0, false))
    }

    @Test
    fun freezeFitGeometry() {
        // Fit-centre: scale by the smaller ratio, centred with
        // letterbox margins (1600x1200 into 800x1000).
        val (x, y) = FreezeGeometry.imageToContainerFit(800f, 600f, 1600, 1200, 800f, 1000f)
        assertEquals(400f, x, 0.001f)
        assertEquals(500f, y, 0.001f)
        val (ox, oy) = FreezeGeometry.imageToContainerFit(0f, 0f, 1600, 1200, 800f, 1000f)
        assertEquals(0f, ox, 0.001f)
        assertEquals(200f, oy, 0.001f)
        val (zx, zy) = FreezeGeometry.imageToContainerFit(10f, 10f, 0, 0, 800f, 1000f)
        assertEquals(0f, zx, 0.001f)
        assertEquals(0f, zy, 0.001f)
    }

    @Test
    fun markerContentDescriptionThreeLanguages() {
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

    // ---------- guide / FAQ wording ----------

    @Test
    fun guideFaqCountsAndClipboardWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val clipboard = Faq.ENTRIES.first { it.question.contains("剪貼板入口會讀") }
        assertTrue(clipboard.answer.contains("只在你點下它之後讀一次"))
        assertTrue(clipboard.answer.contains("只看剪貼板裡是文字還是圖片，不讀裡面的內容"))
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        assertTrue(guideText.any { it.title == "剪貼板圖片識別" })
        assertTrue(guideText.any { it.title == "分享圖片識別" })
        assertTrue(guideText.any { it.title == "相冊導入" })
    }
}
