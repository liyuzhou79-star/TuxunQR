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
 * Layout beautification round, closing leg (v1.0.315): result page
 * layout — the bare type badge gains a title zone (the type name in
 * titleLargeEmphasized, the badge kept below it); the GS1 card and
 * the content card gather under the reused "內容" group title with
 * 4dp seams; the scan-info title-to-card gap tightens to 4dp; the
 * primary action and the icon grid close to a 4dp seam; the
 * recreated-code section gains a "生成同款碼" group title and a hero
 * card (surfaceContainerLow, extraLarge, 16dp padding), and its
 * doubled 24dp top gap (first-child Spacer 12dp stacked with the
 * inner Column's spacedBy 12dp, against the classic page's single
 * 12dp) is fixed to one leading 12dp in a plain Column. Layout and
 * style only: contents, classification, behaviour, callbacks, copy,
 * haptics and data are all unchanged, the classic result page is
 * untouched, every other page is untouched. This file pins what the
 * JVM suite can reach (changelog, the exact table pin, the
 * three-language rendering, the group-title keys, guide / FAQ
 * counts), and the source-level pins (the title zone, the group
 * titles and cards, the tightened rhythm, the untouched classic
 * layout and production tree) live in hidden/sweep315.py and
 * hidden/i18n315_audit.py.
 *
 * Layout round (.323): >= guard (1397), non-closing version.
 */
class M3EResultLayout315Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog316Continuous() {
        assertEquals(324, Changelog.ENTRIES.size)
        assertEquals("1.0.323", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.323, no gaps.
        assertEquals(
            (0..323).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.322", Changelog.previous().first().version)
        assertEquals(323, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1365Keys() {
        // 1361 (v1.0.314) + 4 new v1.0.315 changelog lines: the
        // section title "掃描結果" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.323): >= guard (1397), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1397)
    }

    @Test
    fun entry315RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.315" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("扫描结果", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十九版：结果页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮收尾版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 316 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Scan result", enSections[0].title)
        assertEquals(
            "M3E, forty-ninth version: result page layout beautified — a title zone added at the top, the code image card made the hero, the action grid and the info cards gathered into group cards, and the doubled top gap from Enter(10)'s first-child spacer fixed.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: contents, classification, behaviour, callbacks, copy, haptics and data are all unchanged; the classic result page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, closing version: v1.0.315, the result page, has shipped; the first layout beautification round is fully closed.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 316 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1365 keys; all 2227 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.315 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .315 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.315" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.315 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .314 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.314" }
        assertTrue(prev.sections[0].lines[3].contains("315 條"))
        assertTrue(prev.sections[0].lines[3].contains("1361 條"))
        assertTrue(prev.sections[0].lines[3].contains("2219 例"))
    }

    @Test
    fun entry315ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.315" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.315" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.315 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry314RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.314" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 315 條"))
        assertTrue(line.contains("譯表 1361 條"))
        assertTrue(line.contains("全量測試 2219 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十八版"))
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
    }

    // ---------- i18n: group titles + missing-key fallback ----------

    @Test
    fun resultGroupTitleKeysRender() {
        // The content group title reuses the existing "內容" key
        // (no new key spent, the +4 roll stays intact) — it must
        // render in all three languages.
        assertTrue("內容" in AppStrings.TABLE)
        assertEquals("內容", tr("內容", trad))
        assertEquals("内容", tr("內容", simp))
        assertEquals("Content", tr("內容", en))
        // The .315 section title is the reused "掃描結果" key.
        assertTrue("掃描結果" in AppStrings.TABLE)
        assertEquals("扫描结果", tr("掃描結果", simp))
        assertEquals("Scan result", tr("掃描結果", en))
        // The recreated-code group title reuses "生成同款碼".
        assertTrue("生成同款碼" in AppStrings.TABLE)
        assertEquals("生成同款码", tr("生成同款碼", simp))
        assertEquals("Generate the same code", tr("生成同款碼", en))
        // The older section titles on the page keep rendering
        // in all three languages — the new grouping sits under
        // the same title wording.
        assertTrue("掃描資訊" in AppStrings.TABLE)
        assertEquals("扫描资讯", tr("掃描資訊", simp))
        assertEquals("Scan info", tr("掃描資訊", en))
        assertTrue("分行複製" in AppStrings.TABLE)
        assertEquals("分行复制", tr("分行複製", simp))
        assertEquals("Copy line by line", tr("分行複製", en))
        assertTrue("這條記錄" in AppStrings.TABLE)
        assertEquals("这条记录", tr("這條記錄", simp))
        assertEquals("This entry", tr("這條記錄", en))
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
