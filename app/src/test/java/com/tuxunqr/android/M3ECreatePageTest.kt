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
 * v1.0.271 — M3E sixth version, create page. Second version of
 * the third M3E batch.
 *
 * Pins the one thing this version does: the create page (eleven
 * content forms, format dropdown, single preview, barcode height
 * tiers, batch generation, drafts / templates and the three
 * encrypted forms) is redrawn in the latest M3E behind the
 * interface-style switch while the classic create page is kept
 * and only routed around. The UI-level pins (the two layouts,
 * the switch wiring) live in hidden/i18n271_audit.py as source
 * checks; this file pins everything the JVM suite can reach:
 * the changelog, the table and the create page's copy. The .270
 * / .269 / .233 nails stay at their published numbers — a roll
 * must never rewrite an old entry's own words.
 *
 * Thirteenth batch (.303): the translation table size is nailed
 * exact (1317 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3ECreatePageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog272Continuous() {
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
    fun tableHasAtLeast1189Keys() {
        // 1185 (v1.0.270) + 4 new v1.0.271 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.303): exact pin (1317), closing version.
        assertEquals(1317, AppStrings.TABLE.size)
    }

    @Test
    fun entry271RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.271" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第六版：制作页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到制作页"))
        assertTrue(simpSections[0].lines[2].startsWith("制作页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 272 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, sixth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The create page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.271 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry271ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.271" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.271" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry270RenderingNailUnchanged() {
        // The v1.0.270 nail stays at its published numbers
        // (271 / 1185 / 1901) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.270" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 271 條"))
        assertTrue(line.contains("譯表 1185 條"))
        assertTrue(line.contains("全量測試 1901 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第五版"))
    }

    @Test
    fun createPageCopyKeysStillTranslated() {
        // The create page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("制作QR", tr("製作QR", simp))
        assertEquals("Make QR", tr("製作QR", en))
        assertEquals("批量生成", tr("批量生成", simp))
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("常用模板", tr("常用模板", simp))
        assertEquals("Common templates", tr("常用模板", en))
        assertEquals("存为模板", tr("存為模板", simp))
        assertEquals("Save as template", tr("存為模板", en))
        assertEquals("填入范例", tr("填入範例", simp))
        assertEquals("Fill in a sample", tr("填入範例", en))
        assertEquals("生成 QR 码", tr("生成 QR 碼", simp))
        assertEquals("Make a QR code", tr("生成 QR 碼", en))
        assertEquals("生成条码", tr("生成條碼", simp))
        assertEquals("Make a barcode", tr("生成條碼", en))
        assertEquals("保存到下载", tr("保存到下載", simp))
        assertEquals("Save to Downloads", tr("保存到下載", en))
        assertEquals("分享", tr("分享", simp))
        assertEquals("Share", tr("分享", en))
        assertEquals("打印", tr("打印", simp))
        assertEquals("Print", tr("打印", en))
        assertEquals("保存尺寸（像素）", tr("保存尺寸（像素）", simp))
        assertEquals("Save size (pixels)", tr("保存尺寸（像素）", en))
        assertEquals("条码高度", tr("條碼高度", simp))
        assertEquals("Barcode height", tr("條碼高度", en))
        assertEquals("颜色", tr("顏色", simp))
        assertEquals("Color", tr("顏色", en))
        assertEquals("纠错等级（越高越耐遮挡，码也越密）", tr("糾錯等級（越高越耐遮擋，碼也越密）", simp))
        assertEquals("Error correction level (higher survives more damage, but the code gets denser)", tr("糾錯等級（越高越耐遮擋，碼也越密）", en))
        assertEquals("中心放 App 图标", tr("中心放 App 圖標", simp))
        assertEquals("App icon in the middle", tr("中心放 App 圖標", en))
        assertEquals("图片标题（可选）", tr("圖片標題（可選）", simp))
        assertEquals("Picture title (optional)", tr("圖片標題（可選）", en))
        assertEquals("从文件导入", tr("從文件導入", simp))
        assertEquals("Import from file", tr("從文件導入", en))
    }
}
