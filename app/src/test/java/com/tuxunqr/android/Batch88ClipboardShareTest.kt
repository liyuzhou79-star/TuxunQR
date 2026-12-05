package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.MultiPickLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.TileRescue
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.266 — clipboard and share-import re-review (batch 88, 1 of 3).
 *
 * Re-reads the v1.0.227 ground item by item against the final
 * code — the home clipboard strip (MIME probe only, read on
 * tap), the sensitive-copy flag and its single write outlet,
 * gallery import (4096 source cap, tile rescue, noise codes
 * never tiled), system share import (image-first routing,
 * 4000-character text cap), and the single-picture multi-code
 * picker shared by all three entries — and pins each rule in
 * condensed form. The two asymmetries (probe only recognises
 * the plain-text MIME type; clipboard text prefill has no 4000
 * cap while share import does) stay documented, not changed.
 * Zero production changes: every item checked out, nothing
 * needed fixing.
 */
class Batch88ClipboardShareTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog267Continuous() {
        assertEquals(267, Changelog.ENTRIES.size)
        assertEquals("1.0.266", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.266, no gaps.
        assertEquals(
            (0..266).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.265", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1163Keys() {
        // 1159 (v1.0.265) + 4 new v1.0.266 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertEquals(1163, AppStrings.TABLE.size)
    }

    @Test
    fun entry266RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.266" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("剪贴板与分享导入再审"))
        assertTrue(simpSections[0].lines[1].startsWith("两处不对称是记档口径"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十八批之首"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 267 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Clipboard and share-import re-review: the v1.0.227 ground re-read from the final code — the clipboard strip only probes MIME types and reads content only on tap; credential copies carry the sensitive flag so the system prompt never previews the content; gallery import caps the longest side at 4096 with TileRescue tiled rescue; system shares prefer the image and cap text at 4000; the multi-code picker layer is shared by all three entries, and every item lines up.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Two asymmetries stay as documented and are not changed: the clipboard probe only recognises the plain-text MIME type; clipboard text prefill has no 4000 cap while share import does; the single write outlet Actions.copyText serves all twelve call sites.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 88 opens: the clipboard and share-import re-review is out; this version changes no production code, only the changelog, the translation table and the tests — the clipboard, gallery import, sharing and multi-code picking behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 267 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1163 keys; all 1876 tests pass with no regressions",
            enSections[0].lines[3]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.266 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.266" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry265RenderingNailUnchanged() {
        // The v1.0.265 nail stays at its published numbers
        // (266 / 1159 / 1864) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.265" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 266 條"))
        assertTrue(line.contains("譯表 1159 條"))
        assertTrue(line.contains("全量測試 1864 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("審計收尾"))
    }

    @Test
    fun entry264RenderingNailUnchanged() {
        // The v1.0.264 nail stays at its published numbers
        // (265 / 1155 / 1852) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.264" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 265 條"))
        assertTrue(line.contains("譯表 1155 條"))
        assertTrue(line.contains("全量測試 1852 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("製作頁與加密碼再審"))
    }

    @Test
    fun entry233CountNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 234 條"))
        assertTrue(line.contains("譯表 1031 條"))
        assertTrue(line.contains("全量測試 1352 例"))
    }

    // ---------- clipboard strip: kind routing + sensitivity ----------

    @Test
    fun clipboardSensitivityAndKind() {
        // Image beats text when a clip carries both; text on
        // its own keeps the old behaviour; neither greys out.
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, false))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
        // Only structurally-known secrets are flagged (v1.0.191):
        // a WiFi entry whose password is non-blank, and a
        // login-authorisation code. An encrypted envelope is
        // ciphertext — that code's public form — and plain
        // content is never flagged.
        assertTrue(
            ClipboardLogic.isSensitive(
                ScanContent.Wifi("WIFI:T:WPA;S:Home;P:secret;;", "Home", "secret", "WPA", false)
            )
        )
        assertTrue(
            ClipboardLogic.isSensitive(
                classifyContent("WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE")
            )
        )
        assertFalse(
            ClipboardLogic.isSensitive(
                ScanContent.Wifi("WIFI:T:nopass;S:Cafe;;", "Cafe", null, "nopass", false)
            )
        )
        assertFalse(
            ClipboardLogic.isSensitive(
                ScanContent.Wifi("WIFI:T:WPA;S:Home;P:;;", "Home", "", "WPA", false)
            )
        )
        assertTrue(ClipboardLogic.isSensitive(ScanContent.LoginAuth("https://login.weixin.qq.com/l/abc123", "WeChat")))
        assertFalse(ClipboardLogic.isSensitive(ScanContent.Url("https://example.com", "https://example.com")))
        assertFalse(ClipboardLogic.isSensitive(ScanContent.PlainText("hello", "QR_CODE")))
        assertFalse(ClipboardLogic.isSensitive(ScanContent.Encrypted("TXE1:AAAA")))
    }

    // ---------- system share import: cap + routing ----------

    @Test
    fun shareCleanTextAndResolve() {
        assertNull(ShareLogic.cleanText(null))
        assertNull(ShareLogic.cleanText("   "))
        assertEquals("hi", ShareLogic.cleanText("  hi  "))
        assertEquals(4000, ShareLogic.MAX_TEXT_LENGTH)
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4000))!!.length)
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4001))!!.length)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4001)))
        // Image beats text when an intent carries both; blank
        // text counts as no text at all.
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "hello"))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, null))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "hello"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, ShareLogic.cleanText("   ")))
    }

    // ---------- gallery import: source cap + tile rescue ----------

    @Test
    fun sourceCapAndTileGeometry() {
        // 6000x4000 -> 4096x2730: integer truncation, not 2731
        // (the .218 correction); 8160x6120 lands exactly.
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(2048 to 1536, GalleryImportLogic.sourceDecodeSize(2048, 1536))
        assertEquals(2730 to 4096, GalleryImportLogic.sourceDecodeSize(4000, 6000))
        // Tile rescue: 2048 px tiles, 320 overlap, 1728 step,
        // only pictures whose longest side tops 1600 need it.
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        assertEquals(1600, TileRescue.DECODE_MAX_DIM)
        assertFalse(TileRescue.needed(1600, 1200))
        assertFalse(TileRescue.needed(1200, 1600))
        assertTrue(TileRescue.needed(1601, 1200))
        assertTrue(TileRescue.needed(4096, 2730))
        val rects = TileRescue.rects(4096, 2730)
        assertEquals(6, rects.size)
        for (r in rects) {
            assertTrue(r.x >= 0 && r.y >= 0)
            assertTrue(r.x + r.width <= 4096 && r.y + r.height <= 2730)
        }
        fun covered(x: Int, y: Int) =
            rects.any { x in it.x until it.x + it.width && y in it.y until it.y + it.height }
        assertTrue(covered(0, 0))
        assertTrue(covered(4095, 0))
        assertTrue(covered(0, 2729))
        assertTrue(covered(4095, 2729))
        assertEquals(TileRescue.Rect(2048, 682, 2048, 2048), rects.last())
        // A point inside a tile maps into the displayed
        // (downscaled) bitmap's coordinates.
        val (x, y) = TileRescue.mapPoint(
            100f, 200f, TileRescue.Rect(1600, 0, 1600, 1200),
            3200, 2400, 1600, 1200
        )
        assertEquals(850f, x, 0.001f)
        assertEquals(100f, y, 0.001f)
    }

    // ---------- multi-code picker routing ----------

    @Test
    fun multiPickRouteMatrix() {
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, true))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(3, false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(1, true))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(0, true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(1, false))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(0, false))
    }

    // ---------- guide / FAQ wording ----------

    @Test
    fun guideFaqClipboardWordings() {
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

    // ---------- gallery import: downscale + batch summary ----------

    @Test
    fun importScaleAndGalleryDedupe() {
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(2048, 1536))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(3200, 2400))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(1600, 1200))
        assertEquals(1024 to 768, ImportScaleLogic.importSize(1024, 768))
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
}
