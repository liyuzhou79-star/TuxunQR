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
 * v1.0.275 — M3E tenth version, the five second-level settings
 * pages (six screens: scan, scan habits, create, general, data,
 * permissions). Third and closing version of the fourth M3E batch.
 *
 * Pins the one thing this version does: the six sub-settings pages
 * are redrawn in the latest M3E behind the interface-style switch
 * while the classic pages are kept and only routed around. The
 * UI-level pins (the twelve layouts, the switch wiring) live in
 * hidden/i18n275_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table and
 * the six pages' copy. The .274 / .273 nails stay at their
 * published numbers — a roll must never rewrite an old entry's own
 * words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3ESubSettingsPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog276Continuous() {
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
    fun tableHasExactly1205Keys() {
        // 1201 (v1.0.274) + 4 new v1.0.275 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry275RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.275" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十版：五个二级设置页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到六个二级页"))
        assertTrue(simpSections[0].lines[2].startsWith("主题页折叠修复"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 276 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, tenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("Theme page collapse fix"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.275 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry275ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.275" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.275" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry274And273RenderingNailsUnchanged() {
        // The v1.0.274 nail stays at its published numbers
        // (275 / 1201 / 1925) and the v1.0.273 nail at its own
        // (274 / 1197 / 1919) — a roll must never rewrite an old
        // entry's own words. The closing version's own numbers
        // (276 / 1205 / 1932) are nailed here too, so the fourth
        // batch's three final tallies sit in one place.
        val entry275 = Changelog.ENTRIES.first { it.version == "1.0.275" }
        val line275 = entry275.sections[0].lines[3]
        assertTrue(line275.startsWith("更新記錄 1.0.0 至本版共 276 條"))
        assertTrue(line275.contains("譯表 1205 條"))
        assertTrue(line275.contains("全量測試 1932 例"))
        assertTrue(entry275.sections[0].lines[0].startsWith("M3E 第十版"))
        val entry274 = Changelog.ENTRIES.first { it.version == "1.0.274" }
        val line274 = entry274.sections[0].lines[3]
        assertTrue(line274.startsWith("更新記錄 1.0.0 至本版共 275 條"))
        assertTrue(line274.contains("譯表 1201 條"))
        assertTrue(line274.contains("全量測試 1925 例"))
        assertTrue(entry274.sections[0].lines[0].startsWith("M3E 第九版"))
        val entry273 = Changelog.ENTRIES.first { it.version == "1.0.273" }
        val line273 = entry273.sections[0].lines[3]
        assertTrue(line273.startsWith("更新記錄 1.0.0 至本版共 274 條"))
        assertTrue(line273.contains("譯表 1197 條"))
        assertTrue(line273.contains("全量測試 1919 例"))
        assertTrue(entry273.sections[0].lines[0].startsWith("M3E 第八版"))
    }

    @Test
    fun subSettingsPageCopyKeysStillTranslated() {
        // The sub-settings rewrite changes implementation only:
        // the six pages' user-facing copy stays the same table keys
        // in all three languages, so no label was renamed or dropped.
        // Scan page.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals("扫到码时震一下，确认扫到了", tr("掃到碼時震一下，確認掃到了", simp))
        assertEquals("Vibrate when a code is scanned, so you know it worked", tr("掃到碼時震一下，確認掃到了", en))
        assertEquals("取景框大小", tr("取景框大小", simp))
        assertEquals("Viewfinder size", tr("取景框大小", en))
        assertEquals("框更小，近距离扫小码更顺手", tr("框更小，近距離掃小碼更順手", simp))
        assertEquals("A smaller frame is handier for small codes up close", tr("框更小，近距離掃小碼更順手", en))
        assertEquals("扫描习惯", tr("掃描習慣", simp))
        assertEquals("Scan habits", tr("掃描習慣", en))
        assertEquals("自动复制、自动打开网址、支付码自动打开、连续扫描保存与去重", tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", simp))
        assertEquals("Auto-copy, auto-open links, auto-open payment codes, continuous-scan saving and dedup", tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", en))
        // Scan-habits page.
        assertEquals("扫到自动复制", tr("掃到自動複製", simp))
        assertEquals("Auto-copy after scanning", tr("掃到自動複製", en))
        // Create page.
        assertEquals("预设纠错等级", tr("預設糾錯等級", simp))
        assertEquals("Default error correction level", tr("預設糾錯等級", en))
        assertEquals("约能修复 15% 损坏，常用默认", tr("約能修復 15% 損壞，常用默認", simp))
        assertEquals("Fixes about 15% damage — the usual default", tr("約能修復 15% 損壞，常用默認", en))
        assertEquals("等级 %s", tr("等級 %s", simp))
        assertEquals("Level %s", tr("等級 %s", en))
        // General page.
        assertEquals("打开 App 时", tr("打開 App 時", simp))
        assertEquals("When opening the app", tr("打開 App 時", en))
        assertEquals("先到主页", tr("先到主頁", simp))
        assertEquals("Home first", tr("先到主頁", en))
        assertEquals("语言", tr("語言", simp))
        assertEquals("Language", tr("語言", en))
        assertEquals("语言会跟着系统走，也可以自己选一种，马上生效。", tr("語言會跟著系統走，也可以自己選一種，馬上生效。", simp))
        assertEquals("Follows the system language, or pick one yourself — it takes effect right away.", tr("語言會跟著系統走，也可以自己選一種，馬上生效。", en))
        assertEquals("跟随系统", tr("跟隨系統", simp))
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("简体中文", tr("簡體中文", simp))
        assertEquals("简体中文", tr("簡體中文", en))
        // Data page.
        assertEquals("使用小结", tr("使用小結", simp))
        assertEquals("Usage summary", tr("使用小結", en))
        assertEquals("累计扫描", tr("累計掃描", simp))
        assertEquals("Total scans", tr("累計掃描", en))
        assertEquals("清理分享缓存", tr("清理分享緩存", simp))
        assertEquals("Clear share cache", tr("清理分享緩存", en))
        assertEquals("只清分享留下的图片副本，历史、设置、模板都不动", tr("只清分享留下的圖片副本，歷史、設置、模板都不動", simp))
        assertEquals("Only clears image copies left by sharing. History, settings and templates stay put.", tr("只清分享留下的圖片副本，歷史、設置、模板都不動", en))
        assertEquals("清空历史", tr("清空歷史", simp))
        assertEquals("Clear history", tr("清空歷史", en))
        assertEquals("把扫描和制作的记录全删掉，删了找不回来", tr("把掃描和製作的記錄全刪掉，刪了找不回來", simp))
        assertEquals("Delete all scan and creation records. Once deleted, they're gone.", tr("把掃描和製作的記錄全刪掉，刪了找不回來", en))
        assertEquals("清空全部记录？", tr("清空全部記錄？", simp))
        assertEquals("Clear all records?", tr("清空全部記錄？", en))
        // Permissions page.
        assertEquals("权限", tr("權限", simp))
        assertEquals("Permissions", tr("權限", en))
        assertEquals("这个 App 用到的权限都在这里。写着「系统自动给」的装上就有，不用你管。", tr("這個 App 用到的權限都在這裡。寫著「系統自動給」的裝上就有，不用你管。", simp))
        assertEquals("Every permission this app uses is listed here. Ones marked \"Granted by the system\" just work once installed — nothing for you to do.", tr("這個 App 用到的權限都在這裡。寫著「系統自動給」的裝上就有，不用你管。", en))
        assertEquals("去系统设置", tr("去系統設置", simp))
        assertEquals("Open system settings", tr("去系統設置", en))
        assertEquals("去授权", tr("去授權", simp))
        assertEquals("Allow it", tr("去授權", en))
        assertEquals("已授权", tr("已授權", simp))
        assertEquals("Allowed", tr("已授權", en))
        assertEquals("相机", tr("相機", simp))
        assertEquals("Camera", tr("相機", en))
        assertEquals("系统自动给", tr("系統自動給", simp))
        assertEquals("Granted by the system", tr("系統自動給", en))
    }
}
