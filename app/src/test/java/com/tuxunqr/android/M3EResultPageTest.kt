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
 * v1.0.268 — M3E third version, result page.
 *
 * Pins the one thing this version does: the result page is redrawn
 * in the latest M3E behind the interface-style switch while the
 * classic result page is kept and only routed around. The result
 * page keeps its eleven content cards, payment banner, medical
 * card, action grid, long-press selection copy and image card
 * exactly as they were. The UI-level pins (the two layouts, the
 * switch wiring) live in hidden/i18n268_audit.py as source checks;
 * this file pins everything the JVM suite can reach: the changelog,
 * the table and the result page's copy. The .267 / .266 / .233
 * nails stay at their published numbers — a roll must never
 * rewrite an old entry's own words.
 */
class M3EResultPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog269Continuous() {
        assertEquals(269, Changelog.ENTRIES.size)
        assertEquals("1.0.268", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.268, no gaps.
        assertEquals(
            (0..268).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.267", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1177Keys() {
        // 1173 (v1.0.267) + 4 new v1.0.268 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // This batch pins the table size with >=; the exact
        // number is pinned only in the closing version (.269).
        assertTrue(AppStrings.TABLE.size >= 1177)
    }

    @Test
    fun entry268RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.268" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三版：结果页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到结果页"))
        assertTrue(simpSections[0].lines[2].startsWith("结果页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 269 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, third version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The result page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.268 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry268ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.268" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.268" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry267RenderingNailUnchanged() {
        // The v1.0.267 nail stays at its published numbers
        // (268 / 1173 / 1883) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.267" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 268 條"))
        assertTrue(line.contains("譯表 1173 條"))
        assertTrue(line.contains("全量測試 1883 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第二版"))
    }

    @Test
    fun resultPageCopyKeysStillTranslated() {
        // The result page rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all three
        // languages, so no label was renamed or dropped.
        assertEquals("扫描结果", tr("掃描結果", simp))
        assertEquals("Scan result", tr("掃描結果", en))
        assertEquals("再扫一个", tr("再掃一個", simp))
        assertEquals("Scan another", tr("再掃一個", en))
        assertEquals("复制全部", tr("複製全部", simp))
        assertEquals("Copy all", tr("複製全部", en))
        assertEquals("生成同款码", tr("生成同款碼", simp))
        assertEquals("Generate the same code", tr("生成同款碼", en))
        assertEquals("存成图片卡", tr("存成圖片卡", simp))
        assertEquals("Save as image card", tr("存成圖片卡", en))
        assertEquals("打开网址", tr("打開網址", simp))
        assertEquals("Open link", tr("打開網址", en))
    }
}
