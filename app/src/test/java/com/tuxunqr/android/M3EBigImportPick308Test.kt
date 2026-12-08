package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FreezeGeometry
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
 * Batch 15, second leg (v1.0.308): big-picture import and the
 * multi-code picker, re-verified a second round face by face
 * against the design checklist — the 4096 source cap identical
 * across all three entries, TileRescue (2048 / 320) only after
 * the single chain misses, noise codes kept out of tiling, the
 * picker layer with a 48dp touch box and a 36dp green disc, the
 * freeze layer with 48dp / 40 / 32dp discs, single-code
 * pictures going straight to the result, and the M3E
 * presentation of both layers. Zero real problems were found
 * and nothing in production changed, so this file pins what
 * the JVM suite can reach (changelog, the >= table guard, the
 * three-language fallback, the geometry and routing probes,
 * guide / FAQ counts), and the source-level pins (the three
 * identical decode call sites, the tile gating, the marker
 * sizes, the BackHandlers, the collapse-proof enters) live in
 * hidden/sweep308.py and hidden/i18n308_audit.py.
 *
 * The second-round probes (exact tile rectangles, the 320px
 * whole-tile guarantee over the full range, the source-cap
 * boundary values, the portrait downscale, the needed()
 * boundary at exactly 1600, the single-tile small picture,
 * a second-tile mapPoint, FreezeGeometry centreOf) ran first
 * as Probe308Test (5 tests, all passed) and are folded in
 * here; the probe file itself was deleted.
 *
 * Sixteenth batch (.311): >= guard (1349), non-closing version.
 */
class M3EBigImportPick308Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog309Continuous() {
        assertEquals(312, Changelog.ENTRIES.size)
        assertEquals("1.0.311", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.311, no gaps.
        assertEquals(
            (0..311).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.310", Changelog.previous().first().version)
        assertEquals(311, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1333Keys() {
        // 1333 (v1.0.307) + 4 new v1.0.308 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Sixteenth batch (.311): >= guard (1349), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1349)
    }

    @Test
    fun entry308RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.308" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十二版：大图导入与多码点选再验第二轮"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十五批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 309 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, forty-second version: the big-picture import and multi-code picker re-verification, second round — the 4096 source cap identical across all three entries, tile rescue (2048 / 320) only after the single chain misses, noise codes kept out of tiling, and the picker layer with a 48dp touch box and a 36dp green disc shared by all three entries, each checked item by item; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No production changes: all four faces check out — 6000x4000 decodes to 4096x2730, 4096x2731 is exactly six tiles with full coverage, mixed pictures offer only standard-code markers, and single-code pictures go straight to the result with no wait; the picker and freeze layers carry no entrance stagger and count spacing only once.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Fifteenth batch, second leg: v1.0.308, the big-picture import and multi-code picker re-check, second round, has shipped; the table guard stays at >= (1337), exact equality is pinned only in the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 309 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1337 keys; all 2171 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.308 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .308 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.308" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.308 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .307 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.307" }
        assertTrue(prev.sections[0].lines[3].contains("308 條"))
        assertTrue(prev.sections[0].lines[3].contains("1333 條"))
        assertTrue(prev.sections[0].lines[3].contains("2163 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry308ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.308" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.308" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.308 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry307RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.307" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 308 條"))
        assertTrue(line.contains("譯表 1333 條"))
        assertTrue(line.contains("全量測試 2163 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十一版"))
        // The fifteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg307 = Changelog.ENTRIES.first { it.version == "1.0.307" }
        assertTrue(leg307.sections[0].lines[3].contains("308 條"))
        assertTrue(leg307.sections[0].lines[3].contains("1333 條"))
        assertTrue(leg307.sections[0].lines[3].contains("2163 例"))
        val leg306 = Changelog.ENTRIES.first { it.version == "1.0.306" }
        assertTrue(leg306.sections[0].lines[3].contains("307 條"))
        assertTrue(leg306.sections[0].lines[3].contains("1329 條"))
        assertTrue(leg306.sections[0].lines[3].contains("2155 例"))
        val leg305 = Changelog.ENTRIES.first { it.version == "1.0.305" }
        assertTrue(leg305.sections[0].lines[3].contains("306 條"))
        assertTrue(leg305.sections[0].lines[3].contains("1325 條"))
        assertTrue(leg305.sections[0].lines[3].contains("2147 例"))
    }

    // ---------- the .308 face: import cap, tiles, routing ----------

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
        // --- Source-cap boundary values (second-round probes).
        assertEquals(4096 to 2999, GalleryImportLogic.sourceDecodeSize(4097, 3000))
        assertEquals(2999 to 4096, GalleryImportLogic.sourceDecodeSize(3000, 4097))
        assertEquals(4096 to 4096, GalleryImportLogic.sourceDecodeSize(4096, 4096))
        assertEquals(4096 to 50, GalleryImportLogic.sourceDecodeSize(8192, 100))
        assertEquals(0 to 100, GalleryImportLogic.sourceDecodeSize(0, 100))
        assertEquals(100 to 0, GalleryImportLogic.sourceDecodeSize(100, 0))
        // --- The engine downscale cap is a separate 1600 top.
        assertEquals(1600 to 1066, ImportScaleLogic.importSize(6000, 4000))
        assertEquals(1066 to 1600, ImportScaleLogic.importSize(4000, 6000))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(1600, 1200))
        assertEquals(1600, ImportScaleLogic.MAX_DIM)
        // --- Tile rescue opens only above the 1600 downscale cap.
        assertFalse(TileRescue.needed(1600, 1200))
        assertFalse(TileRescue.needed(800, 1600))
        assertFalse(TileRescue.needed(1600, 1600))
        assertTrue(TileRescue.needed(1601, 1600))
        assertTrue(TileRescue.needed(1600, 1601))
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
        // --- Second-round exactness: origins and full squares.
        // x origins 0 / 1728 / 2048, y origins 0 / 683; since
        // 2731 - 683 == 2048, every tile is a full 2048x2048
        // square and the last tile is flush with both far edges.
        assertEquals(setOf(0, 1728, 2048), rects.map { it.x }.toSet())
        assertEquals(setOf(0, 683), rects.map { it.y }.toSet())
        for (r in rects) {
            assertEquals(TileRescue.Rect(r.x, r.y, 2048, 2048), r)
        }
        assertEquals(4096, rects.maxOf { it.x + it.width })
        assertEquals(2731, rects.maxOf { it.y + it.height })
        // --- A code up to 320px across always fits one tile whole.
        fun fitsWhole(x0: Int, y0: Int, size: Int) = rects.any { r ->
            x0 >= r.x && x0 + size <= r.x + r.width &&
                y0 >= r.y && y0 + size <= r.y + r.height
        }
        var x0 = 0
        while (x0 <= 4096 - 320) {
            assertTrue("320px code at x=$x0 fits no tile whole", fitsWhole(x0, 0, 320))
            x0 += 1
        }
        var y0 = 0
        while (y0 <= 2731 - 320) {
            assertTrue("320px code at y=$y0 fits no tile whole", fitsWhole(0, y0, 320))
            y0 += 1
        }
        assertTrue(fitsWhole(1700, 100, 320))
        assertTrue(fitsWhole(1900, 100, 320))
        assertFalse(fitsWhole(0, 100, 2049))
        // --- A picture no bigger than one tile is one tile.
        assertEquals(
            listOf(TileRescue.Rect(0, 0, 100, 100)),
            TileRescue.rects(100, 100)
        )
        assertTrue(TileRescue.rects(0, 100).isEmpty())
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
        // --- Second-round: the second tile's origin maps too.
        val tile2 = TileRescue.Rect(2048, 683, 2048, 2048)
        val (dx2, dy2) = TileRescue.mapPoint(0f, 0f, tile2, 4096, 2731, 1600, 1066)
        assertTrue(abs(dx2 - 800f) < 0.01f)
        assertTrue(abs(dy2 - 266.6f) < 0.1f)
        // --- FreezeGeometry centreOf: mean of the points, and
        // the frame centre when a code reports no points.
        val (cx, cy) = FreezeGeometry.centerOf(
            listOf(0f to 0f, 100f to 0f, 0f to 200f, 100f to 200f), 400, 400
        )
        assertTrue(abs(cx - 50f) < 0.01f)
        assertTrue(abs(cy - 100f) < 0.01f)
        val (fx, fy) = FreezeGeometry.centerOf(emptyList(), 400, 400)
        assertTrue(abs(fx - 200f) < 0.01f)
        assertTrue(abs(fy - 200f) < 0.01f)
        // --- Fit-centre mapping is the identity when the
        // picture and the container share one size.
        val (px, py) = FreezeGeometry.imageToContainerFit(
            800f, 533f, 1600, 1066, 1600f, 1066f
        )
        assertTrue(abs(px - 800f) < 0.01f)
        assertTrue(abs(py - 533f) < 0.01f)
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
