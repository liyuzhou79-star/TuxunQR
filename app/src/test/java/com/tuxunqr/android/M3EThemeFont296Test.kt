package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 11, second leg (v1.0.296): dark mode and four-theme
 * plus font and small-screen re-review.
 *
 * Recomputes every contrast pair the .139 (round three) and
 * .181 (round four) audits pinned, over the same eight schemes
 * (four themes x light/dark) with the same WCAG formula, and
 * re-checks the .182 / .231 font and small-height pins (13
 * maxLines sites, 7 singleLine inputs, the two fixed-width
 * labels, 54 scroll call sites), theme switching (zero
 * Crossfade, instant), the appearance modes, the two
 * interface-style routes, and the freeze / multi-code pick
 * layers. Zero production changes: every item checked out.
 *
 * Scheme hexes are copied from ui/theme/Theme.kt; roles the
 * schemes do not override carry the M3 baseline defaults (the
 * AuditTest convention: change both places together). The
 * i18n296 audit script cross-checks these copies against
 * Theme.kt directly, and font296_check.py pins the
 * source-level counts Kotlin tests cannot read.
 */
class M3EThemeFont296Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog297ThemeFont() {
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
    fun tableHasAtLeast1289Keys() {
        // 1285 (v1.0.295) + 4 new v1.0.296 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry296RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.296" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十版：深色与四主题＋字体小屏再审"))
        assertTrue(simpSections[0].lines[1].startsWith("字体三档逐页量算在位"))
        assertTrue(simpSections[0].lines[2].startsWith("主题切换仍零 Crossfade"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 297 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirtieth version: dark-mode and four-theme plus font and small-screen re-review — every key colour pair across the eight schemes was recomputed against the v1.0.139 / v1.0.181 / v1.0.230 baselines with zero drift: weakest text 5.08, weakest graphics 4.44, freeze layer 4.74, success green 4.12 / 5.10, theme-card white checks 17.22 / 5.60 / 5.87 / 5.75.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Font scales were re-measured page by page at three sizes: all 13 maxLines caps sit on user-content previews with ellipsis, all 7 singleLine sites are input fields, and the two fixed-width labels (action tiles and the stats column) still have no line cap; the 54 vertical scroll call sites each belong to a Classic / Expressive layout pair or a dialog sub-list, so every page still has a single scroll container.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Theme switching still has zero Crossfade and applies instantly by recomposition; the two interface-style option lists share the same order and the same callback; the freeze layer's three small text lines all carry the 55% black chip, and the multi-code pick layer keeps its 48dp touch frame with a 36dp green disc.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 297 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1289 keys; all 2075 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.296 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .296 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.296" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.296 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .295 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.295" }
        assertTrue(prev.sections[0].lines[3].contains("296 條"))
        assertTrue(prev.sections[0].lines[3].contains("1285 條"))
        assertTrue(prev.sections[0].lines[3].contains("2060 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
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

    // ---------- theme-card swatch ----------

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

    // ---------- interface style logic ----------

    @Test
    fun uiStyleNormalizeAndModes() {
        // Unknown stored values (null, blank, garbage) mean
        // EXPRESSIVE; CLASSIC is only ever the exact word.
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(null))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(""))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("garbage"))
        assertEquals(UiStyle.CLASSIC, UiStyle.normalize("CLASSIC"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("EXPRESSIVE"))
        assertEquals("EXPRESSIVE", UiStyle.DEFAULT_NAME)
        assertEquals(listOf(UiStyle.CLASSIC, UiStyle.EXPRESSIVE), UiStyle.MODES)
        // The theme page lists EXPRESSIVE first (the default);
        // both layouts share that order — pinned by
        // font296_check.py at the source level.
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.MODES.last())
    }

    // ---------- the two fixed-width labels (.182 fixes) ----------

    @Test
    fun longestLabelsStillTableKeys() {
        // The longest action-tile label: it wraps in the 80dp
        // tile because it has no line cap — the caplessness is
        // pinned by font296_check.py; here the key and its three
        // renderings are pinned so a table edit cannot silently
        // drop or shorten it.
        val tileKey = "打開系統 WiFi 設置"
        assertTrue(tileKey in AppStrings.TABLE)
        assertEquals("打开系统 WiFi 设置", tr(tileKey, simp))
        assertEquals("Open system Wi-Fi settings", tr(tileKey, en))
        assertEquals(12, tileKey.length)
        // The longest stats-column format name: it wraps inside
        // the 92dp column because it has no line cap.
        val statsKey = "GS1 DataBar 擴展"
        assertTrue(statsKey in AppStrings.TABLE)
        assertEquals("GS1 DataBar 扩展", tr(statsKey, simp))
        assertEquals("GS1 DataBar Expanded", tr(statsKey, en))
        assertEquals(14, statsKey.length)
    }

    // ---------- guide / FAQ wording ----------

    @Test
    fun guideFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideText = FeatureGuide.GROUPS.flatMap { it.entries }
        val themes = guideText.first { it.title == "四種主題" }
        assertEquals("黑白、紫、粉、藍四種主題色，隨時換，立刻生效", themes.blurb)
        // The v1.0.182 FAQ entry: the font size follows the
        // system setting and nothing is truncated or squeezed
        // out; controls announce names and states.
        val font = Faq.ENTRIES.first {
            it.question == "字體大小和朗讀（TalkBack）跟得上系統設置嗎？"
        }
        assertTrue(font.answer.contains("系統的字體大小設置"))
        assertTrue(font.answer.contains("不會把字截斷"))
        assertTrue(font.answer.contains("都有朗讀名稱"))
        assertTrue(font.answer.contains("狀態也會念出來"))
    }

    // ---------- settings keys unchanged ----------

    @Test
    fun backupKeysUnchanged() {
        // The v1.0.266 leg adds the ui_style key, so the key
        // partition is 18 in backups + 7 local.
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
    }
}
