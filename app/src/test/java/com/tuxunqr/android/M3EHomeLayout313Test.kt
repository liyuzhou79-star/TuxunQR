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
 * Layout beautification round, first leg (v1.0.313): home page
 * layout — the three entry cards and the clipboard strip become
 * one connected group (4dp seams, big outer corners, small flat
 * adjoining corners, a small group title above), the clipboard
 * strip stops being a bare floating line and becomes a slim row
 * inside the group, and the block rhythm is unified. Layout and
 * style only: group order and entries, behaviour, callbacks, copy,
 * haptics and data are all unchanged, the classic home page is
 * untouched, every other page is untouched. This file pins what
 * the JVM suite can reach (changelog, the >= table guard, the
 * three-language rendering, the group-title key, guide / FAQ
 * counts), and the source-level pins (the group seams and
 * position-aware shapes, the clipboard card wrapper, the block
 * rhythm, the untouched classic layout and production tree) live
 * in hidden/sweep313.py and hidden/i18n313_audit.py.
 *
 * Layout round (.324): >= guard (1404), non-closing version.
 */
class M3EHomeLayout313Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog314Continuous() {
        assertEquals(325, Changelog.ENTRIES.size)
        assertEquals("1.0.324", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.324, no gaps.
        assertEquals(
            (0..324).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.323", Changelog.previous().first().version)
        assertEquals(324, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1357Keys() {
        // 1353 (v1.0.312) + 4 new v1.0.313 changelog lines: the
        // section title "主頁" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.324): >= guard (1404), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1404)
    }

    @Test
    fun entry313RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.313" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("主页", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十七版：首页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 314 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Home", enSections[0].title)
        assertEquals(
            "M3E, forty-seventh version: home page layout beautified — the three entry cards and the clipboard strip are now one connected group: 4dp seams inside the group, large rounded outer corners with small flat adjoining corners, and a small group title above; the clipboard strip is now a slim row inside the group instead of a bare line; block spacing follows one rhythm.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: the group order and entries, behaviour, callbacks, copy, haptics and data are all unchanged; the classic home page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, first version: v1.0.313, the home page, has shipped; next is v1.0.314, the create page.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 314 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1357 keys; all 2211 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.313 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .313 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.313" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.313 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .312 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.312" }
        assertTrue(prev.sections[0].lines[3].contains("313 條"))
        assertTrue(prev.sections[0].lines[3].contains("1353 條"))
        assertTrue(prev.sections[0].lines[3].contains("2203 例"))
    }

    @Test
    fun entry313ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.313" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.313" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.313 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry312RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.312" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 313 條"))
        assertTrue(line.contains("譯表 1353 條"))
        assertTrue(line.contains("全量測試 2203 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十六版"))
        // The layout round's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg311 = Changelog.ENTRIES.first { it.version == "1.0.311" }
        assertTrue(leg311.sections[0].lines[3].contains("312 條"))
        assertTrue(leg311.sections[0].lines[3].contains("1349 條"))
        assertTrue(leg311.sections[0].lines[3].contains("2195 例"))
        val leg312 = Changelog.ENTRIES.first { it.version == "1.0.312" }
        assertTrue(leg312.sections[0].lines[3].contains("313 條"))
        assertTrue(leg312.sections[0].lines[3].contains("1353 條"))
        assertTrue(leg312.sections[0].lines[3].contains("2203 例"))
        val leg313 = Changelog.ENTRIES.first { it.version == "1.0.313" }
        assertTrue(leg313.sections[0].lines[3].contains("314 條"))
        assertTrue(leg313.sections[0].lines[3].contains("1357 條"))
        assertTrue(leg313.sections[0].lines[3].contains("2211 例"))
    }

    // ---------- i18n: group title + missing-key fallback ----------

    @Test
    fun homeGroupTitleKeyRenders() {
        // The group title above the home entry group reuses the
        // existing "開始" key (no new key spent, the +4 roll
        // stays intact) — it must render in all three languages.
        assertTrue("開始" in AppStrings.TABLE)
        assertEquals("開始", tr("開始", trad))
        assertEquals("开始", tr("開始", simp))
        assertEquals("Start", tr("開始", en))
        // The .313 section title is the reused "主頁" key.
        assertTrue("主頁" in AppStrings.TABLE)
        assertEquals("主页", tr("主頁", simp))
        assertEquals("Home", tr("主頁", en))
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
