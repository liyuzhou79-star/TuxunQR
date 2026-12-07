package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.MultiPickLogic
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Batch 14, second leg (v1.0.305): big-picture import and the
 * multi-code picker, re-verified face by face against the design
 * checklist — the 4096 source cap identical across all three
 * entries, TileRescue (2048 / 320) only after the single chain
 * misses, noise codes kept out of tiling, the picker layer with
 * a 48dp touch box and a 36dp green disc, the freeze layer with
 * 48dp / 40 / 32dp discs, single-code pictures going straight to
 * the result, and the M3E presentation of both layers. Zero real
 * problems were found and nothing in production changed, so this
 * file pins what the JVM suite can reach (changelog, the >= table
 * guard, the three-language fallback, the geometry and routing
 * probes, guide / FAQ counts), and the source-level pins (the
 * three identical decode call sites, the tile gating, the marker
 * sizes, the BackHandlers, the collapse-proof enters) live in
 * hidden/sweep305.py and hidden/i18n305_audit.py.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EBigImportPick305Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog306Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
        assertEquals(305, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1325Keys() {
        // 1321 (v1.0.304) + 4 new v1.0.305 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry305RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.305" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十九版：大图导入与多码点选复验"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十四批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 306 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-ninth version: a focused re-check of big-picture import and the multi-code picker — the 4096 source cap identical across all three entries, tile rescue (2048 / 320) only after the single chain misses, noise codes kept out of tiling, the picker layer with a 48dp touch box and a 36dp green disc, and single-code pictures going straight to the result with no wait, each checked item by item; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No production changes: all four faces check out — 6000x4000 decodes to 4096x2730, tiles step 1728 for six tiles of full coverage, mixed pictures offer only standard-code markers, and the freeze layer keeps its 48dp touch box with 40 / 32dp discs; the picker and freeze layers carry no entrance stagger and count spacing only once.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Fourteenth batch, second leg: v1.0.305, the big-picture import and multi-code picker re-check, has shipped; the table guard stays at >= (1325), exact equality is pinned only in the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 306 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1325 keys; all 2147 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.305 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .305 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.305" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.305 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .304 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.304" }
        assertTrue(prev.sections[0].lines[3].contains("305 條"))
        assertTrue(prev.sections[0].lines[3].contains("1321 條"))
        assertTrue(prev.sections[0].lines[3].contains("2139 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry305ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.305" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.305" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.305 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry304RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.304" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 305 條"))
        assertTrue(line.contains("譯表 1321 條"))
        assertTrue(line.contains("全量測試 2139 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十八版"))
        // The fourteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg304 = Changelog.ENTRIES.first { it.version == "1.0.304" }
        assertTrue(leg304.sections[0].lines[3].contains("305 條"))
        assertTrue(leg304.sections[0].lines[3].contains("1321 條"))
        assertTrue(leg304.sections[0].lines[3].contains("2139 例"))
        val leg303 = Changelog.ENTRIES.first { it.version == "1.0.303" }
        assertTrue(leg303.sections[0].lines[3].contains("304 條"))
        assertTrue(leg303.sections[0].lines[3].contains("1317 條"))
        assertTrue(leg303.sections[0].lines[3].contains("2131 例"))
        val leg302 = Changelog.ENTRIES.first { it.version == "1.0.302" }
        assertTrue(leg302.sections[0].lines[3].contains("303 條"))
        assertTrue(leg302.sections[0].lines[3].contains("1313 條"))
        assertTrue(leg302.sections[0].lines[3].contains("2123 例"))
    }

    // ---------- the .305 face: import cap, tiles, routing ----------

    @Test
    fun bigImportGeometryProbes() {
        // --- Source decode cap 4096 (the three entries share it).
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(2730 to 4096, GalleryImportLogic.sourceDecodeSize(4000, 6000))
        assertEquals(4096 to 3000, GalleryImportLogic.sourceDecodeSize(4096, 3000))
        assertEquals(1600 to 1200, GalleryImportLogic.sourceDecodeSize(1600, 1200))
        val (_, extremeShort) = GalleryImportLogic.sourceDecodeSize(100000, 10)
        assertTrue("short side must not round to zero", extremeShort >= 1)
        // --- The engine downscale cap is a separate 1600 top.
        assertEquals(1600 to 1066, ImportScaleLogic.importSize(6000, 4000))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(1600, 1200))
        assertEquals(1600, ImportScaleLogic.MAX_DIM)
        // --- Tile rescue opens only above the 1600 downscale cap.
        assertFalse(TileRescue.needed(1600, 1200))
        assertFalse(TileRescue.needed(800, 1600))
        assertTrue(TileRescue.needed(1601, 100))
        assertTrue(TileRescue.needed(800, 2000))
        // --- 4096x2731 is exactly six tiles, all inside the frame.
        val rects = TileRescue.rects(4096, 2731)
        assertEquals(6, rects.size)
        for (r in rects) {
            assertTrue(r.width in 1..TileRescue.TILE_SIZE)
            assertTrue(r.height in 1..TileRescue.TILE_SIZE)
            assertTrue(r.x + r.width <= 4096)
            assertTrue(r.y + r.height <= 2731)
        }
        // --- 5000x3333 tiles cover every sampled pixel.
        val w = 5000
        val h = 3333
        val big = TileRescue.rects(w, h)
        fun covered(x: Int, y: Int) = big.any { r ->
            x >= r.x && x < r.x + r.width && y >= r.y && y < r.y + r.height
        }
        assertTrue(covered(0, 0))
        assertTrue(covered(w - 1, 0))
        assertTrue(covered(0, h - 1))
        assertTrue(covered(w - 1, h - 1))
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                assertTrue("pixel ($x,$y) uncovered", covered(x, y))
                x += 37
            }
            y += 37
        }
        // --- Tile points map into the display downscale's space.
        val tile = TileRescue.Rect(1000, 500, 2048, 1500)
        val (dx, dy) = TileRescue.mapPoint(100f, 50f, tile, 4000, 2000, 1600, 800)
        assertTrue(abs(dx - 440f) < 0.01f)
        assertTrue(abs(dy - 220f) < 0.01f)
        val (ox, oy) = TileRescue.mapPoint(0f, 0f, tile, 4000, 2000, 1600, 800)
        assertTrue(abs(ox - 400f) < 0.01f)
        assertTrue(abs(oy - 200f) < 0.01f)
        // --- The routing table every single-picture entry shares.
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, singleFound = true))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, singleFound = false))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(5, singleFound = false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(1, singleFound = true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(1, singleFound = false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(0, singleFound = true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(0, singleFound = false))
    }

    // ---------- i18n: three renderings + missing-key fallback ----------

    @Test
    fun missingKeyFallsBackToTraditional() {
        // Every key in the table must carry three non-blank
        // renderings: a blank simplified or English string
        // would show an empty label in that language.
        for ((traditional, pair) in AppStrings.TABLE) {
            assertTrue("blank traditional key", traditional.isNotBlank())
            assertTrue("blank simplified for $traditional", pair.first.isNotBlank())
            assertTrue("blank English for $traditional", pair.second.isNotBlank())
        }
        // A missing key falls back to the traditional text
        // itself, in all three languages — never blank, never
        // a crash, never a raw key shown as an empty string.
        val missing = "不存在的鍵"
        assertEquals(missing, tr(missing, trad))
        assertEquals(missing, tr(missing, simp))
        assertEquals(missing, tr(missing, en))
        // And the fallback only fires for missing keys: a real
        // key still returns its mapped rendering.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
