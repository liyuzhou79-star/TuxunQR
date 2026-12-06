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
 * v1.0.274 — M3E ninth version, theme page. Second version of
 * the fourth M3E batch.
 *
 * Pins the one thing this version does: the theme page (one
 * intro line, the appearance-mode group, the interface-style
 * group, the four theme cards) is redrawn in the latest M3E
 * behind the interface-style switch while the classic theme
 * page is kept and only routed around. The UI-level pins (the
 * two layouts, the switch wiring) live in
 * hidden/i18n274_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the
 * table and the theme page's copy. The .273 / .272 nails stay
 * at their published numbers — a roll must never rewrite an
 * old entry's own words.
 *
 * Fourth batch (.274): the translation table size is pinned
 * with a >= guard (1201 here); the exact number is nailed only
 * in the closing version (.275).
 */
class M3EThemesPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog275Continuous() {
        assertEquals(275, Changelog.ENTRIES.size)
        assertEquals("1.0.274", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.274, no gaps.
        assertEquals(
            (0..274).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.273", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1201Keys() {
        // 1197 (v1.0.273) + 4 new v1.0.274 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourth batch (.274): >= guard (1201), exact number
        // only in the closing version (.275).
        assertTrue(AppStrings.TABLE.size >= 1201)
    }

    @Test
    fun entry274RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.274" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第九版：主题页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到主题页"))
        assertTrue(simpSections[0].lines[2].startsWith("主题页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 275 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, ninth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The theme page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.274 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry274ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.274" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.274" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry273And272RenderingNailsUnchanged() {
        // The v1.0.273 nail stays at its published numbers
        // (274 / 1197 / 1919) and the v1.0.272 nail at its own
        // (273 / 1193 / 1913) — a roll must never rewrite an old
        // entry's own words.
        val entry273 = Changelog.ENTRIES.first { it.version == "1.0.273" }
        val line273 = entry273.sections[0].lines[3]
        assertTrue(line273.startsWith("更新記錄 1.0.0 至本版共 274 條"))
        assertTrue(line273.contains("譯表 1197 條"))
        assertTrue(line273.contains("全量測試 1919 例"))
        assertTrue(entry273.sections[0].lines[0].startsWith("M3E 第八版"))
        val entry272 = Changelog.ENTRIES.first { it.version == "1.0.272" }
        val line272 = entry272.sections[0].lines[3]
        assertTrue(line272.startsWith("更新記錄 1.0.0 至本版共 273 條"))
        assertTrue(line272.contains("譯表 1193 條"))
        assertTrue(line272.contains("全量測試 1913 例"))
        assertTrue(entry272.sections[0].lines[0].startsWith("M3E 第七版"))
    }

    @Test
    fun themesPageCopyKeysStillTranslated() {
        // The theme page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("主题", tr("主題", simp))
        assertEquals("Theme", tr("主題", en))
        assertEquals("点一下就换，整个 App 立刻跟着变。", tr("點一下就換，整個 App 立刻跟著變。", simp))
        assertEquals("One tap switches it, and the whole app follows right away.", tr("點一下就換，整個 App 立刻跟著變。", en))
        assertEquals("外观模式", tr("外觀模式", simp))
        assertEquals("Appearance mode", tr("外觀模式", en))
        assertEquals("跟随系统", tr("跟隨系統", simp))
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("跟着手机的深色模式走", tr("跟著手機的深色模式走", simp))
        assertEquals("Follow the phone's dark mode", tr("跟著手機的深色模式走", en))
        assertEquals("浅色", tr("淺色", simp))
        assertEquals("Light", tr("淺色", en))
        assertEquals("一直用浅色", tr("一直用淺色", simp))
        assertEquals("Always light", tr("一直用淺色", en))
        assertEquals("深色", tr("深色", simp))
        assertEquals("Dark", tr("深色", en))
        assertEquals("一直用深色", tr("一直用深色", simp))
        assertEquals("Always dark", tr("一直用深色", en))
        assertEquals("界面风格", tr("界面風格", simp))
        assertEquals("Interface style", tr("界面風格", en))
        assertEquals("最新 M3E", tr("最新 M3E", simp))
        assertEquals("Latest M3E", tr("最新 M3E", en))
        assertEquals("新版 expressive 首页，大圆角、强调字阶与活泼动效", tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", simp))
        assertEquals("The new expressive home page — large corners, emphasised type and lively motion", tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", en))
        assertEquals("经典 UI", tr("經典 UI", simp))
        assertEquals("Classic UI", tr("經典 UI", en))
        assertEquals("原来的首页与配色，行为不变", tr("原來的首頁與配色，行為不變", simp))
        assertEquals("The original home page and colours, behaviour unchanged", tr("原來的首頁與配色，行為不變", en))
        assertEquals("主题色", tr("主題色", simp))
        assertEquals("Theme color", tr("主題色", en))
    }
}
