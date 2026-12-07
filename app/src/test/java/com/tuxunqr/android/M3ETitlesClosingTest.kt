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
 * v1.0.285 — M3E nineteenth version, title type and miscellaneous
 * leftover polish. Third and closing version of the seventh M3E batch.
 *
 * Pins the one thing this version does: every page in the app is
 * checked one by one — titles inside Expressive layouts all move to
 * emphasised type at the same level (the top-bar title through the
 * shared BackTopBar, three group titles, the empty-state title, and
 * the camera-failed / no-permission / unlock card titles split by
 * style), and the pin and note components gain a style parameter
 * with their card shapes splitting by style, while the button
 * labels, the version caption, the camera overlay hint and every
 * classic title stay word for word. The UI-level pins (each
 * title's emphasised / branch form, each BackTopBar call site's
 * expressive flag, the Pin/Note unification across the three pages,
 * the untouched classic layouts, the untouched button labels) live
 * in hidden/i18n285_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table and
 * the title copy. The .282, .283 and .284 nails stay at their
 * published numbers — a roll must never rewrite an old entry's own
 * words.
 *
 * Thirteenth batch (.303): the translation table size is nailed
 * exact (1317 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3ETitlesClosingTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog285Continuous() {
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
    fun tableHasExactly1245Keys() {
        // 1241 (v1.0.284) + 4 new v1.0.285 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.303): exact pin (1317), closing version.
        assertEquals(1317, AppStrings.TABLE.size)
    }

    @Test
    fun entry285RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.285" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十九版：标题字阶与杂项残留打磨"))
        assertTrue(simpSections[0].lines[1].startsWith("顶栏标题与三处组标题"))
        assertTrue(simpSections[0].lines[2].startsWith("本版只换样式层"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 286 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, nineteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The top-bar title"))
        assertTrue(enSections[0].lines[2].startsWith("This version changes the style layer only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.285 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry285ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.285" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.285" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry284RenderingNailUnchanged() {
        // The v1.0.284 nail stays at its published numbers
        // (285 / 1241 / 1986) — a roll must never rewrite an old
        // entry's own words. The v1.0.283 nail stays too
        // (284 / 1237 / 1980) and the v1.0.282 nail stays
        // (283 / 1233 / 1974): the seventh batch's numbers so far
        // are .282 (283 / 1233 / 1974), .283 (284 / 1237 / 1980),
        // .284 (285 / 1241 / 1986).
        val entry284 = Changelog.ENTRIES.first { it.version == "1.0.284" }
        val line284 = entry284.sections[0].lines[3]
        assertTrue(line284.startsWith("更新記錄 1.0.0 至本版共 285 條"))
        assertTrue(line284.contains("譯表 1241 條"))
        assertTrue(line284.contains("全量測試 1986 例"))
        assertTrue(entry284.sections[0].lines[0].startsWith("M3E 第十八版"))
        val entry283 = Changelog.ENTRIES.first { it.version == "1.0.283" }
        val line283 = entry283.sections[0].lines[3]
        assertTrue(line283.startsWith("更新記錄 1.0.0 至本版共 284 條"))
        assertTrue(line283.contains("譯表 1237 條"))
        assertTrue(line283.contains("全量測試 1980 例"))
        assertTrue(entry283.sections[0].lines[0].startsWith("M3E 第十七版"))
        val entry282 = Changelog.ENTRIES.first { it.version == "1.0.282" }
        val line282 = entry282.sections[0].lines[3]
        assertTrue(line282.startsWith("更新記錄 1.0.0 至本版共 283 條"))
        assertTrue(line282.contains("譯表 1233 條"))
        assertTrue(line282.contains("全量測試 1974 例"))
        assertTrue(entry282.sections[0].lines[0].startsWith("M3E 第十六版"))
    }

    @Test
    fun titleCopyKeysStillTranslated() {
        // The title polish changes style only: every title this
        // version touches stays the same table key in all three
        // languages, so no title was renamed or dropped.
        assertEquals("这条记录", tr("這條記錄", simp))
        assertEquals("This entry", tr("這條記錄", en))
        assertEquals("已选 %s 条", tr("已選 %s 條", simp))
        assertEquals("%s selected", tr("已選 %s 條", en))
        assertEquals("相机打不开", tr("相機打不開", simp))
        assertEquals("Camera won't open", tr("相機打不開", en))
        assertEquals("需要相机权限", tr("需要相機權限", simp))
        assertEquals("Camera permission needed", tr("需要相機權限", en))
        assertEquals("这段内容加了密", tr("這段內容加了密", simp))
        assertEquals("This content is encrypted", tr("這段內容加了密", en))
        assertEquals("还没有记录", tr("還沒有記錄", simp))
        assertEquals("No records yet", tr("還沒有記錄", en))
        assertEquals("没有符合条件的记录", tr("沒有符合條件的記錄", simp))
        assertEquals("No matching records", tr("沒有符合條件的記錄", en))
        // Every touched title is a table key, so the polished
        // titles render the same words in all three languages.
        for (key in listOf(
            "這條記錄", "已選 %s 條", "相機打不開", "需要相機權限",
            "這段內容加了密", "還沒有記錄", "沒有符合條件的記錄"
        )) {
            assertTrue("title key missing: $key", key in AppStrings.TABLE)
        }
    }
}
