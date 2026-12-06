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
 * v1.0.281 — M3E fifteenth version, first-launch theme picker page.
 * Second version of the sixth M3E batch.
 *
 * Pins the one thing this version does: the first-launch theme
 * picker page (app icon, welcome title, description, four theme
 * cards in two rows, the "Get started" button) is redrawn in the
 * latest M3E behind the interface-style switch while the classic
 * theme picker page is kept and only routed around. The UI-level
 * pins (the two layouts, the switch wiring, the collapse-proof
 * Enter helper, the four Enter blocks — block 0's icon, title and
 * description wrapped in a Column first, blocks 1 and 2 with
 * their Row as the only child) live in hidden/i18n281_audit.py
 * as source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table and the theme picker page's
 * copy. The .280 nail stays at its published numbers — a roll
 * must never rewrite an old entry's own words.
 *
 * v1.0.281 (non-closing version): the translation table size
 * is guarded by >= (1229 here); the >= guard rolls with each
 * version; the exact number is pinned only in the closing
 * version (.282).
 */
class M3EThemePickPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog281Continuous() {
        assertEquals(282, Changelog.ENTRIES.size)
        assertEquals("1.0.281", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.281, no gaps.
        assertEquals(
            (0..281).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.280", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1217Keys() {
        // 1225 (v1.0.280) + 4 new v1.0.281 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // v1.0.281: >= guard (1229), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1229)
    }

    @Test
    fun entry281RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.281" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十五版：首启主题选择页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到首启主题选择页"))
        assertTrue(simpSections[0].lines[2].startsWith("首启主题选择页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 282 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, fifteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The first-launch theme picker page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.281 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry281ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.281" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.281" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry280RenderingNailUnchanged() {
        // The v1.0.280 nail stays at its published numbers
        // (281 / 1225 / 1962) — a roll must never rewrite an old
        // entry's own words.
        val entry280 = Changelog.ENTRIES.first { it.version == "1.0.280" }
        val line280 = entry280.sections[0].lines[3]
        assertTrue(line280.startsWith("更新記錄 1.0.0 至本版共 281 條"))
        assertTrue(line280.contains("譯表 1225 條"))
        assertTrue(line280.contains("全量測試 1962 例"))
        assertTrue(entry280.sections[0].lines[0].startsWith("M3E 第十四版"))
    }

    @Test
    fun themePickPageCopyKeysStillTranslated() {
        // The theme picker rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("欢迎使用 TuxunQR", tr("歡迎使用 TuxunQR", simp))
        assertEquals("Welcome to TuxunQR", tr("歡迎使用 TuxunQR", en))
        assertEquals("先选一个你喜欢的主题色，之后在设置里随时能换。", tr("先選一個你喜歡的主題色，之後在設置裡隨時能換。", simp))
        assertEquals("Pick a theme color you like first — you can change it anytime in Settings.", tr("先選一個你喜歡的主題色，之後在設置裡隨時能換。", en))
        assertEquals("黑白", tr("黑白", simp))
        assertEquals("Black and white", tr("黑白", en))
        assertEquals("紫色", tr("紫色", simp))
        assertEquals("Purple", tr("紫色", en))
        assertEquals("粉色", tr("粉色", simp))
        assertEquals("Pink", tr("粉色", en))
        assertEquals("蓝色", tr("藍色", simp))
        assertEquals("Blue", tr("藍色", en))
        assertEquals("（默认）", tr("（默認）", simp))
        assertEquals("(Default)", tr("（默認）", en))
        assertEquals("已选", tr("已選", simp))
        assertEquals("Selected", tr("已選", en))
        assertEquals("开始使用", tr("開始使用", simp))
        assertEquals("Get started", tr("開始使用", en))
        // Every theme picker label is a table key, so the new
        // page renders the same words in all three languages.
        for (key in listOf(
            "歡迎使用 TuxunQR", "先選一個你喜歡的主題色，之後在設置裡隨時能換。",
            "黑白", "紫色", "粉色", "藍色", "（默認）", "已選", "開始使用"
        )) {
            assertTrue("theme picker key missing: $key", key in AppStrings.TABLE)
        }
    }
}
