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
 * v1.0.283 — M3E seventeenth version, dialogs and overlays.
 * First version of the seventh M3E batch.
 *
 * Pins the one thing this version does: all 15 AlertDialogs are
 * checked one by one against the Beta dialog recipe (shape =
 * shapes.extraLarge, title emphasised) — the Expressive and
 * shared dialogs gain the shape, the emphasised title and
 * ButtonDefaults.shapes() on their buttons, the classic dialogs
 * stay word for word, CodeFullscreenDialog stays a deliberate
 * black viewer, and the four black hint strips (freeze layer x3,
 * multi-code picker x1) move to the small shape token. The
 * UI-level pins (each dialog's shape / title / buttons, the
 * untouched classic four, the untouched viewer, the four strips
 * and the untouched marker discs) live in
 * hidden/i18n283_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table
 * and the dialog copy. The .280, .281 and .282 nails stay at
 * their published numbers — a roll must never rewrite an old
 * entry's own words.
 *
 * Thirteenth batch (.303): the translation table size is nailed
 * exact (1317 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EDialogsPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog283Continuous() {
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
    fun tableHasAtLeast1237Keys() {
        // 1233 (v1.0.282) + 4 new v1.0.283 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.303): exact pin (1317), closing version.
        assertEquals(1317, AppStrings.TABLE.size)
    }

    @Test
    fun entry283RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.283" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十七版：对话框与浮层按最新 M3E 打磨"))
        assertTrue(simpSections[0].lines[1].startsWith("共用对话框（备注编辑、分享失败、批量导出）"))
        assertTrue(simpSections[0].lines[2].startsWith("本版只换样式层"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 284 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, seventeenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The shared dialogs"))
        assertTrue(enSections[0].lines[2].startsWith("This version changes the style layer only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.283 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry283ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.283" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.283" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry282RenderingNailUnchanged() {
        // The v1.0.282 nail stays at its published numbers
        // (283 / 1233 / 1974) — a roll must never rewrite an old
        // entry's own words. The v1.0.281 nail stays too
        // (282 / 1229 / 1968) and the v1.0.280 nail stays
        // (281 / 1225 / 1962): the seventh batch's numbers so far
        // are .280 (281 / 1225 / 1962), .281 (282 / 1229 / 1968),
        // .282 (283 / 1233 / 1974).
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
        val entry280 = Changelog.ENTRIES.first { it.version == "1.0.280" }
        val line280 = entry280.sections[0].lines[3]
        assertTrue(line280.startsWith("更新記錄 1.0.0 至本版共 281 條"))
        assertTrue(line280.contains("譯表 1225 條"))
        assertTrue(line280.contains("全量測試 1962 例"))
        assertTrue(entry280.sections[0].lines[0].startsWith("M3E 第十四版"))
    }

    @Test
    fun dialogCopyKeysStillTranslated() {
        // The dialog polish changes style only: every dialog
        // title and button label stays the same table key in all
        // three languages, so no label was renamed or dropped.
        assertEquals("备注", tr("備註", simp))
        assertEquals("Note", tr("備註", en))
        assertEquals("保存", tr("保存", simp))
        assertEquals("Save", tr("保存", en))
        assertEquals("清除备注", tr("清除備註", simp))
        assertEquals("Clear note", tr("清除備註", en))
        assertEquals("取消", tr("取消", simp))
        assertEquals("Cancel", tr("取消", en))
        assertEquals("没找到码", tr("沒找到碼", simp))
        assertEquals("No code found", tr("沒找到碼", en))
        assertEquals("导出本批", tr("導出本批", simp))
        assertEquals("Export this batch", tr("導出本批", en))
        assertEquals("清空全部记录？", tr("清空全部記錄？", simp))
        assertEquals("Clear all records?", tr("清空全部記錄？", en))
        assertEquals("打开这个网址？", tr("打開這個網址？", simp))
        assertEquals("Open this link?", tr("打開這個網址？", en))
        assertEquals("照样打开", tr("照樣打開", simp))
        assertEquals("Open anyway", tr("照樣打開", en))
        assertEquals("导出历史记录", tr("導出歷史記錄", simp))
        assertEquals("Export history", tr("導出歷史記錄", en))
        assertEquals("导入结果", tr("導入結果", simp))
        assertEquals("Import result", tr("導入結果", en))
        assertEquals("结束连续扫描？", tr("結束連續掃描？", simp))
        assertEquals("End continuous scanning?", tr("結束連續掃描？", en))
        // Every dialog title and button label is a table key, so
        // the polished dialogs render the same words in all
        // three languages.
        for (key in listOf(
            "備註", "保存", "清除備註", "取消", "沒找到碼",
            "導出本批", "清空全部記錄？", "打開這個網址？", "照樣打開",
            "導出歷史記錄", "導入結果", "結束連續掃描？"
        )) {
            assertTrue("dialog key missing: $key", key in AppStrings.TABLE)
        }
    }
}
