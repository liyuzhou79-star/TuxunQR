package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.270 — M3E fifth version, history page. First version of
 * the third M3E batch.
 *
 * Pins the one thing this version does: the history page (stats
 * card, search, four filter rows, backup / export rows, grouped
 * list, multi-select bar and the two dialogs) is redrawn in the
 * latest M3E behind the interface-style switch while the classic
 * history page is kept and only routed around. The UI-level pins
 * (the two layouts, the switch wiring) live in
 * hidden/i18n270_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table
 * and the history page's copy. The .269 / .268 / .233 nails stay
 * at their published numbers — a roll must never rewrite an old
 * entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EHistoryPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog271Continuous() {
        assertEquals(307, Changelog.ENTRIES.size)
        assertEquals("1.0.306", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.306, no gaps.
        assertEquals(
            (0..306).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.305", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1185Keys() {
        // 1181 (v1.0.269) + 4 new v1.0.270 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry270RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.270" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第五版：历史记录页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到历史页"))
        assertTrue(simpSections[0].lines[2].startsWith("历史页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 271 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, fifth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The history page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.270 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry270ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.270" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.270" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry269RenderingNailUnchanged() {
        // The v1.0.269 nail stays at its published numbers
        // (270 / 1181 / 1895) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.269" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 270 條"))
        assertTrue(line.contains("譯表 1181 條"))
        assertTrue(line.contains("全量測試 1895 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第四版"))
    }

    @Test
    fun historyPageCopyKeysStillTranslated() {
        // The history page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("历史记录", tr("歷史記錄", simp))
        assertEquals("History", tr("歷史記錄", en))
        assertEquals("搜索记录", tr("搜索記錄", simp))
        assertEquals("Search records", tr("搜索記錄", en))
        assertEquals("全部格式", tr("全部格式", simp))
        assertEquals("All formats", tr("全部格式", en))
        assertEquals("全部时间", tr("全部時間", simp))
        assertEquals("All time", tr("全部時間", en))
        assertEquals("最新优先", tr("最新優先", simp))
        assertEquals("Newest first", tr("最新優先", en))
        assertEquals("备份", tr("備份", simp))
        assertEquals("Backup", tr("備份", en))
        assertEquals("恢复", tr("恢復", simp))
        assertEquals("Restore", tr("恢復", en))
        assertEquals("导出", tr("導出", simp))
        assertEquals("Export", tr("導出", en))
        assertEquals("清空全部", tr("清空全部", simp))
        assertEquals("Clear all", tr("清空全部", en))
        assertEquals("多选", tr("多選", simp))
        assertEquals("Select multiple", tr("多選", en))
        assertEquals("置顶", tr("置頂", simp))
        assertEquals("Pin", tr("置頂", en))
        assertEquals("今天", tr("今天", simp))
        assertEquals("Today", tr("今天", en))
        assertEquals("更早", tr("更早", simp))
        assertEquals("Earlier", tr("更早", en))
    }
}
