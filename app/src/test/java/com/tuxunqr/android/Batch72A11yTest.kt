package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.219 — batch 72 accessibility round four (2 of 3). No new
 * features: the .71 / .118 / .183 fixes were re-read in place
 * face by face after the trilingual rebuild (.203–.217) and the
 * vibration rework (.210), with the focus on the faces those
 * batches touched — scan, result, create, history, the seven
 * settings groups, more, guide / FAQ / about.
 *
 * Five unnamed controls were found and fixed in the UI wiring
 * layer only (semantics / contentDescription, no behaviour, no
 * visual change): the create page's batch switch, centre-icon
 * switch, and the two FormSwitchRow switches (hidden network,
 * all-day event), the history multi-select checkbox, and the
 * batch bar's count badge (now one merged stop with its label).
 * The UI wiring itself cannot be compiled by the local loop,
 * so this file nails everything around it that the JVM can
 * reach: the label strings are real table keys, the merged
 * badge wording and the checkbox label transform are pinned
 * as pure string contracts, and the contrast pairs — including
 * the freeze-layer chip's worst case, white text on a 55%
 * black chip over a white photo — are recomputed with the
 * WCAG formula. Changelog runs 220 entries with no gaps.
 */
class Batch72A11yTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog220Continuous() {
        assertEquals(247, Changelog.ENTRIES.size)
        assertEquals("1.0.246", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.246, no gaps.
        assertEquals(
            (0..246).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.245", Changelog.previous().first().version)
    }

    @Test
    fun tableHas975Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1083, AppStrings.TABLE.size)
    }

    @Test
    fun entry219RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.219" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("无障碍第四轮复查"))
        assertTrue(simpSections[0].lines[1].startsWith("修了五处朗读器会碰到的无名控件"))
        assertTrue(simpSections[0].lines[2].startsWith("外观与操作都没变"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 220 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Accessibility round four: every fix from rounds .71, .118 and .183 was re-read in place — camera preview label, result-page badge, theme-card selected state, freeze markers, scan round buttons, three named switches, three expandable headings, the clipboard strip and the code-image card; the three font-size steps and the four-theme light/dark contrast were recomputed too, and the weakest pairs still pass.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Five unnamed controls a screen reader would meet are fixed: the create page's \"Batch generate\" and \"App icon in the middle\" switches, the Wi-Fi \"Hidden network\" and calendar \"All-day event\" switches now announce their own names; in history multi-select each entry's checkbox announces which entry it is; the continuous-scan batch bar reads \"Scanned in this batch\" together with the count instead of a lone number.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Nothing looks or behaves differently: the five fixes only change what is announced, not behaviour, button positions or sizes; at the largest font size every page still wraps or grows taller instead of cutting text off.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 220 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 975 keys; all 1161 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.219 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun switchLabelKeysAreRealTableKeys() {
        // The four switch labels this round names are all real
        // table keys, so the name follows the display language
        // instead of falling back to Traditional. (The batch
        // switch and the centre-icon switch use their own
        // strings; FormSwitchRow names itself with its label
        // parameter, which arrives already translated.)
        for (label in listOf("批量生成", "中心放 App 圖標", "隱藏網絡", "全天事件")) {
            assertTrue("switch label is not a table key: $label", label in AppStrings.TABLE)
            assertEquals("批量生成", tr("批量生成", simp))
            assertEquals("Batch generate", tr("批量生成", en))
        }
        assertEquals("中心放 App 图标", tr("中心放 App 圖標", simp))
        assertEquals("App icon in the middle", tr("中心放 App 圖標", en))
        assertEquals("隐藏网络", tr("隱藏網絡", simp))
        assertEquals("Hidden network", tr("隱藏網絡", en))
        assertEquals("全天事件", tr("全天事件", simp))
        assertEquals("All-day event", tr("全天事件", en))
    }

    @Test
    fun batchBadgeMergedLabelReadsLabelWithCount() {
        // The batch bar's merged stop is the translated label
        // plus the count — one stop, no lone number. The
        // composition is pinned here; the merge itself lives
        // in ScanScreen's BatchBar and is covered by CI compile.
        assertEquals("本批已掃 0", tr("本批已掃", trad) + " " + 0)
        assertEquals("本批已掃 1", tr("本批已掃", trad) + " " + 1)
        assertEquals("本批已掃 12", tr("本批已掃", trad) + " " + 12)
        assertEquals("本批已扫 12", tr("本批已掃", simp) + " " + 12)
        assertEquals(
            "Scanned in this batch 12", tr("本批已掃", en) + " " + 12
        )
    }

    @Test
    fun checkboxLabelIsTheRowHeadlineSingleLine() {
        // The multi-select checkbox is named with the entry's
        // own one-line content — the same string as the row
        // headline. The transform (newlines flattened) is
        // pinned here; the wiring lives in HistoryScreen.
        fun label(content: String) = content.replace("\n", " ")
        assertEquals("https://example.com", label("https://example.com"))
        assertEquals(
            "WiFi 名稱 HomeNet 密碼 12345678",
            label("WiFi 名稱 HomeNet\n密碼 12345678")
        )
        assertEquals("第一行 第二行 第三行", label("第一行\n第二行\n第三行"))
        assertFalse(label("a\nb").contains("\n"))
    }

    @Test
    fun frozenChipWhiteTextPassesOverAnyPhoto() {
        // The freeze layer's chips are white text on black at
        // 55% alpha over the camera photo. Worst case is a
        // white photo: the composite is 0.45 * 255 = 114.75,
        // i.e. #737373, and white on that still clears the
        // 4.5 text line. A black photo composites to black
        // (ratio 21) and a mid-grey photo to #3A3A3A.
        val whiteOnWhitePhoto = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnWhitePhoto", whiteOnWhitePhoto >= 4.5)
        val whiteOnBlackPhoto = ContrastLogic.ratio(0xFFFFFFFF, 0xFF000000)
        assertTrue(whiteOnBlackPhoto >= 4.5)
        val whiteOnGreyPhoto = ContrastLogic.ratio(0xFFFFFFFF, 0xFF3A3A3A)
        assertTrue(whiteOnGreyPhoto >= 4.5)
        // The green check on its white disc is a graphical
        // element (3.0 line), and it clears that too.
        val greenOnWhite = ContrastLogic.ratio(0xFF388E3C, 0xFFFFFFFF)
        assertTrue("success green on white: $greenOnWhite", greenOnWhite >= 3.0)
    }

    @Test
    fun weakestPairsFromRoundFourStillPass() {
        // The v1.0.181 worst pairs, recomputed over the same
        // eight schemes (four themes x light/dark) with the
        // same WCAG formula: nothing since .183 introduced a
        // new colour pair, so the minima must still clear
        // their lines (4.5 text, 3.0 graphical).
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
        assertTrue("scan card text worst: $worstScanText", worstScanText >= 4.5)
        val worstScanWeak = schemes.minOf { ContrastLogic.ratio(it[1], it[3]) }
        assertTrue("scan card weak text worst: $worstScanWeak", worstScanWeak >= 4.5)
        val worstUnlockText = schemes.minOf { ContrastLogic.ratio(it[0], it[4]) }
        assertTrue("unlock card text worst: $worstUnlockText", worstUnlockText >= 4.5)
        val worstUnlockAccent = schemes.minOf { ContrastLogic.ratio(it[5], it[4]) }
        assertTrue("unlock card accent worst: $worstUnlockAccent", worstUnlockAccent >= 4.5)
        val worstChartBar = schemes.minOf { ContrastLogic.ratio(it[6], it[2]) }
        assertTrue("chart bar worst: $worstChartBar", worstChartBar >= 3.0)
    }

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun fontAndTalkBackFaqEntryStillPresent() {
        // The v1.0.184 FAQ entry that states the font and
        // TalkBack position — found by question, not by
        // position, so later entries may join after it.
        val entry = Faq.ENTRIES.firstOrNull {
            it.question.contains("字體大小和朗讀")
        }
        assertTrue(entry != null)
        assertTrue(entry!!.answer.contains("TalkBack"))
    }
}
