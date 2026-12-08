package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.277 — M3E twelfth version, FAQ page. Second version
 * of the fifth M3E batch.
 *
 * Pins the one thing this version does: the FAQ page (an intro
 * line plus 16 offline questions) is redrawn in the latest M3E
 * behind the interface-style switch while the classic FAQ page
 * is kept and only routed around. The UI-level pins (the two
 * layouts, the switch wiring, the collapse-proof Enter helper,
 * the Column wrapping the 16 cards inside one Enter block so a
 * Box never stacks them) live in hidden/i18n277_audit.py as
 * source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table and the FAQ page's copy. The
 * .276 nail stays at its published numbers — a roll must never
 * rewrite an old entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EFaqPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog278Continuous() {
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
    fun tableHasAtLeast1213Keys() {
        // 1209 (v1.0.276) + 4 new v1.0.277 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry277RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.277" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十二版：常见问题页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到常见问题页"))
        assertTrue(simpSections[0].lines[2].startsWith("常见问题页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 278 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twelfth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The FAQ page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.277 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry277ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.277" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.277" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry276RenderingNailUnchanged() {
        // The v1.0.276 nail stays at its published numbers
        // (277 / 1209 / 1938) — a roll must never rewrite an old
        // entry's own words.
        val entry276 = Changelog.ENTRIES.first { it.version == "1.0.276" }
        val line276 = entry276.sections[0].lines[3]
        assertTrue(line276.startsWith("更新記錄 1.0.0 至本版共 277 條"))
        assertTrue(line276.contains("譯表 1209 條"))
        assertTrue(line276.contains("全量測試 1938 例"))
        assertTrue(entry276.sections[0].lines[0].startsWith("M3E 第十一版"))
    }

    @Test
    fun faqPageCopyKeysStillTranslated() {
        // The FAQ rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        // The FAQ itself is 16 questions, first to last.
        assertEquals(16, Faq.ENTRIES.size)
        assertEquals("都是离线内容，不用联网就能看。点问题展开答案。", tr("都是離線內容，不用聯網就能看。點問題展開答案。", simp))
        assertEquals("All offline content — no internet needed. Tap a question to see its answer.", tr("都是離線內容，不用聯網就能看。點問題展開答案。", en))
        assertEquals("相机权限被拒了怎么办？", tr("相機權限被拒了怎麼辦？", simp))
        assertEquals("What do I do if camera permission was denied?", tr("相機權限被拒了怎麼辦？", en))
        assertEquals("扫不到怎么办？", tr("掃不到怎麼辦？", simp))
        assertEquals("What if a code will not scan?", tr("掃不到怎麼辦？", en))
        assertEquals("噪点码是什么？别的 App 为什么扫不出来？", tr("噪點碼是什麼？別的 App 為什麼掃不出來？", simp))
        assertEquals("What is a noise code? Why can other apps not scan it?", tr("噪點碼是什麼？別的 App 為什麼掃不出來？", en))
        assertEquals("主页的剪贴板入口会读我的剪贴板吗？", tr("主頁的剪貼板入口會讀我的剪貼板嗎？", simp))
        assertEquals("Does the clipboard entry on the home page read my clipboard?", tr("主頁的剪貼板入口會讀我的剪貼板嗎？", en))
        assertEquals("，已展开", tr("，已展開", simp))
        assertEquals(", expanded", tr("，已展開", en))
        assertEquals("，已收起", tr("，已收起", simp))
        assertEquals(", collapsed", tr("，已收起", en))
        // Every FAQ question is a table key, so the new page
        // renders the same words in all three languages.
        for (entry in Faq.ENTRIES) {
            assertTrue("FAQ question not a table key: ${entry.question}",
                entry.question in AppStrings.TABLE)
            assertTrue("FAQ answer not a table key: ${entry.question}",
                entry.answer in AppStrings.TABLE)
        }
    }
}
