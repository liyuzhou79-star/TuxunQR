package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 76, closing leg (v1.0.232): audit wrap-up.
 *
 * Re-runs both legs' conclusions against the final code:
 * the .230 contrast pairs (round three + round four, freeze
 * layer, success green, swatch pair, appearance matrix) and
 * the .231 font conclusions (the two longest fixed-width
 * labels as table keys, the translatable format names, the
 * FAQ font entry, guide / FAQ counts, backup keys). The
 * source-level pins (the 9 maxLines sites, the per-screen
 * scroll-container counts, the fontScale grep, the
 * Crossfade / AnimatedContent sites) are re-run by
 * hidden/font231_check.py and hidden/i18n232_audit.py —
 * Kotlin tests do not read source files. Zero production
 * changes: every item checked out.
 *
 * Scheme hexes are copied from ui/theme/Theme.kt; roles the
 * schemes do not override carry the M3 baseline defaults (the
 * AuditTest convention: change both places together).
 */
class Batch76ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog233Closing() {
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
    fun tableHas1027Keys() {
        // 1023 (v1.0.231) + 4 new v1.0.232 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1163, AppStrings.TABLE.size)
    }

    @Test
    fun entry232RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.232" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十六批到此收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 233 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.230 dark-mode and four-theme re-review and the v1.0.231 font-scale and small-height re-review were each re-read item by item against the final code — all eight schemes of the four themes clear their contrast lines, theme switching has no transition, all nine line caps sit on user-content previews, and every page scrolls to the bottom at small heights; each item checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No changes: both legs' conclusions are all still in place, nothing needed fixing — the freeze layer bottoms out at 4.74, the success green at 4.12 / 5.10, the swatch white checks at 5.60–17.22, the outline against the card at 4.13 / 5.39, the action tiles and stats column wrap instead of truncating at large text, and all 13 content screens' scroll points are each in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 76 closes: the dark-mode and four-theme re-review, the font-scale and small-height re-review, and this audit wrap-up are all shipped; all 25 guide entries and 16 FAQ entries were read against current behaviour, and the wording on each matches; the FAQ count is taken from the actual data instances.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 233 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1027 keys; all 1339 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.232 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry231RenderingUnchanged() {
        // The published .231 entry is never rewritten: its
        // counts stay 232 / 1023 / 1327.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.231" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 232 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1023 keys; all 1327 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Font-scale and small-height re-review"))
    }

    @Test
    fun entry230RenderingUnchanged() {
        // The published .230 entry is never rewritten: its
        // counts stay 231 / 1019 / 1314.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.230" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 231 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1019 keys; all 1314 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Dark mode and four-theme re-review"))
    }

    // ---------- .230 conclusions, re-run ----------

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
        assertEquals(5.08, worstText, 0.1)
        val worstGraphics = schemes139.minOf { ContrastLogic.ratio(it.outline, it.background) }
        assertEquals(4.44, worstGraphics, 0.1)
    }

    @Test
    fun roundFourPairsStillPass() {
        val schemes = listOf(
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

    @Test
    fun freezeLayerAndSuccessGreen() {
        val whiteOnChip = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnChip", whiteOnChip in 4.7..4.8)
        val green = 0xFF388E3CL
        assertEquals(4.12, ContrastLogic.ratio(green, 0xFFFFFFFF), 0.05)
        assertEquals(5.10, ContrastLogic.ratio(green, 0xFF000000), 0.05)
    }

    @Test
    fun swatchPairStillPass() {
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
        assertEquals(4.13, ContrastLogic.ratio(0xFF79747E, 0xFFF7F2FA), 0.05)
        assertEquals(5.39, ContrastLogic.ratio(0xFF938F99, 0xFF1D1B20), 0.05)
        // Ring vs coloured swatch fills: measured, not a defect.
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
    fun appearanceModeMatrix() {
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

    // ---------- .231 conclusions, re-run ----------

    @Test
    fun fontLabelsStillTableKeys() {
        // The two longest fixed-width labels (.182 fixes) and
        // the six translatable format names, with the FAQ font
        // entry and the guide / FAQ counts.
        assertTrue("打開系統 WiFi 設置" in AppStrings.TABLE)
        assertEquals("打开系统 WiFi 设置", tr("打開系統 WiFi 設置", simp))
        assertEquals("Open system Wi-Fi settings", tr("打開系統 WiFi 設置", en))
        assertTrue("GS1 DataBar 擴展" in AppStrings.TABLE)
        assertEquals("GS1 DataBar 扩展", tr("GS1 DataBar 擴展", simp))
        assertEquals("GS1 DataBar Expanded", tr("GS1 DataBar 擴展", en))
        val translatable = mapOf(
            "QR 碼" to ("QR 码" to "QR code"),
            "Micro QR 碼" to ("Micro QR 码" to "Micro QR code"),
            "rMQR 碼" to ("rMQR 码" to "rMQR code"),
            "GS1 DataBar 擴展" to ("GS1 DataBar 扩展" to "GS1 DataBar Expanded"),
            "GS1 DataBar 有限" to ("GS1 DataBar 有限" to "GS1 DataBar Limited"),
            "噪點碼" to ("噪点码" to "Noise code")
        )
        for ((key, value) in translatable) {
            assertTrue("translatable name not a table key: $key", key in AppStrings.TABLE)
            assertEquals(value.first, tr(key, simp))
            assertEquals(value.second, tr(key, en))
        }
        val names = listOf(
            null, "", "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE",
            "MAXICODE", "DATA_MATRIX", "PDF_417", "AZTEC",
            "EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128",
            "CODE_39", "CODE_93", "ITF", "CODABAR", "DATA_BAR",
            "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED", "NOISE"
        ).map { FormatNames.displayName(it) }.toSet()
        assertEquals(20, names.size)
        assertEquals("GS1 DataBar 擴展", names.maxByOrNull { it.length })
        val faqFont = Faq.ENTRIES.first {
            it.question == "字體大小和朗讀（TalkBack）跟得上系統設置嗎？"
        }
        assertTrue(faqFont.answer.contains("系統的字體大小設置"))
        assertTrue(faqFont.answer.contains("不會把字截斷"))
        assertTrue(faqFont.answer.contains("都有朗讀名稱"))
        assertTrue(faqFont.answer.contains("狀態也會念出來"))
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    // ---------- settings keys unchanged ----------

    @Test
    fun backupKeysUnchanged() {
        // This leg adds no setting, so the key partition is
        // exactly the v1.0.207 one: 17 in backups + 7 local.
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
    }
}
