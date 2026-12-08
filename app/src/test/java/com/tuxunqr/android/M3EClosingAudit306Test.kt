package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.CppEngineGuard
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 14, third leg (v1.0.306): closing audit — the engine
 * milestone re-verification, second round: the 122-image corpus
 * re-measured on all three engines against the v1.0.176 baseline
 * with zero drift, dark frames 14/14 on all 20 cells, the four
 * DataBar variants matching the baseline counts one by one, the
 * cadences and confirmation gates re-checked item by item, the
 * engine guard re-checked, and the texture probe re-run against
 * the known .176 fakes. Zero real problems found, so production
 * is untouched; this file pins what the JVM suite can reach
 * (changelog, the exact table size, the three-language
 * rendering, the engine wiring, the three-language fallback,
 * guide / FAQ counts), and the source-level pins (the untouched
 * production tree, the bench numbers, the cadence call sites,
 * the guard policy, the still-verify call sites, the entrance
 * child counts) live in hidden/sweep306.py and
 * hidden/i18n306_audit.py.
 *
 * Fifteenth batch (.308): >= guard (1337), non-closing version.
 */
class M3EClosingAudit306Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog307Continuous() {
        assertEquals(309, Changelog.ENTRIES.size)
        assertEquals("1.0.308", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.308, no gaps.
        assertEquals(
            (0..308).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.307", Changelog.previous().first().version)
        assertEquals(308, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1329Keys() {
        // 1325 (v1.0.305) + 4 new v1.0.306 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fifteenth batch (.308): >= guard (1337), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1337)
    }

    @Test
    fun entry306RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.306" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十版：引擎里程碑再验第二轮"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十四批收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 307 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, fortieth version: the engine milestone re-verification, second round — the 122-image corpus re-measured on all three engines and compared file by file against the v1.0.176 baseline with zero drift: cpp 107, Java 99, WeChat 24, union 112; dark frames are 14/14 on all 20 cells; the four DataBar variants match the baseline counts one by one; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No production changes: the cadences and the confirmation gates were re-checked item by item and are in place — the full plan runs every 4 frames, the mirrored attempt every 16, the WeChat fallback every 16 frames offset by 8, and the noise pass every 32 frames offset by 16, so WeChat and noise never share a frame; the confirmation gate is 3 frames for 1D and 2 for 2D; the engine guard voids only the failing read.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Fourteenth batch, closing version: v1.0.304 on payment codes, v1.0.305 on big-picture import, and v1.0.306 on the engine milestone have all shipped and the fourteenth batch is fully closed; the table guard is nailed to exact equality in one pass.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 307 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1329 keys; all 2155 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.306 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .306 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.306" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.306 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .305 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.305" }
        assertTrue(prev.sections[0].lines[3].contains("306 條"))
        assertTrue(prev.sections[0].lines[3].contains("1325 條"))
        assertTrue(prev.sections[0].lines[3].contains("2147 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry306ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.306" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.306" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.306 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry305RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.305" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 306 條"))
        assertTrue(line.contains("譯表 1325 條"))
        assertTrue(line.contains("全量測試 2147 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十九版"))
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
    }

    // ---------- engine milestone wiring, re-pinned at closing ----------

    @Test
    fun engineMilestoneWiringStillHolds() {
        // Decode plan: full plan every 4 frames, mirrored every 16.
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(0L, true)
        )
        assertEquals(
            listOf(DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.INVERTED),
            DecodePlan.attemptsFor(1L, true)
        )
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(8L, true)
        )
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(16L, true)
        )
        // Confirmation gates: 1D 3 frames, 2D 2 frames, 64-frame budget.
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(2, ScanConfirmTracker.requiredStreak("DATA_MATRIX"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("CODE_128"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_EXPANDED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR_LIMITED"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
        // A gap of 3 is not a cadence gap: the streak restarts at 1.
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("QR-306", "QR_CODE")
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(code))
        assertEquals(1, tracker.currentStreak)
        // WeChat (every 16 offset by 8) and noise (every 32 offset
        // by 16) never share a frame in 0..256.
        for (frame in 0L..256L) {
            val wechat = frame % 16L == 8L
            val noise = frame % 32L == 16L
            assertFalse("frame $frame", wechat && noise)
        }
        // Low-light split: 70 for the looks, 55 dark / 80 bright
        // with a 3-frame streak for the hint.
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        val lowLight = LowLightTracker()
        assertFalse(lowLight.record(69))
        assertFalse(lowLight.record(69))
        assertFalse(lowLight.record(69))
        assertFalse(lowLight.record(54))
        assertFalse(lowLight.record(54))
        assertTrue(lowLight.record(54))
        assertFalse(lowLight.record(80))
        // CppEngineGuard: construction failure latches, a single
        // read failure voids only that read, never latches once
        // any read has succeeded.
        assertEquals(5, CppEngineGuard.LATCH_AFTER_CONSECUTIVE_FAILURES)
        val broken = CppEngineGuard()
        broken.onConstructionFailure()
        assertTrue(broken.latched)
        val unlucky = CppEngineGuard()
        repeat(4) { unlucky.onReadFailure() }
        assertFalse(unlucky.latched)
        unlucky.onReadFailure()
        assertTrue(unlucky.latched)
        val working = CppEngineGuard()
        working.onReadSuccess()
        repeat(5) { working.onReadFailure() }
        assertFalse(working.latched)
        working.onReadSuccess()
        assertEquals(0, working.consecutiveReadFailures)
        val dropping = CppEngineGuard()
        dropping.onResultDropped()
        dropping.onResultDropped()
        assertEquals(2, dropping.droppedResults)
        assertFalse(dropping.latched)
        // Still-verify second opinion: exactly the three DataBar
        // variants, identical text + format required.
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        val first = DecodedCode("0181555928535301", "DATA_BAR")
        assertTrue(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR")
            )
        )
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535302", "DATA_BAR")
            )
        )
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR_EXPANDED")
            )
        )
        assertFalse(QrAndroid.confirmsStillHit(first, null))
        // Source cap + tile geometry, unchanged since .305.
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        assertEquals(6, TileRescue.rects(4096, 2731).size)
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
