package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.276 — M3E eleventh version, feature guide page. First
 * version of the fifth M3E batch.
 *
 * Pins the one thing this version does: the feature guide page
 * (intro line plus four groups with 25 entries) is redrawn in
 * the latest M3E behind the interface-style switch while the
 * classic guide page is kept and only routed around. The UI-level
 * pins (the two layouts, the switch wiring, the collapse-proof
 * Enter helper) live in hidden/i18n276_audit.py as source checks;
 * this file pins everything the JVM suite can reach: the
 * changelog, the table and the guide page's copy. The .275 nail
 * stays at its published numbers — a roll must never rewrite
 * an old entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EGuidePageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog277Continuous() {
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
    fun tableHasAtLeast1209Keys() {
        // 1205 (v1.0.275) + 4 new v1.0.276 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry276RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.276" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十一版：功能导览页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到功能导览页"))
        assertTrue(simpSections[0].lines[2].startsWith("功能导览页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 277 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, eleventh version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The feature guide page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.276 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry276ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.276" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.276" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry275RenderingNailUnchanged() {
        // The v1.0.275 nail stays at its published numbers
        // (276 / 1205 / 1932) — a roll must never rewrite an old
        // entry's own words.
        val entry275 = Changelog.ENTRIES.first { it.version == "1.0.275" }
        val line275 = entry275.sections[0].lines[3]
        assertTrue(line275.startsWith("更新記錄 1.0.0 至本版共 276 條"))
        assertTrue(line275.contains("譯表 1205 條"))
        assertTrue(line275.contains("全量測試 1932 例"))
        assertTrue(entry275.sections[0].lines[0].startsWith("M3E 第十版"))
    }

    @Test
    fun guidePageCopyKeysStillTranslated() {
        // The guide rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        // The guide itself is four groups with 25 entries.
        assertEquals(4, FeatureGuide.GROUPS.size)
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals("主要功能都在这里，能直达的点一下就过去", tr("主要功能都在這裡，能直達的點一下就過去", simp))
        assertEquals("The main features are all here — tap one to jump straight to it", tr("主要功能都在這裡，能直達的點一下就過去", en))
        assertEquals("扫描", tr("掃描", simp))
        assertEquals("Scan", tr("掃描", en))
        assertEquals("制作", tr("製作", simp))
        assertEquals("Create", tr("製作", en))
        assertEquals("历史", tr("歷史", simp))
        assertEquals("History", tr("歷史", en))
        assertEquals("其他", tr("其他", simp))
        assertEquals("More", tr("其他", en))
        assertEquals("相机实时扫描", tr("相機實時掃描", simp))
        assertEquals("Live camera scanning", tr("相機實時掃描", en))
        assertEquals("对准 QR 码或条码，自动识别；模糊、歪斜、偏小的码也更能认", tr("對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認", simp))
        assertEquals("Point at a QR code or barcode and it is recognised automatically — blurry, tilted or small codes read better too", tr("對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認", en))
        assertEquals("十一种内容制作", tr("十一種內容製作", simp))
        assertEquals("Eleven kinds of content to make", tr("十一種內容製作", en))
        assertEquals("文字、网址、WiFi、名片、电话、邮箱、短信、位置、日历事件、条码和加密文字都能做成码", tr("文字、網址、WiFi、名片、電話、郵箱、短信、位置、日曆事件、條碼和加密文字都能做成碼", simp))
        assertEquals("Text, links, WiFi, contact cards, phone numbers, email, text messages, locations, calendar events, barcodes and encrypted text can all be made into codes", tr("文字、網址、WiFi、名片、電話、郵箱、短信、位置、日曆事件、條碼和加密文字都能做成碼", en))
        assertEquals("搜索与筛选", tr("搜索與篩選", simp))
        assertEquals("Search and filters", tr("搜索與篩選", en))
        assertEquals("按关键词、备注、类型、格式和时间找记录，还能切换排序", tr("按關鍵詞、備註、類型、格式和時間找記錄，還能切換排序", simp))
        assertEquals("Find records by keyword, note, type, format or time — and switch the sort order", tr("按關鍵詞、備註、類型、格式和時間找記錄，還能切換排序", en))
        assertEquals("桌面小部件", tr("桌面小部件", simp))
        assertEquals("Home-screen widgets", tr("桌面小部件", en))
        assertEquals("把扫描或制作放上桌面，点一下直达，不用先开 App", tr("把掃描或製作放上桌面，點一下直達，不用先開 App", simp))
        assertEquals("Put scanning or creating on the home screen — one tap takes you straight there without opening the app first", tr("把掃描或製作放上桌面，點一下直達，不用先開 App", en))
        assertEquals("四种主题", tr("四種主題", simp))
        assertEquals("Four themes", tr("四種主題", en))
        assertEquals("黑白、紫、粉、蓝四种主题色，随时换，立刻生效", tr("黑白、紫、粉、藍四種主題色，隨時換，立刻生效", simp))
        assertEquals("Black and white, purple, pink and blue — switch any time, it applies at once", tr("黑白、紫、粉、藍四種主題色，隨時換，立刻生效", en))
        assertEquals("前往%s", tr("前往%s", simp))
        assertEquals("Go to %s", tr("前往%s", en))
    }
}
