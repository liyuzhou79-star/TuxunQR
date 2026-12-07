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
 * v1.0.279 — M3E fix version: the 22 multi-child Enter blocks are
 * each wrapped in a Column, and the remaining 14 AnimatedVisibility
 * -style Enter helpers are switched to the collapse-proof form.
 *
 * No new page, no new copy, no new button: the fix changes layout
 * structure only, so the UI-level pins (each of the 22 blocks wraps
 * its children in a Column with 12dp between rows and 4dp between
 * a group title and its cards; all 17 helpers collapse-proof; the
 * Classic layouts byte-identical to the remote v1.0.278 originals;
 * the other 75 call sites untouched) live in hidden/i18n279_audit.py
 * as source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table and the .279 entry's own words.
 * The .278 nail stays at its published numbers — a roll must never
 * rewrite an old entry's own words.
 *
 * Thirteenth batch (.303): the translation table size is nailed
 * exact (1317 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EColumnWrapTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog280Continuous() {
        assertEquals(304, Changelog.ENTRIES.size)
        assertEquals("1.0.303", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.303, no gaps.
        assertEquals(
            (0..303).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.302", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1221Keys() {
        // 1217 (v1.0.278) + 4 new v1.0.279 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.303): exact pin (1317), closing version.
        assertEquals(1317, AppStrings.TABLE.size)
    }

    @Test
    fun entry279RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.279" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 专修版：全仓 22 块多子女 Enter 块逐个包 Column"))
        assertTrue(simpSections[0].lines[1].startsWith("主题页与导览页优先修"))
        assertTrue(simpSections[0].lines[2].startsWith("本版只修结构不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 280 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E fix version"))
        assertTrue(enSections[0].lines[1].startsWith("The theme page and the guide page"))
        assertTrue(enSections[0].lines[2].startsWith("This version only fixes structure"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.279 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry279ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.279" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.279" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry278RenderingNailUnchanged() {
        // The v1.0.278 nail stays at its published numbers
        // (279 / 1217 / 1950) — a roll must never rewrite an old
        // entry's own words.
        val entry278 = Changelog.ENTRIES.first { it.version == "1.0.278" }
        val line278 = entry278.sections[0].lines[3]
        assertTrue(line278.startsWith("更新記錄 1.0.0 至本版共 279 條"))
        assertTrue(line278.contains("譯表 1217 條"))
        assertTrue(line278.contains("全量測試 1950 例"))
        assertTrue(entry278.sections[0].lines[0].startsWith("M3E 第十三版"))
    }

    @Test
    fun entry279CountsLinePinsNumbers() {
        // The new entry's counts line pins this version's own
        // published numbers in all three languages (280 / 1221 /
        // 1956) — the same numbers the release notes and this
        // test file's own header carry.
        val current = Changelog.ENTRIES.first { it.version == "1.0.279" }
        val line = current.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 280 條"))
        assertTrue(line.contains("譯表 1221 條"))
        assertTrue(line.contains("全量測試 1956 例"))
        val simpLine = tr(line, simp)
        assertTrue(simpLine.contains("共 280 条"))
        assertTrue(simpLine.contains("译表 1221 条"))
        assertTrue(simpLine.contains("全量测试 1956 例"))
        val enLine = tr(line, en)
        assertTrue(enLine.contains("280 entries"))
        assertTrue(enLine.contains("1221 keys"))
        assertTrue(enLine.contains("1956 tests"))
    }
}
