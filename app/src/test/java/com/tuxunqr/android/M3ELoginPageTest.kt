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
 * v1.0.278 — M3E thirteenth version, login-authorisation explainer
 * page. Third and closing version of the fifth M3E batch.
 *
 * Pins the one thing this version does: the login-authorisation
 * explainer page (title, two explain cards, the fold-away raw
 * content, the open/copy buttons, the record group, back to scan)
 * is redrawn in the latest M3E behind the interface-style switch
 * while the classic login page is kept and only routed around.
 * The UI-level pins (the two layouts, the switch wiring, the
 * collapse-proof Enter helper, the Column wrapping the two title
 * lines in block 0 and the button if/else in block 4 so a Box
 * never stacks them) live in hidden/i18n278_audit.py as source
 * checks; this file pins everything the JVM suite can reach:
 * the changelog, the table and the login page's copy. The .277
 * nail stays at its published numbers — a roll must never
 * rewrite an old entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3ELoginPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog279Continuous() {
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
    fun tableHasExactly1217Keys() {
        // 1213 (v1.0.277) + 4 new v1.0.278 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry278RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.278" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十三版：登录授权说明页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到登录授权说明页"))
        assertTrue(simpSections[0].lines[2].startsWith("登录授权说明页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 279 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, thirteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The login-authorisation explainer page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.278 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry278ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.278" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.278" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry277RenderingNailUnchanged() {
        // The v1.0.277 nail stays at its published numbers
        // (278 / 1213 / 1944) — a roll must never rewrite an old
        // entry's own words.
        val entry277 = Changelog.ENTRIES.first { it.version == "1.0.277" }
        val line277 = entry277.sections[0].lines[3]
        assertTrue(line277.startsWith("更新記錄 1.0.0 至本版共 278 條"))
        assertTrue(line277.contains("譯表 1213 條"))
        assertTrue(line277.contains("全量測試 1944 例"))
        assertTrue(entry277.sections[0].lines[0].startsWith("M3E 第十二版"))
    }

    @Test
    fun loginPageCopyKeysStillTranslated() {
        // The login rewrite changes implementation only: its
        // user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("登录授权码", tr("登錄授權碼", simp))
        assertEquals("Login authorisation code", tr("登錄授權碼", en))
        assertEquals("这是%s的登录授权码", tr("這是%s的登錄授權碼", simp))
        assertEquals("This is a %s login authorisation code", tr("這是%s的登錄授權碼", en))
        assertEquals("这个我们办不了。", tr("這個我們辦不了。", simp))
        assertEquals("We can't do that one.", tr("這個我們辦不了。", en))
        assertEquals("为什么办不了", tr("為什麼辦不了", simp))
        assertEquals("Why it can't be done", tr("為什麼辦不了", en))
        assertEquals("该怎么办", tr("該怎麼辦", simp))
        assertEquals("What to do", tr("該怎麼辦", en))
        assertEquals("原始内容", tr("原始內容", simp))
        assertEquals("Original content", tr("原始內容", en))
        assertEquals("，已展开", tr("，已展開", simp))
        assertEquals(", expanded", tr("，已展開", en))
        assertEquals("，已收起", tr("，已收起", simp))
        assertEquals(", collapsed", tr("，已收起", en))
        assertEquals("打开%s", tr("打開%s", simp))
        assertEquals("Open %s", tr("打開%s", en))
        assertEquals("复制内容", tr("複製內容", simp))
        assertEquals("Copy content", tr("複製內容", en))
        assertEquals("返回扫描", tr("返回掃描", simp))
        assertEquals("Back to scan", tr("返回掃描", en))
        assertEquals("这条记录", tr("這條記錄", simp))
        assertEquals("This entry", tr("這條記錄", en))
        assertEquals("已复制", tr("已複製", simp))
        assertEquals("Copied", tr("已複製", en))
        assertEquals("打开失败，请手动打开%s", tr("打開失敗，請手動打開%s", simp))
        assertEquals("Couldn't open it. Please open %s manually.", tr("打開失敗，請手動打開%s", en))
        // Every login-page label is a table key, so the new page
        // renders the same words in all three languages — and the
        // explain paragraphs too, not just the short labels.
        for (key in listOf(
            "登錄授權碼", "這是%s的登錄授權碼", "這個我們辦不了。",
            "為什麼辦不了", "該怎麼辦", "原始內容", "打開%s", "複製內容",
            "返回掃描", "這條記錄", "已複製", "打開失敗，請手動打開%s",
            "打個比方：這個碼是一張一次性的門票。掃門票只能走到門口，",
            "最後點「確認登錄」那一下，還要刷你的身份證——",
            "你的身份證只存在%s的 App 裡面。",
            "別的 App 拿不到它，也變不出一張來，",
            "所以不管用哪個 App 掃，都會卡在最後這一步。",
            "這不是碼壞了，是規矩就這樣。",
            "打開%s，用它裡面的掃一掃，",
            "對著原來的碼、用攝像頭掃一次，就能確認登錄。",
            "這類碼一般只管用很短時間，截圖存久了會作廢；要掃就趁早。"
        )) {
            assertTrue("login page key missing: $key", key in AppStrings.TABLE)
        }
    }
}
