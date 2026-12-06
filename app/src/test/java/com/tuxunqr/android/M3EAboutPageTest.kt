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
 * v1.0.273 — M3E eighth version, about page. First version of
 * the fourth M3E batch.
 *
 * Pins the one thing this version does: the about page (header,
 * FAQ entry, current version card on top, older versions below,
 * licence note) is redrawn in the latest M3E behind the
 * interface-style switch while the classic about page is kept
 * and only routed around. The UI-level pins (the two layouts,
 * the switch wiring) live in hidden/i18n273_audit.py as source
 * checks; this file pins everything the JVM suite can reach:
 * the changelog, the table and the about page's copy. The .272
 * / .271 / .233 nails stay at their published numbers — a roll
 * must never rewrite an old entry's own words.
 *
 * Fourth batch (.273): the translation table size is pinned
 * with a >= guard (1197 here); the exact number is nailed only
 * in the closing version (.275).
 */
class M3EAboutPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog274Continuous() {
        assertEquals(274, Changelog.ENTRIES.size)
        assertEquals("1.0.273", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.273, no gaps.
        assertEquals(
            (0..273).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.272", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1197Keys() {
        // 1193 (v1.0.272) + 4 new v1.0.273 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourth batch (.273): >= guard (1197), exact number
        // only in the closing version (.275).
        assertTrue(AppStrings.TABLE.size >= 1197)
    }

    @Test
    fun entry273RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.273" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第八版：关于页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到关于页"))
        assertTrue(simpSections[0].lines[2].startsWith("关于页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 274 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, eighth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The about page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.273 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry273ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.273" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.273" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry272And271RenderingNailsUnchanged() {
        // The v1.0.272 nail stays at its published numbers
        // (273 / 1193 / 1913) and the v1.0.271 nail at its own
        // (272 / 1189 / 1907) — a roll must never rewrite an old
        // entry's own words.
        val entry272 = Changelog.ENTRIES.first { it.version == "1.0.272" }
        val line272 = entry272.sections[0].lines[3]
        assertTrue(line272.startsWith("更新記錄 1.0.0 至本版共 273 條"))
        assertTrue(line272.contains("譯表 1193 條"))
        assertTrue(line272.contains("全量測試 1913 例"))
        assertTrue(entry272.sections[0].lines[0].startsWith("M3E 第七版"))
        val entry271 = Changelog.ENTRIES.first { it.version == "1.0.271" }
        val line271 = entry271.sections[0].lines[3]
        assertTrue(line271.startsWith("更新記錄 1.0.0 至本版共 272 條"))
        assertTrue(line271.contains("譯表 1189 條"))
        assertTrue(line271.contains("全量測試 1907 例"))
        assertTrue(entry271.sections[0].lines[0].startsWith("M3E 第六版"))
    }

    @Test
    fun aboutPageCopyKeysStillTranslated() {
        // The about page rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("关于", tr("關於", simp))
        assertEquals("About", tr("關於", en))
        assertEquals("免费开源的 QR 码与条码扫描器，本地识别、无广告、无追踪。", tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", simp))
        assertEquals("A free, open-source QR code and barcode scanner. Everything is recognized on your device — no ads, no tracking.", tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", en))
        assertEquals("常见问题", tr("常見問題", simp))
        assertEquals("FAQ", tr("常見問題", en))
        assertEquals("用之前先看看，常见的小问题都在这里", tr("用之前先看看，常見的小問題都在這裡", simp))
        assertEquals("Have a look before you start — the common little questions are all here", tr("用之前先看看，常見的小問題都在這裡", en))
        assertEquals("更新记录 · v%s", tr("更新記錄 · v%s", simp))
        assertEquals("Changelog · v%s", tr("更新記錄 · v%s", en))
        assertEquals("以前的版本", tr("以前的版本", simp))
        assertEquals("Older versions", tr("以前的版本", en))
        assertEquals("开源许可：本 App 以 GPLv3 发布；扫码与生成使用 ZXing（Apache 2.0），相机使用 CameraX。\n", tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", simp))
        assertEquals("Open source: this app is released under GPLv3; scanning and generation use ZXing (Apache 2.0), and the camera uses CameraX.\n", tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", en))
        assertEquals("源代码：github.com/liyuzhou79-star/TuxunQR", tr("源代碼：github.com/liyuzhou79-star/TuxunQR", simp))
        assertEquals("Source code: github.com/liyuzhou79-star/TuxunQR", tr("源代碼：github.com/liyuzhou79-star/TuxunQR", en))
    }
}
