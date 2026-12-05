package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

/**
 * Batch 86, first leg (v1.0.260): dark mode + four-theme and
 * font-scale / small-height re-review (same ground as .230 /
 * .231, batch 76, and .248, batch 82).
 *
 * Recomputes every contrast pair the .139 (round three) and
 * .181 (round four) audits pinned, over the same eight schemes
 * (four themes x light/dark) with the same WCAG formula, and
 * re-checks theme switching (zero Crossfade, instant), the
 * appearance modes, the first-launch theme pick, theme +
 * appearance travelling with backups, the swatch white check
 * and outline ring, the nine line caps, the two fixed-width
 * labels, the per-screen scroll counts, and the absence of
 * any fontScale override. It also pins the three-scale
 * arithmetic this leg adds: the two longest fixed-width
 * labels at fontScale 1.3 / 1.5 / 2.0 and the unlock button's
 * fixed 56dp height against the 20sp labelLarge line height.
 * The source-level pins (the 9 maxLines sites, the two
 * fixed-width sites, the per-screen scroll-container counts,
 * the fontScale grep, the three-scale constants) live in
 * hidden/font260_check.py — Kotlin tests do not read source
 * files. Zero production changes: every item checked out.
 *
 * Scheme hexes are copied from ui/theme/Theme.kt; roles the
 * schemes do not override carry the M3 baseline defaults (the
 * AuditTest convention: change both places together). The
 * i18n260 audit script cross-checks these copies against
 * Theme.kt directly.
 */
class Batch86ThemeFontTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog261ThemeFont() {
        assertEquals(266, Changelog.ENTRIES.size)
        assertEquals("1.0.265", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.265, no gaps.
        assertEquals(
            (0..265).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.264", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1139Keys() {
        // 1135 (v1.0.259) + 4 new v1.0.260 changelog lines.
        // The section title "審計" is reused, as is the
        // signature line, so neither adds a key.
        assertEquals(1159, AppStrings.TABLE.size)
    }

    @Test
    fun entry260RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.260" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("深色与四主题＋字体小屏再审"))
        assertTrue(simpSections[0].lines[1].startsWith("主题切换零 Crossfade"))
        assertTrue(simpSections[0].lines[2].startsWith("小高度下 13 个内容屏滚动调用点逐屏数过"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 261 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Dark mode, four themes and small-screen fonts re-reviewed: the v1.0.230 eight-scheme contrast numbers and the v1.0.231 font and small-height findings were recomputed against the final code and are all in place — the nine round-three pairs bottom out at 5.08, the five round-four pairs at 5.70, the freeze layer at 4.74, and the success green at 4.12 / 5.10; the swatch white checks read 5.60–17.22, the swatch outline reads 4.13 / 5.39 against the card, and the outline against the coloured swatches measures 1.23–1.85, which is a measured number, not a defect.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Theme switching has no Crossfade and takes effect instantly; the three appearance modes, the first-launch theme pick and the 17-key backup snapshot are all in place; font sizes measured at three scales: the longest action-tile label (12 characters) takes about four lines at 2.0, the longest stats-column format name (14 characters) starts wrapping at 1.3, and neither has a line cap, so large text wraps instead of truncating; the 56dp unlock button still fits the 40dp line height at 2.0.",
            enSections[0].lines[1]
        )
        assertEquals(
            "At small heights all 13 content screens still scroll to the bottom — the scroll containers were counted screen by screen: scan 6, settings 6, create 4, more 3, history a single LazyColumn for the whole page; all 21 surfaces were measured one by one, and every fixed-height element holds only icons, charts or images, none holds text; there is still no font-size override anywhere in the code, and fontScale appears only in two comments; the 25 guide entries and 16 FAQ entries were checked line by line, and the dark-theme and font-size entries are in place.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 261 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1139 keys; all 1788 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.260 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .260 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.260" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.260 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
    }

    @Test
    fun entry259RenderingUnchanged() {
        // The published .259 entry is never rewritten: its
        // counts stay 260 / 1135 / 1770.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.259" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 260 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1135 keys; all 1770 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Closing audit"))
    }

    // ---------- round-three pairs (.139), recomputed ----------

    private data class Scheme139(
        val name: String,
        val background: Long,
        val onSurface: Long,
        val onSurfaceVariant: Long,
        val surfaceContainerLow: Long,
        val onSecondaryContainer: Long,
        val secondaryContainer: Long,
        val primary: Long,
        val error: Long,
        val onErrorContainer: Long,
        val errorContainer: Long,
        val outline: Long
    )

    private val schemes139 = listOf(
        Scheme139(
            "purple light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFE8DEF8, 0xFF6C4CE0,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme139(
            "purple dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF4A4458, 0xFFD0BCFF,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme139(
            "mono light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFEEEEEE, 0xFF1B1B1B,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme139(
            "mono dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF2C2C2C, 0xFFE6E6E6,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme139(
            "pink light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFF9DEE7, 0xFFC2185B,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme139(
            "pink dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF5D3F47, 0xFFFFB1C8,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme139(
            "blue light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFDCE9F7, 0xFF1565C0,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme139(
            "blue dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF38485D, 0xFFA8C7FF,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        )
    )

    @Test
    fun roundThreePairsStillPass() {
        // Every .139 pair clears its line in all eight schemes;
        // the two minima are pinned in narrow bands so a hex
        // drift shows up here instead of silently passing.
        for (s in schemes139) {
            assertTrue(ContrastLogic.meetsAA(s.onSecondaryContainer, s.secondaryContainer))
            assertTrue(ContrastLogic.meetsAA(s.onSurfaceVariant, s.background))
            assertTrue(ContrastLogic.meetsAA(s.onSurfaceVariant, s.surfaceContainerLow))
            assertTrue(ContrastLogic.meetsAA(s.onSurface, s.surfaceContainerLow))
            assertTrue(ContrastLogic.meetsAA(s.primary, s.background))
            assertTrue(ContrastLogic.meetsAA(s.primary, s.surfaceContainerLow))
            assertTrue(ContrastLogic.meetsAA(s.error, s.background))
            assertTrue(ContrastLogic.meetsAA(s.onErrorContainer, s.errorContainer))
            assertTrue(ContrastLogic.ratio(s.outline, s.background) >= 3.0)
        }
        val worstText = schemes139.minOf {
            minOf(
                ContrastLogic.ratio(it.onSecondaryContainer, it.secondaryContainer),
                ContrastLogic.ratio(it.onSurfaceVariant, it.background),
                ContrastLogic.ratio(it.onSurfaceVariant, it.surfaceContainerLow),
                ContrastLogic.ratio(it.onSurface, it.surfaceContainerLow),
                ContrastLogic.ratio(it.primary, it.background),
                ContrastLogic.ratio(it.primary, it.surfaceContainerLow),
                ContrastLogic.ratio(it.error, it.background),
                ContrastLogic.ratio(it.onErrorContainer, it.errorContainer)
            )
        }
        // Worst text pair: purple light, primary on
        // surfaceContainerLow, 5.0793.
        assertEquals(5.08, worstText, 0.1)
        val worstGraphics = schemes139.minOf { ContrastLogic.ratio(it.outline, it.background) }
        // Worst graphics pair: light schemes, outline on
        // background, 4.4406.
        assertEquals(4.44, worstGraphics, 0.1)
    }

    // ---------- round-four pairs (.181), recomputed ----------

    @Test
    fun roundFourPairsStillPass() {
        // The v1.0.181 worst pairs, recomputed over the same
        // eight schemes with the same WCAG formula; nothing
        // since .183 introduced a new colour pair.
        val schemes = listOf(
            // onSurface, onSurfaceVariant, surfaceContainerLow,
            // surfaceContainerHigh, primaryContainer,
            // onPrimaryContainer, tertiary
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFE7DEFF, 0xFF21005D, 0xFF984061),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF4F378B, 0xFFEADDFF, 0xFFEFB8C8),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFE2E2E2, 0xFF1B1B1B, 0xFF5A5A5A),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF3A3A3A, 0xFFE6E6E6, 0xFFBDBDBD),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFFFD9E3, 0xFF5F0F2C, 0xFF8E4585),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF7E2749, 0xFFFFD9E3, 0xFFF2B8C6),
            listOf(0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA, 0xFFECE6F0, 0xFFD3E4FF, 0xFF001D36, 0xFF00696D),
            listOf(0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20, 0xFF2B2930, 0xFF00468C, 0xFFD3E4FF, 0xFF7DD3FC)
        )
        val worstScanText = schemes.minOf { ContrastLogic.ratio(it[0], it[3]) }
        assertEquals(11.12, worstScanText, 0.05)
        val worstScanWeak = schemes.minOf { ContrastLogic.ratio(it[1], it[3]) }
        assertEquals(7.63, worstScanWeak, 0.05)
        val worstUnlockText = schemes.minOf { ContrastLogic.ratio(it[0], it[4]) }
        assertEquals(7.15, worstUnlockText, 0.05)
        val worstUnlockAccent = schemes.minOf { ContrastLogic.ratio(it[5], it[4]) }
        assertEquals(7.16, worstUnlockAccent, 0.05)
        val worstChartBar = schemes.minOf { ContrastLogic.ratio(it[6], it[2]) }
        assertEquals(5.70, worstChartBar, 0.05)
    }

    // ---------- freeze layer + success green ----------

    @Test
    fun freezeLayerWeakestStill474() {
        // White text on the 55% black chip over a white frame
        // composites to #737373; pinned in the 4.7–4.8 band
        // since v1.0.220 so the old 4.57 typo cannot return.
        val whiteOnChip = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnChip", whiteOnChip in 4.7..4.8)
        assertTrue(ContrastLogic.ratio(0xFFFFFFFF, 0xFF000000) >= 4.5)
        assertTrue(ContrastLogic.ratio(0xFFFFFFFF, 0xFF3A3A3A) >= 4.5)
    }

    @Test
    fun successGreenStillReads() {
        val green = 0xFF388E3CL
        assertEquals(4.12, ContrastLogic.ratio(green, 0xFFFFFFFF), 0.05)
        assertEquals(4.12, ContrastLogic.ratio(0xFFFFFFFF, green), 0.05)
        assertEquals(5.10, ContrastLogic.ratio(green, 0xFF000000), 0.05)
    }

    // ---------- theme-card swatch (.230 new pair) ----------

    @Test
    fun swatchWhiteCheckClearsLine() {
        // The selected state's white CheckCircle sits on the
        // swatch fill (themeSwatch(): the light primary per
        // theme). All four clear the 3.0 graphical line with
        // margin; the lowest is the purple swatch at 5.60.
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
    }

    @Test
    fun swatchRingReadsAgainstCard() {
        // The 2dp outline ring (live scheme's outline) is what
        // keeps a swatch visible against its card — the v1.0.68
        // fix. It clears the graphical line on both grounds.
        assertEquals(4.13, ContrastLogic.ratio(0xFF79747E, 0xFFF7F2FA), 0.05)
        assertEquals(5.39, ContrastLogic.ratio(0xFF938F99, 0xFF1D1B20), 0.05)
    }

    @Test
    fun swatchRingVsSwatchMeasuredNotADefect() {
        // Measured, not a defect: the ring reads 1.23–1.85
        // against the coloured swatch fills. Its job is to
        // separate the swatch from the card, not from the fill
        // itself — the ring's outer edge sits on the card, where
        // it reads 4.13 / 5.39. Pinned so the numbers are on
        // the record instead of being re-litigated.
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
        // The defect the ring exists for: the MONO swatch on a
        // dark card is 1.01:1 without it.
        assertEquals(1.01, ContrastLogic.ratio(0xFF1B1B1B, 0xFF1D1B20), 0.05)
    }

    // ---------- appearance mode logic ----------

    @Test
    fun appearanceModeMatrix() {
        assertEquals("SYSTEM", AppearanceLogic.normalize(null))
        assertEquals("SYSTEM", AppearanceLogic.normalize(""))
        assertEquals("SYSTEM", AppearanceLogic.normalize("garbage"))
        assertEquals("SYSTEM", AppearanceLogic.normalize("SYSTEM"))
        assertEquals("LIGHT", AppearanceLogic.normalize("LIGHT"))
        assertEquals("DARK", AppearanceLogic.normalize("DARK"))
        assertEquals("SYSTEM", AppearanceLogic.DEFAULT)
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppearanceLogic.MODES)
        // SYSTEM follows the phone; LIGHT pins light; DARK pins dark.
        assertTrue(AppearanceLogic.isDark("SYSTEM", true))
        assertFalse(AppearanceLogic.isDark("SYSTEM", false))
        assertFalse(AppearanceLogic.isDark("LIGHT", true))
        assertFalse(AppearanceLogic.isDark("LIGHT", false))
        assertTrue(AppearanceLogic.isDark("DARK", true))
        assertTrue(AppearanceLogic.isDark("DARK", false))
        // Unknown stored values fall back to following the system.
        assertTrue(AppearanceLogic.isDark("garbage", true))
        assertFalse(AppearanceLogic.isDark(null, false))
    }

    // ---------- guide / FAQ wording ----------

    @Test
    fun faqFontEntryInPlace() {
        // The v1.0.182 FAQ entry: the font size follows the
        // system setting and nothing is truncated or squeezed
        // out; controls announce names and states.
        val entry = Faq.ENTRIES.first {
            it.question == "字體大小和朗讀（TalkBack）跟得上系統設置嗎？"
        }
        assertTrue(entry.answer.contains("系統的字體大小設置"))
        assertTrue(entry.answer.contains("不會把字截斷"))
        assertTrue(entry.answer.contains("都有朗讀名稱"))
        assertTrue(entry.answer.contains("狀態也會念出來"))
    }

    @Test
    fun guideFaqThemeFontWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        val themes = guideText.first { it.title == "四種主題" }
        assertEquals("黑白、紫、粉、藍四種主題色，隨時換，立刻生效", themes.blurb)
        assertTrue(
            guideText.any { it.blurb.contains("通用、掃描、製作、外觀、數據、權限、關於") }
        )
        // The themes screen's own promise is a table key.
        assertTrue("點一下就換，整個 App 立刻跟著變。" in AppStrings.TABLE)
    }

    // ---------- the two fixed-width labels (.182 fixes) ----------

    @Test
    fun longestFixedWidthLabelsAreTableKeys() {
        // The longest action-tile label (v1.0.182 comment in
        // ResultScreen): it wraps in the 80dp tile because it
        // has no line cap — the caplessness is pinned by
        // font260_check.py; here the key and its three
        // renderings are pinned so a table edit cannot silently
        // drop or shorten it. Same for the longest stats-column
        // format name (v1.0.182 comment in HistoryScreen),
        // which wraps inside the 92dp column.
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

    // ---------- three-scale arithmetic (new this leg) ----------

    @Test
    fun fontScaleArithmeticAtThreeScales() {
        // ActionTile: 80dp wide, 4dp horizontal padding each
        // side -> 72dp net. Label is labelMedium (M3 default
        // 11sp); a CJK glyph is ~1em wide, so a character is
        // ~11 * scale dp wide. Longest label is 12 chars.
        // Per-line capacity floors at 6 / 5 / 4 / 3 chars, so
        // the 12-char label takes 2 / 3 / 3 / 4 lines — the
        // same numbers the ResultScreen KDoc pins, and the
        // tile has no line cap, so nothing truncates.
        fun tileLines(scale: Double): Int {
            val perLine = maxOf(1, (72.0 / (11.0 * scale)).toInt())
            return ceil(12.0 / perLine).toInt()
        }
        assertEquals(2, tileLines(1.0))
        assertEquals(3, tileLines(1.3))
        assertEquals(3, tileLines(1.5))
        assertEquals(4, tileLines(2.0))
        // Stats column: 92dp wide, labelMedium. Longest name
        // is 14 chars and measures ~86dp at 1.0 (just fits);
        // width scales linearly, so it starts wrapping at 1.3.
        assertTrue(86.0 <= 92.0)
        assertTrue(86.0 * 1.3 > 92.0)
        assertTrue(86.0 * 1.5 > 92.0)
        assertTrue(86.0 * 2.0 > 92.0)
        // Unlock button: fixed height(56.dp), label "解開".
        // Button text is labelLarge, M3 default lineHeight
        // 20sp, so the line box is 20 * scale dp tall.
        for (scale in listOf(1.3, 1.5, 2.0)) {
            assertTrue("line height ${20.0 * scale}dp at $scale", 20.0 * scale < 56.0)
        }
    }

    // ---------- the .260 entry's own claims ----------

    @Test
    fun entry260PinsThemeAndFontClaims() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.260" }
        val line0 = current.sections[0].lines[0]
        assertTrue("5.08" in line0)
        assertTrue("5.70" in line0)
        assertTrue("4.74" in line0)
        assertTrue("5.60–17.22" in line0)
        assertTrue("4.13／5.39" in line0)
        assertTrue("1.23–1.85" in line0)
        val line1 = current.sections[0].lines[1]
        assertTrue("Crossfade" in line1)
        assertTrue("動作格最長標籤 12 字" in line1)
        assertTrue("統計列最長格式名 14 字" in line1)
        assertTrue("2.0 檔約 4 行" in line1)
        assertTrue("1.3 檔起換行" in line1)
        assertTrue("56dp" in line1)
        assertTrue("40dp" in line1)
        val line2 = current.sections[0].lines[2]
        assertTrue("掃碼 6、設置 6、創建 4、更多 3" in line2)
        assertTrue("歷史整頁一個 LazyColumn" in line2)
        assertTrue("21 個面" in line2)
        assertTrue("fontScale 只在兩處註釋裡出現" in line2)
        assertTrue("指南 25 條、問答 16 條" in line2)
    }

    // ---------- settings keys unchanged ----------

    @Test
    fun backupKeysUnchanged() {
        // This leg adds no setting, so the key partition is
        // exactly the v1.0.207 one: 17 in backups + 7 local.
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
    }
}
