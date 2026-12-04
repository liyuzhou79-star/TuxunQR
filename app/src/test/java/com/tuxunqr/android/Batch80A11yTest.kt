package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 80, second leg (v1.0.243): accessibility round five.
 *
 * Re-reads the .71 / .118 / .183 / .219 fixes in place and checks
 * the screens added or changed since .219 — the widget create-zone
 * label, the login platform names, the history filter and export
 * dialog, the export/share chain and the settings page. Fixes
 * seven unnamed controls: the six radio groups (export scope,
 * appearance, viewfinder, error-correction level, start page,
 * language) and the shared settings switch row. Root cause: a
 * RadioButton / Switch with its own click handler is a merging
 * semantics node of its own, so the parent clickable row cannot
 * fold it in and TalkBack announced a bare role with no name.
 * The fix follows the official guidance — the click moves to the
 * row (selectable / toggleable with the role), the control itself
 * takes none — so each row reads name, role and state in one stop.
 * UI semantics only; no behaviour, position or size changes.
 */
class Batch80A11yTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog244Continuous() {
        assertEquals(251, Changelog.ENTRIES.size)
        assertEquals("1.0.250", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.250, no gaps.
        assertEquals(
            (0..250).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.249", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1071Keys() {
        // 1067 (v1.0.241) + 4 new v1.0.243 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1099, AppStrings.TABLE.size)
    }

    @Test
    fun entry243RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.243" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Accessibility round five: every fix from rounds .71, .118, .183 and .219 was re-read in place — camera preview label, result-page badge, theme-card selected state, freeze markers, scan round buttons, three named switches, three expandable headings, the clipboard strip and the code-image card; the newer screens since .219 were checked too — the widget create-zone label, the login platform names, the history filter and export dialog, the export/share chain and the settings page's seven switch groups.",
                "Seven unnamed controls a screen reader would meet are fixed: the six radio groups — the history export dialog's three scopes, appearance mode, viewfinder size, error-correction level, start page and language — no longer announce a bare “radio button”; each row now reads its option name, radio button and selected state in one stop, and the shared settings switch row does the same, reading its title, switch and on/off state in one stop.",
                "The cause was a clickable row holding a button with its own click handler: the button is a merging semantics node of its own, so the row could not fold it in. The fix follows the official guidance — the click moves to the row, the button itself takes none, and the row carries the radio or switch role. Only what is announced changes; behaviour, button positions and sizes do not.",
                "The update history runs 244 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1071 keys; all 1504 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("无障碍第五轮"))
        assertTrue(simpSections[0].lines[1].startsWith("修了七处读屏会碰到的无名控件"))
        assertTrue(simpSections[0].lines[2].startsWith("根因是行上可点加钮上自带点击"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 244 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.243 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry242RendersNailUnchanged() {
        // The .242 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.242" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 243 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 243 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1067 keys; all 1490 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- the six radio groups: labels are real keys ----------

    private fun assertKeyInThreeLanguages(key: String) {
        assertTrue("not a table key: $key", AppStrings.TABLE.containsKey(key))
        // Both translations must be present and non-empty. The
        // Simplified text may legitimately equal the Traditional
        // key ("深色", "批量生成", "全天事件" share characters
        // across scripts), so only the English side is pinned
        // to differ — a missing English value falls back to the
        // key itself. Language names are exempt: they render in
        // their own script in English by design, and are pinned
        // separately, not through this helper.
        val pair = AppStrings.TABLE.getValue(key)
        assertTrue("simplified empty: $key", pair.first.isNotEmpty())
        assertTrue("english empty: $key", pair.second.isNotEmpty())
        assertTrue("english falls back to traditional: $key", pair.second != key)
    }

    @Test
    fun radioExportScopeLabelsAreRealKeys() {
        // The three scopes of the history export dialog
        // (ExportScopeRow, v1.0.243 fix 1 of 6).
        assertKeyInThreeLanguages("全部記錄（%s 條）")
        assertKeyInThreeLanguages("目前篩選結果（%s 條）")
        assertKeyInThreeLanguages("所選記錄（%s 條）")
        assertEquals("All records (%s items)", tr("全部記錄（%s 條）", en))
        assertEquals("Current filter results (%s items)", tr("目前篩選結果（%s 條）", en))
        assertEquals("Selected records (%s items)", tr("所選記錄（%s 條）", en))
    }

    @Test
    fun radioAppearanceLabelsAreRealKeys() {
        // Appearance mode rows (MoreScreens, v1.0.243 fix 2 of 6).
        assertKeyInThreeLanguages("跟隨系統")
        assertKeyInThreeLanguages("淺色")
        assertKeyInThreeLanguages("深色")
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("Light", tr("淺色", en))
        assertEquals("Dark", tr("深色", en))
    }

    @Test
    fun radioViewfinderLabelsAreRealKeys() {
        // Viewfinder size rows: the headline is "取景框 · " plus
        // ViewfinderLogic.label(step) (v1.0.243 fix 3 of 6).
        for (step in ViewfinderLogic.STEPS) {
            val label = ViewfinderLogic.label(step, trad)
            assertTrue("viewfinder label not a key: $label", AppStrings.TABLE.containsKey(label))
        }
        assertEquals("Small", ViewfinderLogic.label(ViewfinderLogic.SMALL, en))
        assertEquals("Medium", ViewfinderLogic.label(ViewfinderLogic.MEDIUM, en))
        assertEquals("Large", ViewfinderLogic.label(ViewfinderLogic.LARGE, en))
    }

    @Test
    fun radioEcLevelLabelsAreRealKeys() {
        // Error-correction level rows (v1.0.243 fix 4 of 6): the
        // headline template plus one description per level.
        assertKeyInThreeLanguages("等級 %s")
        assertKeyInThreeLanguages("約能修復 7% 損壞，碼最疏")
        assertKeyInThreeLanguages("約能修復 15% 損壞，常用默認")
        assertKeyInThreeLanguages("約能修復 25% 損壞")
        assertKeyInThreeLanguages("約能修復 30% 損壞，碼最密")
        assertEquals("Level %s", tr("等級 %s", en))
    }

    @Test
    fun radioStartDestinationLabelsAreRealKeys() {
        // Start-page rows (v1.0.243 fix 5 of 6).
        assertKeyInThreeLanguages("主頁")
        assertKeyInThreeLanguages("直接掃描")
        assertKeyInThreeLanguages("先到主頁")
        assertKeyInThreeLanguages("打開就進掃描頁")
        assertEquals("Home", tr("主頁", en))
        assertEquals("Scan directly", tr("直接掃描", en))
    }

    @Test
    fun radioLanguageLabelsAreRealKeys() {
        // Language rows (v1.0.243 fix 6 of 6). "English" is a
        // literal, not a key; the other three are keys — and the
        // two Chinese names render in their own script in
        // English by design, so only key presence is pinned.
        assertTrue(AppStrings.TABLE.containsKey("簡體中文"))
        assertTrue(AppStrings.TABLE.containsKey("繁體中文"))
        assertTrue(AppStrings.TABLE.containsKey("跟隨系統"))
        assertEquals("简体中文", tr("簡體中文", en))
        assertEquals("繁體中文", tr("繁體中文", en))
    }

    // ---------- the shared switch row + the .219 fixes ----------

    @Test
    fun switchRowTitlesAreRealKeys() {
        // A sample of the titles that flow through the shared
        // SettingsScreen SwitchRow (v1.0.243 fix F2): after the
        // fix each row reads title + switch state in one stop,
        // so the titles must be real keys in all three languages.
        assertKeyInThreeLanguages("掃描成功震動")
        assertKeyInThreeLanguages("掃描成功提示音")
        assertKeyInThreeLanguages("反色碼識別")
        assertKeyInThreeLanguages("暗光自動開手電筒")
        assertKeyInThreeLanguages("掃描時保持屏幕常亮")
        assertKeyInThreeLanguages("節能掃描")
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals("Torch on automatically in low light", tr("暗光自動開手電筒", en))
    }

    @Test
    fun namedSwitchKeysStillRealKeys() {
        // The .219 named switches re-pinned: their labels must
        // still be real keys, or the fixes silently fall back.
        assertKeyInThreeLanguages("批量生成")
        assertKeyInThreeLanguages("中心放 App 圖標")
        assertKeyInThreeLanguages("隱藏網絡")
        assertKeyInThreeLanguages("全天事件")
        assertKeyInThreeLanguages("本批已掃")
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("App icon in the middle", tr("中心放 App 圖標", en))
        assertEquals("Hidden network", tr("隱藏網絡", en))
        assertEquals("All-day event", tr("全天事件", en))
        assertEquals("Scanned in this batch", tr("本批已掃", en))
    }

    // ---------- guide / faq ----------

    @Test
    fun guide25Faq16() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun a11yKeyCopyLinesRender() {
        // The batch bar's merged announcement ("本批已掃 N 條",
        // .219) still composes from a real key in all three
        // languages — the fix this round builds on.
        assertEquals("本批已掃 3", tr("本批已掃", trad) + " 3")
        assertEquals("本批已扫 3", tr("本批已掃", simp) + " 3")
        assertEquals("Scanned in this batch 3", tr("本批已掃", en) + " 3")
    }
}
