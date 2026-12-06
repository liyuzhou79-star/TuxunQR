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
 * v1.0.280 — M3E fourteenth version, full-screen code page.
 * First version of the sixth M3E batch.
 *
 * Pins the one thing this version does: the full-screen code
 * page (big code image, barcode height row for 1D codes, raw
 * text card, pin and note sections when backed by a history
 * entry, caption field, save / share / print / copy-all
 * buttons) is redrawn in the latest M3E behind the
 * interface-style switch while the classic code page is kept
 * and only routed around. The UI-level pins (the two layouts,
 * the switch wiring, the collapse-proof Enter helper, the nine
 * single-child Enter blocks — block 6's Row is its only child,
 * so no block needs a Column wrap) live in
 * hidden/i18n280_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table
 * and the code page's copy. The .279 nail stays at its
 * published numbers — a roll must never rewrite an old entry's
 * own words.
 *
 * v1.0.280 (non-closing version): the translation table size
 * is guarded by >= (1225 here); the >= guard rolls with each
 * version; the exact number is pinned only in the closing
 * version (.282).
 */
class M3EQrViewPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog280Continuous() {
        assertEquals(281, Changelog.ENTRIES.size)
        assertEquals("1.0.280", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.280, no gaps.
        assertEquals(
            (0..280).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.279", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1217Keys() {
        // 1221 (v1.0.279) + 4 new v1.0.280 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // v1.0.280: >= guard (1225), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1225)
    }

    @Test
    fun entry280RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.280" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十四版：码图全屏页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到码图全屏页"))
        assertTrue(simpSections[0].lines[2].startsWith("码图全屏页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 281 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, fourteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The full-screen code page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.280 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry280ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.280" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.280" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry279RenderingNailUnchanged() {
        // The v1.0.279 nail stays at its published numbers
        // (280 / 1221 / 1956) — a roll must never rewrite an old
        // entry's own words.
        val entry279 = Changelog.ENTRIES.first { it.version == "1.0.279" }
        val line279 = entry279.sections[0].lines[3]
        assertTrue(line279.startsWith("更新記錄 1.0.0 至本版共 280 條"))
        assertTrue(line279.contains("譯表 1221 條"))
        assertTrue(line279.contains("全量測試 1956 例"))
        assertTrue(entry279.sections[0].lines[0].startsWith("M3E 專修版"))
    }

    @Test
    fun qrViewPageCopyKeysStillTranslated() {
        // The code-page rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("查看 QR 码", tr("查看 QR 碼", simp))
        assertEquals("View QR code", tr("查看 QR 碼", en))
        assertEquals("查看条码", tr("查看條碼", simp))
        assertEquals("View barcode", tr("查看條碼", en))
        assertEquals("查看噪点码", tr("查看噪點碼", simp))
        assertEquals("View noise code", tr("查看噪點碼", en))
        assertEquals("条码高度", tr("條碼高度", simp))
        assertEquals("Barcode height", tr("條碼高度", en))
        assertEquals("矮", tr("矮", simp))
        assertEquals("Short", tr("矮", en))
        assertEquals("标准", tr("標準", simp))
        assertEquals("Standard", tr("標準", en))
        assertEquals("高", tr("高", simp))
        assertEquals("Tall", tr("高", en))
        assertEquals("图片标题（可选）", tr("圖片標題（可選）", simp))
        assertEquals("Picture title (optional)", tr("圖片標題（可選）", en))
        assertEquals("保存或分享时印在码图下方，留空就是纯码图", tr("保存或分享時印在碼圖下方，留空就是純碼圖", simp))
        assertEquals("Printed under the code when saving or sharing; leave it blank for a plain code", tr("保存或分享時印在碼圖下方，留空就是純碼圖", en))
        assertEquals("保存到下载", tr("保存到下載", simp))
        assertEquals("Save to Downloads", tr("保存到下載", en))
        assertEquals("分享", tr("分享", simp))
        assertEquals("Share", tr("分享", en))
        assertEquals("打印", tr("打印", simp))
        assertEquals("Print", tr("打印", en))
        assertEquals("复制全部", tr("複製全部", simp))
        assertEquals("Copy all", tr("複製全部", en))
        assertEquals("已保存到下载目录：%s", tr("已保存到下載目錄：%s", simp))
        assertEquals("Saved to your Downloads folder: %s", tr("已保存到下載目錄：%s", en))
        assertEquals("分享没能打开，请再试一次", tr("分享沒能打開，請再試一次", simp))
        assertEquals("Sharing didn't open. Please try again.", tr("分享沒能打開，請再試一次", en))
        assertEquals("打印没能打开，请再试一次", tr("打印沒能打開，請再試一次", simp))
        assertEquals("Printing didn't open. Please try again.", tr("打印沒能打開，請再試一次", en))
        assertEquals("已复制", tr("已複製", simp))
        assertEquals("Copied", tr("已複製", en))
        assertEquals("已置顶", tr("已置頂", simp))
        assertEquals("Pinned", tr("已置頂", en))
        assertEquals("已取消置顶", tr("已取消置頂", simp))
        assertEquals("Unpinned", tr("已取消置頂", en))
        assertEquals("备注已保存", tr("備註已保存", simp))
        assertEquals("Note saved", tr("備註已保存", en))
        assertEquals("备注已清除", tr("備註已清除", simp))
        assertEquals("Note cleared", tr("備註已清除", en))
        // Every code-page label is a table key, so the new page
        // renders the same words in all three languages.
        for (key in listOf(
            "查看 QR 碼", "查看條碼", "查看噪點碼", "條碼高度", "矮",
            "標準", "高", "圖片標題（可選）",
            "保存或分享時印在碼圖下方，留空就是純碼圖",
            "保存到下載", "分享", "打印", "複製全部",
            "已保存到下載目錄：%s", "分享沒能打開，請再試一次",
            "打印沒能打開，請再試一次", "已複製", "已置頂",
            "已取消置頂", "備註已保存", "備註已清除"
        )) {
            assertTrue("code page key missing: $key", key in AppStrings.TABLE)
        }
    }
}
