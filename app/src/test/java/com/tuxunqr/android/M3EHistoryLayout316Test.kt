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
 * Layout beautification round, second batch, first leg (v1.0.316):
 * history page layout — the statistics card splits into three group
 * cards (numbers, 7-day chart and format breakdown, each in its own
 * surfaceContainerLow extraLarge card under the reused "數據" group
 * title, the two dividers go away); the four filter chip rows (type
 * / format / time / sort) each gather into a group card
 * (surfaceContainerLow, extraLarge, 12dp / 8dp padding, 48dp tall)
 * and the cramped 4dp vertical padding goes away. Layout and style
 * only: contents, classification, filtering, search, statistics,
 * behaviour, callbacks, copy, haptics and data are all unchanged,
 * the classic history page is untouched, every other page is
 * untouched. This file pins what the JVM suite can reach
 * (changelog, the >= table guard, the three-language rendering,
 * the group-title keys, guide / FAQ counts), and the source-level
 * pins (the three stats cards, the four filter group cards, the
 * tightened rhythm, the untouched classic layout and production
 * tree) live in hidden/sweep316.py and hidden/i18n316_audit.py.
 *
 * Layout round (.323): >= guard (1397), non-closing version.
 */
class M3EHistoryLayout316Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog317Continuous() {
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
    fun tableHasAtLeast1369Keys() {
        // 1365 (v1.0.315) + 4 new v1.0.316 changelog lines: the
        // section title "歷史記錄" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.323): >= guard (1397), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1397)
    }

    @Test
    fun entry316RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.316" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("历史记录", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五十版：历史页排版美化"))
        assertTrue(simpSections[0].lines[1].startsWith("只动排版与样式层"))
        assertTrue(simpSections[0].lines[2].startsWith("排版布局美化轮第二批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 317 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("History", enSections[0].title)
        assertEquals(
            "M3E, fiftieth version: history page layout beautified — the statistics card splits into three group cards (numbers, 7-day chart and format breakdown each get one, the dividers go away), the four filter chip rows each gather into a group card, and the cramped 4dp padding goes away.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Layout and style only: contents, classification, filtering, search, statistics, behaviour, callbacks, copy, haptics and data are all unchanged; the classic history page is untouched; every other page is untouched; no data migration, nothing deleted.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Layout beautification round, second round, first version: v1.0.316, the history page, has shipped; the next version is v1.0.317, the settings page.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 317 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1369 keys; all 2235 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.316 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .316 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.316" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.316 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .315 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.315" }
        assertTrue(prev.sections[0].lines[3].contains("316 條"))
        assertTrue(prev.sections[0].lines[3].contains("1365 條"))
        assertTrue(prev.sections[0].lines[3].contains("2227 例"))
    }

    @Test
    fun entry316ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.316" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.316" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.316 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry315RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.315" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 316 條"))
        assertTrue(line.contains("譯表 1365 條"))
        assertTrue(line.contains("全量測試 2227 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十九版"))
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
    }

    // ---------- i18n: group titles + missing-key fallback ----------

    @Test
    fun historyGroupTitleKeysRender() {
        // The stats group title reuses the existing "數據" key
        // (no new key spent, the +4 roll stays intact) — it must
        // render in all three languages.
        assertTrue("數據" in AppStrings.TABLE)
        assertEquals("數據", tr("數據", trad))
        assertEquals("数据", tr("數據", simp))
        assertEquals("Data", tr("數據", en))
        // The .316 section title is the reused "歷史記錄" key.
        assertTrue("歷史記錄" in AppStrings.TABLE)
        assertEquals("历史记录", tr("歷史記錄", simp))
        assertEquals("History", tr("歷史記錄", en))
        // The three stats cards keep their own in-card titles.
        assertTrue("近七天" in AppStrings.TABLE)
        assertEquals("近七天", tr("近七天", simp))
        assertEquals("Last 7 days", tr("近七天", en))
        assertTrue("格式分布" in AppStrings.TABLE)
        assertEquals("格式分布", tr("格式分布", simp))
        assertEquals("Format breakdown", tr("格式分布", en))
        assertTrue("總數" in AppStrings.TABLE)
        assertEquals("总数", tr("總數", simp))
        assertEquals("Total", tr("總數", en))
        assertTrue("收藏" in AppStrings.TABLE)
        assertEquals("收藏", tr("收藏", simp))
        assertEquals("Favorites", tr("收藏", en))
        assertTrue("今日" in AppStrings.TABLE)
        assertEquals("今日", tr("今日", simp))
        assertEquals("Today", tr("今日", en))
        // The filter rows keep their own chip labels.
        assertTrue("全部格式" in AppStrings.TABLE)
        assertEquals("全部格式", tr("全部格式", simp))
        assertEquals("All formats", tr("全部格式", en))
        assertTrue("全部時間" in AppStrings.TABLE)
        assertEquals("全部时间", tr("全部時間", simp))
        assertEquals("All time", tr("全部時間", en))
        assertTrue("時間" in AppStrings.TABLE)
        assertEquals("时间", tr("時間", simp))
        assertEquals("Time", tr("時間", en))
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
