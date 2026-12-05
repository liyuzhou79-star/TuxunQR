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
 * v1.0.269 — M3E fourth version, settings page. Closing version
 * of the second M3E batch.
 *
 * Pins the one thing this version does: the settings page (the
 * level-1 hub with its seven group entries) is redrawn in the
 * latest M3E behind the interface-style switch while the classic
 * settings page is kept and only routed around. The five level-2
 * settings pages — scan switches, scan habits, create defaults,
 * general and language, data and cleanup — are untouched, so
 * every switch, radio and backup / restore / export / cleanup
 * flow keeps its old behaviour. The UI-level pins (the two
 * layouts, the switch wiring) live in hidden/i18n269_audit.py
 * as source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table and the settings page's copy.
 * The .268 / .267 / .233 nails stay at their published numbers —
 * a roll must never rewrite an old entry's own words.
 *
 * Closing-version rule: the translation table size is pinned
 * with an exact equality here and in every other suite file
 * (1181), replacing the >= guards the batch used while the
 * three versions were still landing one after another.
 */
class M3ESettingsPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog270Continuous() {
        assertEquals(270, Changelog.ENTRIES.size)
        assertEquals("1.0.269", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.269, no gaps.
        assertEquals(
            (0..269).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.268", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1181Keys() {
        // 1177 (v1.0.268) + 4 new v1.0.269 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Closing version: the exact number, not a >= guard.
        assertEquals(1181, AppStrings.TABLE.size)
    }

    @Test
    fun entry269RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.269" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四版：设置页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到设置页"))
        assertTrue(simpSections[0].lines[2].startsWith("设置页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 270 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, fourth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The settings page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.269 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry269ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.269" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.269" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry268RenderingNailUnchanged() {
        // The v1.0.268 nail stays at its published numbers
        // (269 / 1177 / 1889) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.268" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 269 條"))
        assertTrue(line.contains("譯表 1177 條"))
        assertTrue(line.contains("全量測試 1889 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第三版"))
    }

    @Test
    fun settingsPageCopyKeysStillTranslated() {
        // The settings page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("设置", tr("設置", simp))
        assertEquals("Settings", tr("設置", en))
        assertEquals("扫描", tr("掃描", simp))
        assertEquals("Scan", tr("掃描", en))
        assertEquals("制作", tr("製作", simp))
        assertEquals("Create", tr("製作", en))
        assertEquals("通用", tr("通用", simp))
        assertEquals("General", tr("通用", en))
        assertEquals("外观", tr("外觀", simp))
        assertEquals("Appearance", tr("外觀", en))
        assertEquals("数据", tr("數據", simp))
        assertEquals("Data", tr("數據", en))
        assertEquals("权限", tr("權限", simp))
        assertEquals("Permissions", tr("權限", en))
        assertEquals("关于", tr("關於", simp))
        assertEquals("About", tr("關於", en))
    }
}
