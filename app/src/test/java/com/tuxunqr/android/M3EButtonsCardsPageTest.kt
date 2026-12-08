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
 * v1.0.284 — M3E eighteenth version, buttons and cards leftover polish.
 * Second version of the seventh M3E batch.
 *
 * Pins the one thing this version does: the home, scan, result and
 * history pages are checked one by one — every button inside an
 * Expressive layout moves to ButtonDefaults.shapes() and every card
 * shape unifies on extraLarge, while the classic buttons and cards
 * stay word for word and the icon buttons are untouched (they are
 * outside this batch's button list: the 1.5.0 default is
 * IconButtonDefaults.standardShape, so passing shapes() would not
 * be a no-op). The UI-level pins (each button's shapes() / branch,
 * each card's extraLarge / branch, the untouched classic three
 * layouts, the untouched icon buttons, the untouched Pin/Note
 * sections) live in hidden/i18n284_audit.py as source checks; this
 * file pins everything the JVM suite can reach: the changelog, the
 * table and the button copy. The .281, .282 and .283 nails stay at
 * their published numbers — a roll must never rewrite an old
 * entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EButtonsCardsPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog284Continuous() {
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
    fun tableHasAtLeast1241Keys() {
        // 1237 (v1.0.283) + 4 new v1.0.284 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry284RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.284" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十八版：按钮与卡片残留打磨"))
        assertTrue(simpSections[0].lines[1].startsWith("扫码页低光卡「开启」钮"))
        assertTrue(simpSections[0].lines[2].startsWith("本版只换样式层"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 285 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, eighteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The low-light card's"))
        assertTrue(enSections[0].lines[2].startsWith("This version changes the style layer only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.284 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry284ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.284" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.284" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry283RenderingNailUnchanged() {
        // The v1.0.283 nail stays at its published numbers
        // (284 / 1237 / 1980) — a roll must never rewrite an old
        // entry's own words. The v1.0.282 nail stays too
        // (283 / 1233 / 1974) and the v1.0.281 nail stays
        // (282 / 1229 / 1968): the seventh batch's numbers so far
        // are .281 (282 / 1229 / 1968), .282 (283 / 1233 / 1974),
        // .283 (284 / 1237 / 1980).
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
        val entry281 = Changelog.ENTRIES.first { it.version == "1.0.281" }
        val line281 = entry281.sections[0].lines[3]
        assertTrue(line281.startsWith("更新記錄 1.0.0 至本版共 282 條"))
        assertTrue(line281.contains("譯表 1229 條"))
        assertTrue(line281.contains("全量測試 1968 例"))
        assertTrue(entry281.sections[0].lines[0].startsWith("M3E 第十五版"))
    }

    @Test
    fun buttonCopyKeysStillTranslated() {
        // The button/card polish changes style only: every button
        // label on the four pages stays the same table key in all
        // three languages, so no label was renamed or dropped.
        assertEquals("开启", tr("開啟", simp))
        assertEquals("Turn on", tr("開啟", en))
        assertEquals("收起", tr("收起", simp))
        assertEquals("Collapse", tr("收起", en))
        assertEquals("展开", tr("展開", simp))
        assertEquals("Expand", tr("展開", en))
        assertEquals("导出本批", tr("導出本批", simp))
        assertEquals("Export this batch", tr("導出本批", en))
        assertEquals("重试", tr("重試", simp))
        assertEquals("Retry", tr("重試", en))
        assertEquals("从相册导入", tr("從相冊導入", simp))
        assertEquals("Import from gallery", tr("從相冊導入", en))
        assertEquals("去系统设置开启", tr("去系統設置開啟", simp))
        assertEquals("Turn it on in system settings", tr("去系統設置開啟", en))
        assertEquals("授予相机权限", tr("授予相機權限", simp))
        assertEquals("Grant camera permission", tr("授予相機權限", en))
        assertEquals("清除筛选", tr("清除篩選", simp))
        assertEquals("Clear filters", tr("清除篩選", en))
        assertEquals("去扫一个", tr("去掃一個", simp))
        assertEquals("Go scan one", tr("去掃一個", en))
        assertEquals("显示", tr("顯示", simp))
        assertEquals("Show", tr("顯示", en))
        assertEquals("隐藏", tr("隱藏", simp))
        assertEquals("Hide", tr("隱藏", en))
        assertEquals("解开", tr("解開", simp))
        assertEquals("Unlock", tr("解開", en))
        // Every polished button's label is a table key, so the
        // polished buttons render the same words in all three
        // languages.
        for (key in listOf(
            "開啟", "收起", "展開", "導出本批", "重試", "從相冊導入",
            "去系統設置開啟", "授予相機權限", "清除篩選", "去掃一個",
            "顯示", "隱藏", "解開"
        )) {
            assertTrue("button key missing: $key", key in AppStrings.TABLE)
        }
    }
}
