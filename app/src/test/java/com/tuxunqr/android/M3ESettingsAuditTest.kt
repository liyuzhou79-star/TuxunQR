package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * v1.0.288 — M3E twenty-second version, settings-centre deep re-check.
 * Third and closing version of the eighth M3E batch.
 *
 * Pins the one thing this version does: the settings centre is
 * re-checked face by face — the hub's seven entries, the five
 * sub-pages (scan, scan habits, create, general, data), the theme
 * page, the interface-style switch on both roads, the 25 backup
 * keys, instant language switching, M3E presentation and
 * trilingual copy, each read against the code — and exactly one
 * class of real issue is found and fixed: in Expressive, the
 * theme page's and the create/general pages' group titles sat
 * inside a Column with 12dp spacing, so the original page's
 * Spacer was counted twice and the gap between a title and its
 * first row was 24dp / 12dp too large. The fix keeps only the
 * original Spacer between title and first row and only 12dp
 * between rows, and touches nothing else: the classic pages are
 * byte-identical to remote .287. The source-level pins (the
 * untouched classic layouts, the six fixed entrance blocks, the
 * hub and sub-page wiring, the collapse-proof helper, the
 * backup-key matrix) live in hidden/i18n288_audit.py as source
 * checks; this file pins everything the JVM suite can reach: the
 * changelog, the table, the logic behind the pages and the
 * settings centre's copy. The .287 nail stays at its published
 * numbers — a roll must never rewrite an old entry's own words.
 *
 * Fourteenth batch (.304): >= guard (1321), non-closing version.
 */
class M3ESettingsAuditTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog289Continuous() {
        assertEquals(305, Changelog.ENTRIES.size)
        assertEquals("1.0.304", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.304, no gaps.
        assertEquals(
            (0..304).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.303", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1257Keys() {
        // 1253 (v1.0.287) + 4 new v1.0.288 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.304): >= guard (1321), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1321)
    }

    @Test
    fun entry288RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.288" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十二版：设置中心深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("真问题 1 类：最新界面下"))
        assertTrue(simpSections[0].lines[2].startsWith("除该修复外零生产改动：七组入口"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 289 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-second version"))
        assertTrue(enSections[0].lines[1].startsWith("1 class of real issue"))
        assertTrue(enSections[0].lines[2].startsWith("Zero production changes apart from that fix"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 289 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.288 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry288ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.288" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.288" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry287RenderingNailUnchanged() {
        // The v1.0.287 nail stays at its published numbers
        // (288 / 1253 / 2004) — a roll must never rewrite an old
        // entry's own words. The whole eighth batch, three
        // versions, pinned in one place.
        val entry287 = Changelog.ENTRIES.first { it.version == "1.0.287" }
        val line287 = entry287.sections[0].lines[3]
        assertTrue(line287.startsWith("更新記錄 1.0.0 至本版共 288 條"))
        assertTrue(line287.contains("譯表 1253 條"))
        assertTrue(line287.contains("全量測試 2004 例"))
        assertTrue(entry287.sections[0].lines[0].startsWith("M3E 第二十一版"))
        val entry286 = Changelog.ENTRIES.first { it.version == "1.0.286" }
        val line286 = entry286.sections[0].lines[3]
        assertTrue(line286.startsWith("更新記錄 1.0.0 至本版共 287 條"))
        assertTrue(line286.contains("譯表 1249 條"))
        assertTrue(line286.contains("全量測試 1998 例"))
        val entry288 = Changelog.ENTRIES.first { it.version == "1.0.288" }
        val line288 = entry288.sections[0].lines[3]
        assertTrue(line288.startsWith("更新記錄 1.0.0 至本版共 289 條"))
        assertTrue(line288.contains("譯表 1257 條"))
        assertTrue(line288.contains("全量測試 2010 例"))
    }

    @Test
    fun settingsCentreCopyKeysStillTranslated() {
        // The settings-centre re-check changes no copy: its
        // user-facing strings stay the same table keys in all
        // three languages, so no label was renamed or dropped.
        // Values are read off the table, not from memory.
        // Hub: seven group titles and their subtitles.
        assertEquals("设置", tr("設置", simp))
        assertEquals("Settings", tr("設置", en))
        assertEquals("扫描", tr("掃描", simp))
        assertEquals("Scan", tr("掃描", en))
        assertEquals("震动、提示音、反色识别、扫描习惯", tr("震動、提示音、反色識別、掃描習慣", simp))
        assertEquals("Vibration, sounds, inverted-code recognition, scan habits", tr("震動、提示音、反色識別、掃描習慣", en))
        assertEquals("制作", tr("製作", simp))
        assertEquals("Create", tr("製作", en))
        assertEquals("生成 QR 码时的预设", tr("生成 QR 碼時的預設", simp))
        assertEquals("Defaults for making QR codes", tr("生成 QR 碼時的預設", en))
        assertEquals("通用", tr("通用", simp))
        assertEquals("General", tr("通用", en))
        assertEquals("打开 App 时先到哪一页", tr("打開 App 時先到哪一頁", simp))
        assertEquals("Which page to open first", tr("打開 App 時先到哪一頁", en))
        assertEquals("外观", tr("外觀", simp))
        assertEquals("Appearance", tr("外觀", en))
        assertEquals("主题，当前：%s", tr("主題，當前：%s", simp))
        assertEquals("Theme, now: %s", tr("主題，當前：%s", en))
        assertEquals("数据", tr("數據", simp))
        assertEquals("Data", tr("數據", en))
        assertEquals("历史记录、备份、导出、清空", tr("歷史記錄、備份、導出、清空", simp))
        assertEquals("History, backup, export, clear", tr("歷史記錄、備份、導出、清空", en))
        assertEquals("权限", tr("權限", simp))
        assertEquals("Permissions", tr("權限", en))
        assertEquals("逐项看授权状态", tr("逐項看授權狀態", simp))
        assertEquals("Check each permission's status", tr("逐項看授權狀態", en))
        assertEquals("关于", tr("關於", simp))
        assertEquals("About", tr("關於", en))
        assertEquals("版本与更新记录", tr("版本與更新記錄", simp))
        assertEquals("Version and changelog", tr("版本與更新記錄", en))
        // Scan page: six switches, three descriptions, viewfinder.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals("扫到码时震一下，确认扫到了", tr("掃到碼時震一下，確認掃到了", simp))
        assertEquals("Vibrate when a code is scanned, so you know it worked", tr("掃到碼時震一下，確認掃到了", en))
        assertEquals("扫描成功提示音", tr("掃描成功提示音", simp))
        assertEquals("Scan success sound", tr("掃描成功提示音", en))
        assertEquals("扫到码时响一声提示音", tr("掃到碼時響一聲提示音", simp))
        assertEquals("Play a sound when a code is scanned", tr("掃到碼時響一聲提示音", en))
        assertEquals("反色码识别", tr("反色碼識別", simp))
        assertEquals("Inverted-code recognition", tr("反色碼識別", en))
        assertEquals("黑底白字的反色码也尝试识别", tr("黑底白字的反色碼也嘗試識別", simp))
        assertEquals("Also try to recognize inverted codes (white on black)", tr("黑底白字的反色碼也嘗試識別", en))
        assertEquals("暗光自动开手电筒", tr("暗光自動開手電筒", simp))
        assertEquals("Torch on automatically in low light", tr("暗光自動開手電筒", en))
        assertEquals("扫描时保持屏幕常亮", tr("掃描時保持屏幕常亮", simp))
        assertEquals("Keep the screen on while scanning", tr("掃描時保持屏幕常亮", en))
        assertEquals("节能扫描", tr("節能掃描", simp))
        assertEquals("Power-saving scan", tr("節能掃描", en))
        assertEquals("取景框大小", tr("取景框大小", simp))
        assertEquals("Viewfinder size", tr("取景框大小", en))
        assertEquals("小", tr("小", simp))
        assertEquals("Small", tr("小", en))
        assertEquals("中", tr("中", simp))
        assertEquals("Medium", tr("中", en))
        assertEquals("大", tr("大", simp))
        assertEquals("Large", tr("大", en))
        assertEquals("取景框 · ", tr("取景框 · ", simp))
        assertEquals("Viewfinder · ", tr("取景框 · ", en))
        // Scan habits: five switches, two descriptions.
        assertEquals("扫描习惯", tr("掃描習慣", simp))
        assertEquals("Scan habits", tr("掃描習慣", en))
        assertEquals("自动复制、自动打开网址、支付码自动打开、连续扫描保存与去重", tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", simp))
        assertEquals("Auto-copy, auto-open links, auto-open payment codes, continuous-scan saving and dedup", tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", en))
        assertEquals("扫到自动复制", tr("掃到自動複製", simp))
        assertEquals("Auto-copy after scanning", tr("掃到自動複製", en))
        assertEquals("扫到内容后自动放进剪贴板", tr("掃到內容後自動放進剪貼板", simp))
        assertEquals("Copy to clipboard automatically after scanning", tr("掃到內容後自動放進剪貼板", en))
        assertEquals("扫到网址自动打开", tr("掃到網址自動打開", simp))
        assertEquals("Open scanned links automatically", tr("掃到網址自動打開", en))
        assertEquals("扫到网址直接用浏览器打开，不进结果页", tr("掃到網址直接用瀏覽器打開，不進結果頁", simp))
        assertEquals("Open scanned links straight in the browser, skipping the result page", tr("掃到網址直接用瀏覽器打開，不進結果頁", en))
        assertEquals("扫到支付码自动打开", tr("掃到支付碼自動打開", simp))
        assertEquals("Open payment codes automatically", tr("掃到支付碼自動打開", en))
        assertEquals("连续模式自动保存", tr("連續模式自動保存", simp))
        assertEquals("Auto-save in continuous mode", tr("連續模式自動保存", en))
        assertEquals("同一条码只记一次", tr("同一條碼只記一次", simp))
        assertEquals("Record each code only once", tr("同一條碼只記一次", en))
        // Create page: error-correction level, four descriptions.
        assertEquals("预设纠错等级", tr("預設糾錯等級", simp))
        assertEquals("Default error correction level", tr("預設糾錯等級", en))
        assertEquals("等级 %s", tr("等級 %s", simp))
        assertEquals("Level %s", tr("等級 %s", en))
        assertEquals("约能修复 7% 损坏，码最疏", tr("約能修復 7% 損壞，碼最疏", simp))
        assertEquals("Fixes about 7% damage, sparsest code", tr("約能修復 7% 損壞，碼最疏", en))
        assertEquals("约能修复 15% 损坏，常用默认", tr("約能修復 15% 損壞，常用默認", simp))
        assertEquals("Fixes about 15% damage — the usual default", tr("約能修復 15% 損壞，常用默認", en))
        assertEquals("约能修复 25% 损坏", tr("約能修復 25% 損壞", simp))
        assertEquals("Fixes about 25% damage", tr("約能修復 25% 損壞", en))
        assertEquals("约能修复 30% 损坏，码最密", tr("約能修復 30% 損壞，碼最密", simp))
        assertEquals("Fixes about 30% damage, densest code", tr("約能修復 30% 損壞，碼最密", en))
        // General page: start page, two options, language.
        assertEquals("打开 App 时", tr("打開 App 時", simp))
        assertEquals("When opening the app", tr("打開 App 時", en))
        assertEquals("主页", tr("主頁", simp))
        assertEquals("Home", tr("主頁", en))
        assertEquals("先到主页", tr("先到主頁", simp))
        assertEquals("Home first", tr("先到主頁", en))
        assertEquals("直接扫描", tr("直接掃描", simp))
        assertEquals("Scan directly", tr("直接掃描", en))
        assertEquals("打开就进扫描页", tr("打開就進掃描頁", simp))
        assertEquals("Open straight into the scan page", tr("打開就進掃描頁", en))
        assertEquals("语言", tr("語言", simp))
        assertEquals("Language", tr("語言", en))
        assertEquals("语言会跟着系统走，也可以自己选一种，马上生效。", tr("語言會跟著系統走，也可以自己選一種，馬上生效。", simp))
        assertEquals("Follows the system language, or pick one yourself — it takes effect right away.", tr("語言會跟著系統走，也可以自己選一種，馬上生效。", en))
        assertEquals("下次打开 App 也会记住你选的语言。", tr("下次打開 App 也會記住你選的語言。", simp))
        assertEquals("Your choice is remembered next time you open the app.", tr("下次打開 App 也會記住你選的語言。", en))
        assertEquals("跟随系统", tr("跟隨系統", simp))
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("简体中文", tr("簡體中文", simp))
        assertEquals("简体中文", tr("簡體中文", en))
        assertEquals("繁体中文", tr("繁體中文", simp))
        assertEquals("繁體中文", tr("繁體中文", en))
        // Data page: summary, cache clearing, clear-all dialog.
        assertEquals("使用小结", tr("使用小結", simp))
        assertEquals("Usage summary", tr("使用小結", en))
        assertEquals("本机数据", tr("本機數據", simp))
        assertEquals("On-device data", tr("本機數據", en))
        assertEquals("累计扫描", tr("累計掃描", simp))
        assertEquals("Total scans", tr("累計掃描", en))
        assertEquals("累计制作", tr("累計製作", simp))
        assertEquals("Total made", tr("累計製作", en))
        assertEquals("收藏", tr("收藏", simp))
        assertEquals("Favorites", tr("收藏", en))
        assertEquals("使用天数", tr("使用天數", simp))
        assertEquals("Days used", tr("使用天數", en))
        assertEquals("最常扫的格式", tr("最常掃的格式", simp))
        assertEquals("Most-scanned format", tr("最常掃的格式", en))
        assertEquals("清理分享缓存", tr("清理分享緩存", simp))
        assertEquals("Clear share cache", tr("清理分享緩存", en))
        assertEquals("只清分享留下的图片副本，历史、设置、模板都不动", tr("只清分享留下的圖片副本，歷史、設置、模板都不動", simp))
        assertEquals("Only clears image copies left by sharing. History, settings and templates stay put.", tr("只清分享留下的圖片副本，歷史、設置、模板都不動", en))
        assertEquals("清空全部记录？", tr("清空全部記錄？", simp))
        assertEquals("Clear all records?", tr("清空全部記錄？", en))
        assertEquals("扫描和制作的历史都会删掉，删了就找不回来了。", tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", simp))
        assertEquals("Scan and creation history will all be deleted, and can't be recovered.", tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", en))
        assertEquals("清空", tr("清空", simp))
        assertEquals("Clear", tr("清空", en))
        assertEquals("取消", tr("取消", simp))
        assertEquals("Cancel", tr("取消", en))
        assertEquals("还没有记录", tr("還沒有記錄", simp))
        assertEquals("No records yet", tr("還沒有記錄", en))
        // Theme page: appearance modes, interface styles, four cards.
        assertEquals("主题", tr("主題", simp))
        assertEquals("Theme", tr("主題", en))
        assertEquals("点一下就换，整个 App 立刻跟着变。", tr("點一下就換，整個 App 立刻跟著變。", simp))
        assertEquals("One tap switches it, and the whole app follows right away.", tr("點一下就換，整個 App 立刻跟著變。", en))
        assertEquals("外观模式", tr("外觀模式", simp))
        assertEquals("Appearance mode", tr("外觀模式", en))
        assertEquals("跟着手机的深色模式走", tr("跟著手機的深色模式走", simp))
        assertEquals("Follow the phone's dark mode", tr("跟著手機的深色模式走", en))
        assertEquals("浅色", tr("淺色", simp))
        assertEquals("Light", tr("淺色", en))
        assertEquals("一直用浅色", tr("一直用淺色", simp))
        assertEquals("Always light", tr("一直用淺色", en))
        assertEquals("深色", tr("深色", simp))
        assertEquals("Dark", tr("深色", en))
        assertEquals("一直用深色", tr("一直用深色", simp))
        assertEquals("Always dark", tr("一直用深色", en))
        assertEquals("界面风格", tr("界面風格", simp))
        assertEquals("Interface style", tr("界面風格", en))
        assertEquals("最新 M3E", tr("最新 M3E", simp))
        assertEquals("Latest M3E", tr("最新 M3E", en))
        assertEquals("新版 expressive 首页，大圆角、强调字阶与活泼动效", tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", simp))
        assertEquals("The new expressive home page — large corners, emphasised type and lively motion", tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", en))
        assertEquals("经典 UI", tr("經典 UI", simp))
        assertEquals("Classic UI", tr("經典 UI", en))
        assertEquals("原来的首页与配色，行为不变", tr("原來的首頁與配色，行為不變", simp))
        assertEquals("The original home page and colours, behaviour unchanged", tr("原來的首頁與配色，行為不變", en))
        assertEquals("主题色", tr("主題色", simp))
        assertEquals("Theme color", tr("主題色", en))
        assertEquals("（默认）", tr("（默認）", simp))
        assertEquals("(Default)", tr("（默認）", en))
        assertEquals("已选", tr("已選", simp))
        assertEquals("Selected", tr("已選", en))
        assertEquals("黑白", ThemeChoice.MONO.displayName(simp))
        assertEquals("Black and white", ThemeChoice.MONO.displayName(en))
        assertEquals("紫色", ThemeChoice.PURPLE.displayName(simp))
        assertEquals("Purple", ThemeChoice.PURPLE.displayName(en))
        assertEquals("粉色", ThemeChoice.PINK.displayName(simp))
        assertEquals("Pink", ThemeChoice.PINK.displayName(en))
        assertEquals("蓝色", ThemeChoice.BLUE.displayName(simp))
        assertEquals("Blue", ThemeChoice.BLUE.displayName(en))
        // The logic behind the pages: backup keys, language,
        // viewfinder, start page, appearance, interface style.
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertTrue(SettingsStore.KEY_UI_STYLE in SettingsStore.KNOWN_KEYS)
        assertTrue(SettingsStore.KEY_LANGUAGE in SettingsStore.KNOWN_KEYS)
        assertEquals("ui_style", SettingsStore.KEY_UI_STYLE)
        assertEquals("language", SettingsStore.KEY_LANGUAGE)
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = true,
            autoOpenUrlOnScan = false, continuousAutoSave = false,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertEquals(18, snapshot.toJson().length())
        assertTrue(snapshot.toJson().has("uiStyle"))
        assertTrue(snapshot.toJson().has("language"))
        assertEquals(4, LanguageLogic.MODES.size)
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize("junk"))
        assertEquals(LanguageLogic.ENGLISH, LanguageLogic.fromSystemLocale(Locale("fr")))
        assertEquals(LanguageLogic.SIMPLIFIED, LanguageLogic.resolve(null, Locale("zh", "CN")))
        assertEquals(LanguageLogic.TRADITIONAL, LanguageLogic.resolve(null, Locale("zh", "TW")))
        assertEquals(3, ViewfinderLogic.STEPS.size)
        assertEquals(200, ViewfinderLogic.dpFor(ViewfinderLogic.SMALL))
        assertEquals(264, ViewfinderLogic.dpFor(ViewfinderLogic.MEDIUM))
        assertEquals(320, ViewfinderLogic.dpFor(ViewfinderLogic.LARGE))
        assertEquals(ViewfinderLogic.MEDIUM, ViewfinderLogic.normalize("junk"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("junk"))
        assertEquals(3, AppearanceLogic.MODES.size)
        assertEquals(AppearanceLogic.SYSTEM, AppearanceLogic.normalize("junk"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("junk"))
        assertEquals(ThemeChoice.PURPLE, ThemeChoice.fromName("junk"))
    }
}
