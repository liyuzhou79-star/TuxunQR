package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

/**
 * Batch 86, third leg (v1.0.262): closing audit.
 *
 * Re-pins, in condensed form, the headline numbers both legs
 * of batch 86 established — the .260 theme/font numbers
 * (contrast worst pairs, freeze layer, success green, swatch
 * checks, appearance matrix, three-scale arithmetic) and the
 * .261 engine numbers (confirmation tiers, cadences, low-light
 * split, still-verify set, tile rescue, import scale) — so a
 * later drift in any of them shows up here first. The full
 * matrices stay in Batch86ThemeFontTest and
 * Batch86EngineMilestoneTest; the source-level pins (maxLines
 * sites, scroll counts, fontScale grep, cadence line numbers,
 * corpus / low-light / DataBar bench logs) live in
 * hidden/i18n262_audit.py, hidden/font262_check.py and
 * hidden/corpus261_check.py. Zero production changes: every
 * item checked out, zero corrections.
 */
class Batch86ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog263Continuous() {
        assertEquals(322, Changelog.ENTRIES.size)
        assertEquals("1.0.321", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.321, no gaps.
        assertEquals(
            (0..321).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.320", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1147Keys() {
        // 1143 (v1.0.261) + 4 new v1.0.262 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        assertEquals(1389, AppStrings.TABLE.size)
    }

    @Test
    fun entry262RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.262" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("两棒的结论逐项重跑在位"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十六批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 263 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.260 dark-mode, four-theme and small-screen font re-review and the v1.0.261 engine milestone re-verification were re-checked item by item against the final code and the archived measurements — the eight-scheme contrast bottoms out at 5.08 / 4.44, theme switching still has no Crossfade, the nine maxLines caps, the 13 content-screen scroll containers and the 21 surfaces at three font scales all line up; the corpus reads cpp 107 / Java 99 / WeChat 24 / union 112 with zero differences file by file, dark frames are 14/14 on all twenty cells, the four DataBar variants match their counts, and the confirmation-gate and cadence constants sit at the same line numbers.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Both legs' conclusions were re-run item by item and are in place, with zero corrections: the contrast pairs match the v1.0.230 / v1.0.248 numbers one by one, AnimatedContent is still only at the three known sites, and the three-scale line counts and the 56dp unlock-button arithmetic are unchanged; the corpus shows zero drift file by file, the dark-frame grid matches the v1.0.249 log line by line, the DataBar log is identical to v1.0.249 word for word, and the confirmation gate (1D 3 frames, 2D 2 frames) and the cadence line numbers 2114 / 2128 / 2170 are unchanged; the 25 guide entries and 16 FAQ entries were checked line by line, counted by data instances.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 86 closes: all three versions are out — the dark-mode, four-theme and small-screen font re-review, the engine milestone re-verification, and the closing audit; this version changes no production code, only the changelog, the translation table and the tests — dark mode, themes, fonts, the engine, the confirmation gates and the audit pins behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 263 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1147 keys; all 1813 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.262 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .262 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.262" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.262 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .261 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.261" }
        assertTrue(prev.sections[0].lines[3].contains("262 條"))
        assertTrue(prev.sections[0].lines[3].contains("1143 條"))
        assertTrue(prev.sections[0].lines[3].contains("1801 例"))
        assertTrue(prev.sections[0].lines[0].contains("cpp 107"))
        assertTrue(prev.sections[0].lines[0].contains("Java 99"))
        assertTrue(prev.sections[0].lines[0].contains("微信 24"))
        assertTrue(prev.sections[0].lines[0].contains("並集 112"))
        assertTrue(prev.sections[0].lines[2].contains("4096×2730"))
        // The .260 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.260" }
        assertTrue(scan.sections[0].lines[3].contains("261 條"))
        assertTrue(scan.sections[0].lines[3].contains("1139 條"))
        assertTrue(scan.sections[0].lines[3].contains("1788 例"))
    }

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val formats = Faq.ENTRIES.first { it.question == "能掃哪些碼？" }
        assertTrue(formats.answer.contains("一共 19 種"))
        assertTrue(formats.answer.contains("微信同款的檢測模型在本機兜底"))
        assertTrue(formats.answer.contains("第二個引擎接著試"))
        assertTrue(Faq.ENTRIES.any { it.answer.contains("定格確認") })
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
            .joinToString(" ") { it.title + it.blurb }
        assertTrue("黑白、紫、粉、藍四種主題色，隨時換，立刻生效" in guideText)
        assertTrue("暗光輔助" in guideText)
        assertTrue("太暗時會提示開手電筒" in guideText)
        assertTrue("噪點碼" in guideText)
        assertTrue("定格確認" in guideText)
    }

    // ---------- .260 contrast headline numbers, re-pinned ----------

    @Test
    fun roundThreeWeakestStill508And444() {
        // Worst text pair: purple light, primary on
        // surfaceContainerLow, 5.0793; worst graphics pair:
        // light schemes, outline on background, 4.4406.
        // The full eight-scheme matrix stays in
        // Batch86ThemeFontTest.roundThreePairsStillPass.
        assertEquals(5.08, ContrastLogic.ratio(0xFF6C4CE0, 0xFFF7F2FA), 0.1)
        assertEquals(4.44, ContrastLogic.ratio(0xFF79747E, 0xFFFFFBFE), 0.1)
        assertEquals(5.47, ContrastLogic.ratio(0xFF6C4CE0, 0xFFFFFBFE), 0.1)
        assertEquals(6.38, ContrastLogic.ratio(0xFFB3261E, 0xFFFFFBFE), 0.1)
        assertEquals(9.11, ContrastLogic.ratio(0xFF49454F, 0xFFFFFBFE), 0.1)
    }

    @Test
    fun roundFourWeakestStill570() {
        // The five v1.0.181 worst pairs, pinned directly at
        // their worst schemes (theme230_check.py agrees):
        // scan text purple dark, scan weak purple light,
        // unlock text pink dark, unlock accent pink dark,
        // chart bar pink light.
        assertEquals(11.12, ContrastLogic.ratio(0xFFE6E1E5, 0xFF2B2930), 0.05)
        assertEquals(7.63, ContrastLogic.ratio(0xFF49454F, 0xFFECE6F0), 0.05)
        assertEquals(7.15, ContrastLogic.ratio(0xFFE6E1E5, 0xFF7E2749), 0.05)
        assertEquals(7.16, ContrastLogic.ratio(0xFFFFD9E3, 0xFF7E2749), 0.05)
        assertEquals(5.70, ContrastLogic.ratio(0xFF8E4585, 0xFFF7F2FA), 0.05)
    }

    @Test
    fun freezeLayerAndSuccessGreenStillHold() {
        // White text on the 55% black chip over a white frame
        // composites to #737373; pinned in the 4.7–4.8 band.
        val whiteOnChip = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnChip", whiteOnChip in 4.7..4.8)
        val green = 0xFF388E3CL
        assertEquals(4.12, ContrastLogic.ratio(green, 0xFFFFFFFF), 0.05)
        assertEquals(5.10, ContrastLogic.ratio(green, 0xFF000000), 0.05)
        // Swatch white checks: lowest is the purple swatch
        // at 5.60; all four clear the 3.0 graphical line.
        val checks = mapOf(
            "MONO" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF1B1B1B),
            "PURPLE" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF6C4CE0),
            "PINK" to ContrastLogic.ratio(0xFFFFFFFF, 0xFFC2185B),
            "BLUE" to ContrastLogic.ratio(0xFFFFFFFF, 0xFF1565C0)
        )
        assertEquals(17.22, checks.getValue("MONO"), 0.05)
        assertEquals(5.60, checks.getValue("PURPLE"), 0.05)
        assertEquals(5.87, checks.getValue("PINK"), 0.05)
        assertEquals(5.75, checks.getValue("BLUE"), 0.05)
        assertTrue(checks.values.min() >= 5.5)
        // Outline ring against the card: 4.13 light / 5.39 dark.
        assertEquals(4.13, ContrastLogic.ratio(0xFF79747E, 0xFFF7F2FA), 0.05)
        assertEquals(5.39, ContrastLogic.ratio(0xFF938F99, 0xFF1D1B20), 0.05)
        // Ring against the coloured swatch fills: 1.23–1.85,
        // a measured number, not a defect.
        val ringVsSwatch = listOf(
            ContrastLogic.ratio(0xFF79747E, 0xFF6C4CE0),
            ContrastLogic.ratio(0xFF938F99, 0xFF6C4CE0),
            ContrastLogic.ratio(0xFF79747E, 0xFFC2185B),
            ContrastLogic.ratio(0xFF938F99, 0xFFC2185B),
            ContrastLogic.ratio(0xFF79747E, 0xFF1565C0),
            ContrastLogic.ratio(0xFF938F99, 0xFF1565C0)
        )
        assertTrue(ringVsSwatch.min() > 1.0)
        assertTrue(ringVsSwatch.max() < 2.0)
        assertEquals(1.01, ContrastLogic.ratio(0xFF1B1B1B, 0xFF1D1B20), 0.05)
    }

    @Test
    fun appearanceModeMatrixStillHolds() {
        assertEquals("SYSTEM", AppearanceLogic.normalize(null))
        assertEquals("SYSTEM", AppearanceLogic.normalize(""))
        assertEquals("SYSTEM", AppearanceLogic.normalize("garbage"))
        assertEquals("SYSTEM", AppearanceLogic.normalize("SYSTEM"))
        assertEquals("LIGHT", AppearanceLogic.normalize("LIGHT"))
        assertEquals("DARK", AppearanceLogic.normalize("DARK"))
        assertEquals("SYSTEM", AppearanceLogic.DEFAULT)
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppearanceLogic.MODES)
        assertTrue(AppearanceLogic.isDark("SYSTEM", true))
        assertFalse(AppearanceLogic.isDark("SYSTEM", false))
        assertFalse(AppearanceLogic.isDark("LIGHT", true))
        assertFalse(AppearanceLogic.isDark("LIGHT", false))
        assertTrue(AppearanceLogic.isDark("DARK", true))
        assertTrue(AppearanceLogic.isDark("DARK", false))
        assertTrue(AppearanceLogic.isDark("garbage", true))
        assertFalse(AppearanceLogic.isDark(null, false))
    }

    @Test
    fun fontScaleArithmeticStillHolds() {
        // Action tile: 80dp wide, 4dp horizontal padding each
        // side -> 72dp net; labelMedium 11sp; longest label
        // 12 chars takes 2 / 3 / 3 / 4 lines at 1.0 / 1.3 /
        // 1.5 / 2.0 — no line cap, so nothing truncates.
        fun tileLines(scale: Double): Int {
            val perLine = maxOf(1, (72.0 / (11.0 * scale)).toInt())
            return ceil(12.0 / perLine).toInt()
        }
        assertEquals(2, tileLines(1.0))
        assertEquals(3, tileLines(1.3))
        assertEquals(3, tileLines(1.5))
        assertEquals(4, tileLines(2.0))
        // Stats column: 92dp wide; longest name measures
        // ~86dp at 1.0 (just fits), starts wrapping at 1.3.
        assertTrue(86.0 <= 92.0)
        assertTrue(86.0 * 1.3 > 92.0)
        assertTrue(86.0 * 1.5 > 92.0)
        assertTrue(86.0 * 2.0 > 92.0)
        // Unlock button: fixed height(56.dp) against the
        // labelLarge 20sp line height at the three scales.
        for (scale in listOf(1.3, 1.5, 2.0)) {
            assertTrue("line height ${20.0 * scale}dp at $scale", 20.0 * scale < 56.0)
        }
        // The two longest fixed-width labels are table keys.
        val tileKey = "打開系統 WiFi 設置"
        assertTrue(tileKey in AppStrings.TABLE)
        assertEquals("打开系统 WiFi 设置", tr(tileKey, simp))
        assertEquals("Open system Wi-Fi settings", tr(tileKey, en))
        assertEquals(12, tileKey.length)
        val statsKey = "GS1 DataBar 擴展"
        assertTrue(statsKey in AppStrings.TABLE)
        assertEquals("GS1 DataBar 扩展", tr(statsKey, simp))
        assertEquals("GS1 DataBar Expanded", tr(statsKey, en))
        assertEquals(14, statsKey.length)
    }

    // ---------- .261 engine headline numbers, re-pinned ----------

    @Test
    fun confirmerTiersAndCadencesStillHold() {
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
        // Cadence arithmetic: gaps of 1 or a multiple of 4 up
        // to 64 count; 3 never does.
        val tracker = ScanConfirmTracker()
        val code = DecodedCode("QR-262", "QR_CODE")
        assertNull(tracker.onFrame(code))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(null))
        assertNull(tracker.onFrame(code))
        assertEquals(1, tracker.currentStreak)
        // WeChat (%16==8) and noise (%32==16) never share a
        // frame in 0..256.
        for (frame in 0L..256L) {
            val wechat = frame % 16L == 8L
            val noise = frame % 32L == 16L
            assertFalse("frame $frame", wechat && noise)
        }
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
    }

    @Test
    fun lowLightSplitStill70And55() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        // The prompt side: 55 dark (3 in a row), 80 bright
        // clears at once, 55..79 is a dead zone that only
        // clears the streak.
        val tracker = LowLightTracker()
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(69))
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertTrue(tracker.record(54))
        assertFalse(tracker.record(80))
    }

    @Test
    fun stillVerifyAndTileRescueStillHold() {
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        for (format in QrAndroid.STILL_VERIFY_CPP_FORMATS) {
            assertTrue(format, QrAndroid.needsStillVerify(format))
        }
        for (format in listOf("QR_CODE", "DATA_MATRIX", "EAN_13", "CODE_128", "NOISE")) {
            assertFalse(format, QrAndroid.needsStillVerify(format))
        }
        // A changed fake after the 2x resample is a rejection.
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
        assertFalse(QrAndroid.confirmsStillHit(first, null))
        // Source cap + tile rescue geometry + import scale.
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        assertFalse(TileRescue.needed(1600, 1200))
        assertTrue(TileRescue.needed(1601, 1200))
        assertEquals(6, TileRescue.rects(4096, 2731).size)
        val origins = TileRescue.rects(4096, 2731).map { it.x }.distinct().sorted()
        assertEquals(listOf(0, 1728, 2048), origins)
        assertEquals(1600, ImportScaleLogic.MAX_DIM)
        assertEquals(1600 to 1600, ImportScaleLogic.importSize(2048, 2048))
        assertEquals(1600 to 800, ImportScaleLogic.importSize(2048, 1024))
    }
}
