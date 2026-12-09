package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Layout beautification round (v1.0.325): dialogs and overlays
 * layout — the history export and clear dialogs' titles move
 * to titleLargeEmphasized (the same scale as the other seven
 * dialogs), the unencrypted-URL dialog's host name gets its
 * own emphasised line above the warning, and the note
 * dialog's character count moves to the end. Layout and type
 * only: behaviour, callbacks, copy, haptics and data are all
 * unchanged, the classic layouts are untouched, every other
 * page is untouched.
 * This file pins what the JVM suite can reach (changelog, the
 * >= table guard, the three-language rendering, the reused
 * keys, guide / FAQ counts), and the source-level pins (the
 * nine dialog titles, the URL dialog's split text, the note
 * counter alignment, the untouched classic dialogs and
 * production tree) live in hidden/sweep325.py and
 * hidden/i18n325_audit.py.
 *
 * Layout round (.325): >= guard (1408), non-closing version.
 */
class M3EDialogOverlayLayout325Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog326Continuous() {
        assertEquals(326, Changelog.ENTRIES.size)
        assertEquals("1.0.325", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.325, no gaps.
        assertEquals(
            (0..325).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.324", Changelog.previous().first().version)
        assertEquals(325, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1408Keys() {
        // 1404 (v1.0.324) + 4 new v1.0.325 keys: four
        // changelog lines. The section title "識別QR" and the
        // signature line are reused, so they add nothing.
        // Layout round (.325): >= guard (1408), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1408)
    }

    @Test
    fun entry325RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.325" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("识别QR", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十九版：对话框与浮层排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("三处只动排版与字阶"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮：.325"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 326 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan QR", enSections[0].title)
        assertEquals(
            "M3E, fifty-ninth version: the dialogs and overlays layout beautified — the history export and clear dialogs' titles move to titleLargeEmphasized (the same scale as the other seven dialogs), the unencrypted-URL dialog's host name gets its own emphasised line, and the note dialog's character count moves to the end.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Three layout-and-type-only changes: all behaviour, callbacks, copy, haptics and data are unchanged; the classic layouts are untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round: v1.0.325, the dialogs and overlays, has shipped.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 326 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1408 keys; all 2307 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.325 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .325 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.325" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.325 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .324 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.324" }
        assertTrue(prev.sections[0].lines[3].contains("325 條"))
        assertTrue(prev.sections[0].lines[3].contains("1404 條"))
        assertTrue(prev.sections[0].lines[3].contains("2299 例"))
    }

    @Test
    fun entry325ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.325" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.325" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.325 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry324RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.324" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 325 條"))
        assertTrue(line.contains("譯表 1404 條"))
        assertTrue(line.contains("全量測試 2299 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第五十八版"))
        // The layout round's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg313 = Changelog.ENTRIES.first { it.version == "1.0.313" }
        assertTrue(leg313.sections[0].lines[3].contains("314 條"))
        assertTrue(leg313.sections[0].lines[3].contains("1357 條"))
        assertTrue(leg313.sections[0].lines[3].contains("2211 例"))
        val leg314 = Changelog.ENTRIES.first { it.version == "1.0.314" }
        assertTrue(leg314.sections[0].lines[3].contains("315 條"))
        assertTrue(leg314.sections[0].lines[3].contains("1361 條"))
        assertTrue(leg314.sections[0].lines[3].contains("2219 例"))
        val leg315 = Changelog.ENTRIES.first { it.version == "1.0.315" }
        assertTrue(leg315.sections[0].lines[3].contains("316 條"))
        assertTrue(leg315.sections[0].lines[3].contains("1365 條"))
        assertTrue(leg315.sections[0].lines[3].contains("2227 例"))
        val leg316 = Changelog.ENTRIES.first { it.version == "1.0.316" }
        assertTrue(leg316.sections[0].lines[3].contains("317 條"))
        assertTrue(leg316.sections[0].lines[3].contains("1369 條"))
        assertTrue(leg316.sections[0].lines[3].contains("2235 例"))
        val leg317 = Changelog.ENTRIES.first { it.version == "1.0.317" }
        assertTrue(leg317.sections[0].lines[3].contains("318 條"))
        assertTrue(leg317.sections[0].lines[3].contains("1373 條"))
        assertTrue(leg317.sections[0].lines[3].contains("2243 例"))
        val leg318 = Changelog.ENTRIES.first { it.version == "1.0.318" }
        assertTrue(leg318.sections[0].lines[3].contains("319 條"))
        assertTrue(leg318.sections[0].lines[3].contains("1377 條"))
        assertTrue(leg318.sections[0].lines[3].contains("2251 例"))
        val leg319 = Changelog.ENTRIES.first { it.version == "1.0.319" }
        assertTrue(leg319.sections[0].lines[3].contains("320 條"))
        assertTrue(leg319.sections[0].lines[3].contains("1381 條"))
        assertTrue(leg319.sections[0].lines[3].contains("2259 例"))
        val leg320 = Changelog.ENTRIES.first { it.version == "1.0.320" }
        assertTrue(leg320.sections[0].lines[3].contains("321 條"))
        assertTrue(leg320.sections[0].lines[3].contains("1385 條"))
        assertTrue(leg320.sections[0].lines[3].contains("2267 例"))
        val leg321 = Changelog.ENTRIES.first { it.version == "1.0.321" }
        assertTrue(leg321.sections[0].lines[3].contains("322 條"))
        assertTrue(leg321.sections[0].lines[3].contains("1389 條"))
        assertTrue(leg321.sections[0].lines[3].contains("2275 例"))
        val leg322 = Changelog.ENTRIES.first { it.version == "1.0.322" }
        assertTrue(leg322.sections[0].lines[3].contains("323 條"))
        assertTrue(leg322.sections[0].lines[3].contains("1393 條"))
        assertTrue(leg322.sections[0].lines[3].contains("2283 例"))
        val leg323 = Changelog.ENTRIES.first { it.version == "1.0.323" }
        assertTrue(leg323.sections[0].lines[3].contains("324 條"))
        assertTrue(leg323.sections[0].lines[3].contains("1397 條"))
        assertTrue(leg323.sections[0].lines[3].contains("2291 例"))
        val leg324 = Changelog.ENTRIES.first { it.version == "1.0.324" }
        assertTrue(leg324.sections[0].lines[3].contains("325 條"))
        assertTrue(leg324.sections[0].lines[3].contains("1404 條"))
        assertTrue(leg324.sections[0].lines[3].contains("2299 例"))
        val leg325 = Changelog.ENTRIES.first { it.version == "1.0.325" }
        assertTrue(leg325.sections[0].lines[3].contains("326 條"))
        assertTrue(leg325.sections[0].lines[3].contains("1408 條"))
        assertTrue(leg325.sections[0].lines[3].contains("2307 例"))
    }

    // ---------- i18n: dialog titles + missing-key fallback ----------

    @Test
    fun dialogTitlesRenderInThreeLanguages() {
        // The nine Expressive dialog titles are table keys —
        // each must render in all three languages.
        val titles = mapOf(
            "識別QR" to ("识别QR" to "Scan QR"),
            "導出歷史記錄" to ("导出历史记录" to "Export history"),
            "清空全部記錄？" to ("清空全部记录？" to "Clear all records?"),
            "打開這個網址？" to ("打开这个网址？" to "Open this link?"),
            "導入結果" to ("导入结果" to "Import result"),
            "結束連續掃描？" to ("结束连续扫描？" to "End continuous scanning?"),
            "導出本批" to ("导出本批" to "Export this batch"),
            "備註" to ("备注" to "Note"),
            "沒找到碼" to ("没找到码" to "No code found")
        )
        for ((traditional, pair) in titles) {
            assertTrue("$traditional not in table", traditional in AppStrings.TABLE)
            assertEquals(traditional, tr(traditional, trad))
            assertEquals(pair.first, tr(traditional, simp))
            assertEquals(pair.second, tr(traditional, en))
        }
    }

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
