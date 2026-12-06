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
 * v1.0.272 — M3E seventh version, more page. Third and closing
 * version of the third M3E batch.
 *
 * Pins the one thing this version does: the more page (five
 * entries — feature guide, history, my favourites, settings,
 * about) is redrawn in the latest M3E behind the interface-style
 * switch while the classic more page is kept and only routed
 * around. The UI-level pins (the two layouts, the switch wiring)
 * live in hidden/i18n272_audit.py as source checks; this file
 * pins everything the JVM suite can reach: the changelog, the
 * table and the more page's copy. The .271 / .270 / .233 nails
 * stay at their published numbers — a roll must never rewrite
 * an old entry's own words.
 *
 * Closing version: the translation table size is pinned with an
 * exact equality (1193 here), closing the >= guards the batch
 * has carried since .270 (same as .269 closed the second batch).
 */
class M3EMorePageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog273Continuous() {
        assertEquals(273, Changelog.ENTRIES.size)
        assertEquals("1.0.272", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.272, no gaps.
        assertEquals(
            (0..272).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.271", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1193Keys() {
        // 1189 (v1.0.271) + 4 new v1.0.272 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Closing version: exact equality, no >= guard left.
        assertEquals(1193, AppStrings.TABLE.size)
    }

    @Test
    fun entry272RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.272" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第七版：更多功能页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到更多功能页"))
        assertTrue(simpSections[0].lines[2].startsWith("更多功能页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 273 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, seventh version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The more page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.272 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry272ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.272" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.272" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry271And270RenderingNailsUnchanged() {
        // The v1.0.271 nail stays at its published numbers
        // (272 / 1189 / 1907) and the v1.0.270 nail at its own
        // (271 / 1185 / 1901) — a roll must never rewrite an old
        // entry's own words. Closing version: this one test nails
        // the whole third batch's final numbers.
        val entry271 = Changelog.ENTRIES.first { it.version == "1.0.271" }
        val line271 = entry271.sections[0].lines[3]
        assertTrue(line271.startsWith("更新記錄 1.0.0 至本版共 272 條"))
        assertTrue(line271.contains("譯表 1189 條"))
        assertTrue(line271.contains("全量測試 1907 例"))
        assertTrue(entry271.sections[0].lines[0].startsWith("M3E 第六版"))
        val entry270 = Changelog.ENTRIES.first { it.version == "1.0.270" }
        val line270 = entry270.sections[0].lines[3]
        assertTrue(line270.startsWith("更新記錄 1.0.0 至本版共 271 條"))
        assertTrue(line270.contains("譯表 1185 條"))
        assertTrue(line270.contains("全量測試 1901 例"))
        assertTrue(entry270.sections[0].lines[0].startsWith("M3E 第五版"))
    }

    @Test
    fun morePageCopyKeysStillTranslated() {
        // The more page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("更多功能", tr("更多功能", simp))
        assertEquals("More", tr("更多功能", en))
        assertEquals("功能导览", tr("功能導覽", simp))
        assertEquals("Feature guide", tr("功能導覽", en))
        assertEquals("主要功能都在这里，能直达的点一下就过去", tr("主要功能都在這裡，能直達的點一下就過去", simp))
        assertEquals("The main features are all here — tap one to jump straight to it", tr("主要功能都在這裡，能直達的點一下就過去", en))
        assertEquals("历史记录", tr("歷史記錄", simp))
        assertEquals("History", tr("歷史記錄", en))
        assertEquals("扫过和做过的都在这里，可搜、可删、可导出", tr("掃過和做過的都在這裡，可搜、可刪、可導出", simp))
        assertEquals("Everything you've scanned and made lives here — searchable, deletable, exportable", tr("掃過和做過的都在這裡，可搜、可刪、可導出", en))
        assertEquals("我的收藏", tr("我的收藏", simp))
        assertEquals("My favorites", tr("我的收藏", en))
        assertEquals("收藏的 %s 条都在这里", tr("收藏的 %s 條都在這裡", simp))
        assertEquals("Your %s favorited items are all here", tr("收藏的 %s 條都在這裡", en))
        assertEquals("还没有收藏，点历史记录里的星标就能收进来", tr("還沒有收藏，點歷史記錄裡的星標就能收進來", simp))
        assertEquals("Nothing favorited yet — tap the star on a history record to add it here", tr("還沒有收藏，點歷史記錄裡的星標就能收進來", en))
        assertEquals("设置", tr("設置", simp))
        assertEquals("Settings", tr("設置", en))
        assertEquals("通用、扫描、制作、外观、数据、权限、关于，都分好组了", tr("通用、掃描、製作、外觀、數據、權限、關於，都分好組了", simp))
        assertEquals("General, scan, create, appearance, data, permissions and about — all grouped", tr("通用、掃描、製作、外觀、數據、權限、關於，都分好組了", en))
        assertEquals("关于", tr("關於", simp))
        assertEquals("About", tr("關於", en))
        assertEquals("版本与更新记录", tr("版本與更新記錄", simp))
        assertEquals("Version and changelog", tr("版本與更新記錄", en))
    }
}
