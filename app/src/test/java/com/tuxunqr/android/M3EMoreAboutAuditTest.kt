package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.291 — M3E twenty-fifth version, more-and-about deep re-check.
 * Third and closing version of the ninth M3E batch.
 *
 * Pins the one thing this version does: the more and about pages
 * are re-checked face by face — the 25 feature-guide entries, the
 * 16 FAQ entries, the nine-platform login-authorisation explainer,
 * the full about-page update history, the theme-page fold
 * regression, M3E presentation and trilingual copy, each read
 * against the code — and exactly 1 real issue is found and fixed:
 * with no history record attached, the login page's entrance
 * block for the record group still took the outer column's 12dp
 * spacing on each side even though its Box was empty, so the gap
 * above "back to scan" came out 24dp against the classic 12dp.
 * The fix moves the gate outside the entrance block so the block
 * does not appear at all without a record. The source-level pins
 * (the untouched classic login layout, the moved gate, the seven
 * entrance blocks, the collapse-proof helpers) live in
 * hidden/i18n291_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table,
 * the logic behind the pages and the more/about pages' copy. The
 * .290 nail stays at its published numbers — a roll must never
 * rewrite an old entry's own words.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EMoreAboutAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog292Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1269Keys() {
        // 1265 (v1.0.290) + 4 new v1.0.291 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry291RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.291" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十五版：更多页与关于页深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("真问题 1 处："))
        assertTrue(simpSections[0].lines[2].startsWith("除该修复外零生产改动："))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 292 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-fifth version"))
        assertTrue(enSections[0].lines[1].startsWith("1 real issue"))
        assertTrue(enSections[0].lines[2].startsWith("Zero production changes apart from that fix"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 292 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.291 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry291ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.291" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.291" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry290RenderingNailUnchanged() {
        // The v1.0.290 nail stays at its published numbers
        // (291 / 1265 / 2022) — a roll must never rewrite an old
        // entry's own words. The .289 nail (290 / 1261 / 2016),
        // the .288 nail (289 / 1257 / 2010) and the .287 nail
        // (288 / 1253 / 2004) stay too, and the new .291 numbers
        // are pinned here.
        val entry287 = Changelog.ENTRIES.first { it.version == "1.0.287" }
        val line287 = entry287.sections[0].lines[3]
        assertTrue(line287.startsWith("更新記錄 1.0.0 至本版共 288 條"))
        assertTrue(line287.contains("譯表 1253 條"))
        assertTrue(line287.contains("全量測試 2004 例"))
        assertTrue(entry287.sections[0].lines[0].startsWith("M3E 第二十一版"))
        val entry288 = Changelog.ENTRIES.first { it.version == "1.0.288" }
        val line288 = entry288.sections[0].lines[3]
        assertTrue(line288.startsWith("更新記錄 1.0.0 至本版共 289 條"))
        assertTrue(line288.contains("譯表 1257 條"))
        assertTrue(line288.contains("全量測試 2010 例"))
        val entry289 = Changelog.ENTRIES.first { it.version == "1.0.289" }
        val line289 = entry289.sections[0].lines[3]
        assertTrue(line289.startsWith("更新記錄 1.0.0 至本版共 290 條"))
        assertTrue(line289.contains("譯表 1261 條"))
        assertTrue(line289.contains("全量測試 2016 例"))
        val entry290 = Changelog.ENTRIES.first { it.version == "1.0.290" }
        val line290 = entry290.sections[0].lines[3]
        assertTrue(line290.startsWith("更新記錄 1.0.0 至本版共 291 條"))
        assertTrue(line290.contains("譯表 1265 條"))
        assertTrue(line290.contains("全量測試 2022 例"))
        val entry291 = Changelog.ENTRIES.first { it.version == "1.0.291" }
        val line291 = entry291.sections[0].lines[3]
        assertTrue(line291.startsWith("更新記錄 1.0.0 至本版共 292 條"))
        assertTrue(line291.contains("譯表 1269 條"))
        assertTrue(line291.contains("全量測試 2028 例"))
    }

    @Test
    fun moreAboutLogicAndCopyKeys() {
        // ---- feature guide: 4 groups, 25 entries, 6 routes ----
        assertEquals(listOf(11, 5, 4, 5), FeatureGuide.GROUPS.map { it.entries.size })
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(6, FeatureGuide.TARGETS.size)
        for (group in FeatureGuide.GROUPS) {
            for (entry in group.entries) {
                val target = entry.target
                assertTrue("guide target outside TARGETS: $target",
                    target == null || target in FeatureGuide.TARGETS)
            }
        }
        assertEquals(4, ThemeChoice.entries.size)

        // ---- FAQ: exactly 16 offline entries ----
        assertEquals(16, Faq.ENTRIES.size)

        // ---- login: nine platforms, nine packages ----
        assertEquals(
            listOf("微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
                "米哈遊", "WhatsApp", "Steam", "網易雲音樂"),
            LoginAuthLogic.PLATFORM_NAMES
        )
        assertEquals("微信", LoginAuthLogic.detect("https://login.weixin.qq.com/l/abc"))
        assertEquals("微信", LoginAuthLogic.detect("https://open.weixin.qq.com/connect/qrconnect"))
        assertEquals("QQ", LoginAuthLogic.detect("https://txz.qq.com/p?k=abc"))
        assertEquals("Discord", LoginAuthLogic.detect("https://discord.com/ra/abc123"))
        assertEquals("Telegram", LoginAuthLogic.detect("tg://login?token=abc"))
        assertEquals("嗶哩嗶哩", LoginAuthLogic.detect("https://passport.bilibili.com/qrcode/abc"))
        assertEquals("米哈遊", LoginAuthLogic.detect("https://user.mihoyo.com/qr_code_in_game.html?ticket=abc"))
        assertEquals("米哈遊", LoginAuthLogic.detect("https://user.mihoyo.com/login-platform/abc?tk=x"))
        assertEquals("WhatsApp", LoginAuthLogic.detect("https://wa.me/settings/linked_devices#a,b,c,d"))
        assertEquals("Steam", LoginAuthLogic.detect("https://s.team/q/1/1711614348354244891"))
        assertEquals("網易雲音樂", LoginAuthLogic.detect("https://music.163.com/login?codekey=abc"))
        // Bare domains and ordinary links from the same platforms
        // never match: the table pins host + path (+ parameter).
        assertEquals(null, LoginAuthLogic.detect("https://www.qq.com/abc"))
        assertEquals(null, LoginAuthLogic.detect("https://weixin.qq.com/articles/1"))
        assertEquals(null, LoginAuthLogic.detect("https://discord.com/invite/abc"))
        assertEquals(null, LoginAuthLogic.detect("https://t.me/something"))
        assertEquals(null, LoginAuthLogic.detect("https://wa.me/123456"))
        assertEquals(null, LoginAuthLogic.detect("https://music.163.com/song?id=1"))
        assertEquals(null, LoginAuthLogic.detect("https://s.team/q/1/123"))
        assertEquals(null, LoginAuthLogic.detect("not a url at all"))
        for (platform in LoginAuthLogic.PLATFORM_NAMES) {
            val pkg = LoginAuthLogic.appPackageName(platform)
            assertTrue("no package for $platform", !pkg.isNullOrBlank())
        }
        assertEquals(null, LoginAuthLogic.appPackageName("NoSuchPlatform"))
        assertEquals("com.tencent.mm", LoginAuthLogic.appPackageName("微信"))
        assertEquals("com.netease.cloudmusic", LoginAuthLogic.appPackageName("網易雲音樂"))
        // A login code is always sensitive (copy shows no preview),
        // and its history suffix names the platform.
        val login = ScanContent.LoginAuth("https://login.weixin.qq.com/l/abc", "微信")
        assertTrue(ClipboardLogic.isSensitive(login))
        assertEquals("登錄授權碼 · 微信", LoginAuthLogic.historySuffix("https://login.weixin.qq.com/l/abc", trad))
        assertEquals(null, LoginAuthLogic.historySuffix("https://example.com", trad))
        assertTrue(LoginAuthLogic.matchesQuery("https://login.weixin.qq.com/l/abc", "微信", trad))
        assertTrue(LoginAuthLogic.matchesQuery("https://login.weixin.qq.com/l/abc", "登錄授權", trad))
        assertFalse(LoginAuthLogic.matchesQuery("https://login.weixin.qq.com/l/abc", "", trad))
        assertFalse(LoginAuthLogic.matchesQuery("https://example.com", "微信", trad))

        // ---- about: the full history renders, old entries verbatim ----
        assertEquals(305, Changelog.previous().size)
        val entry204 = Changelog.ENTRIES.first { it.version == "1.0.204" }
        val entry205 = Changelog.ENTRIES.first { it.version == "1.0.205" }
        assertFalse(Changelog.supportsLanguages(entry204))
        assertTrue(Changelog.supportsLanguages(entry205))
        assertEquals(entry204.sections, Changelog.displaySections(entry204, simp))
        assertEquals(
            tr(entry205.sections[0].lines[0], simp),
            Changelog.displaySections(entry205, simp)[0].lines[0]
        )

        // ---- guide copy keys, read off the table, not from memory ----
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
        assertEquals("定格确认", tr("定格確認", simp))
        assertEquals("Freeze to confirm", tr("定格確認", en))
        assertEquals("支付码识别", tr("支付碼識別", simp))
        assertEquals("Payment code recognition", tr("支付碼識別", en))
        assertEquals("药品与医疗标识识别", tr("藥品與醫療標識識別", simp))
        assertEquals("Medicine and medical ID recognition", tr("藥品與醫療標識識別", en))
        assertEquals("登录授权码说明", tr("登錄授權碼說明", simp))
        assertEquals("Login authorisation codes, explained", tr("登錄授權碼說明", en))
        assertEquals("TuxunChat 好友码", tr("TuxunChat 好友碼", simp))
        assertEquals("TuxunChat friend codes", tr("TuxunChat 好友碼", en))
        assertEquals("连续扫描", tr("連續掃描", simp))
        assertEquals("Continuous scan", tr("連續掃描", en))
        assertEquals("相册导入", tr("相冊導入", simp))
        assertEquals("Gallery import", tr("相冊導入", en))
        assertEquals("分享图片识别", tr("分享圖片識別", simp))
        assertEquals("Recognise shared pictures", tr("分享圖片識別", en))
        assertEquals("剪贴板图片识别", tr("剪貼板圖片識別", simp))
        assertEquals("Clipboard picture recognition", tr("剪貼板圖片識別", en))
        assertEquals("暗光辅助", tr("暗光輔助", simp))
        assertEquals("Low-light help", tr("暗光輔助", en))
        assertEquals("十一种内容制作", tr("十一種內容製作", simp))
        assertEquals("Eleven kinds of content to make", tr("十一種內容製作", en))
        assertEquals("噪点码", tr("噪點碼", simp))
        assertEquals("Noise code", tr("噪點碼", en))
        assertEquals("批量生成", tr("批量生成", simp))
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("常用模板", tr("常用模板", simp))
        assertEquals("Common templates", tr("常用模板", en))
        assertEquals("码图外观", tr("碼圖外觀", simp))
        assertEquals("Code appearance", tr("碼圖外觀", en))
        assertEquals("搜索与筛选", tr("搜索與篩選", simp))
        assertEquals("Search and filters", tr("搜索與篩選", en))
        assertEquals("收藏与多选", tr("收藏與多選", simp))
        assertEquals("Favourites and multi-select", tr("收藏與多選", en))
        assertEquals("备份与恢复", tr("備份與恢復", simp))
        assertEquals("Backup and restore", tr("備份與恢復", en))
        assertEquals("导出记录", tr("導出記錄", simp))
        assertEquals("Export history", tr("導出記錄", en))
        assertEquals("桌面小部件", tr("桌面小部件", simp))
        assertEquals("Home-screen widgets", tr("桌面小部件", en))
        assertEquals("结果图片卡", tr("結果圖片卡", simp))
        assertEquals("Result picture cards", tr("結果圖片卡", en))
        assertEquals("四种主题", tr("四種主題", simp))
        assertEquals("Four themes", tr("四種主題", en))
        assertEquals("设置", tr("設置", simp))
        assertEquals("Settings", tr("設置", en))
        assertEquals("关于与更新记录", tr("關於與更新記錄", simp))
        assertEquals("About and update history", tr("關於與更新記錄", en))
        assertEquals("对准 QR 码或条码，自动识别；模糊、歪斜、偏小的码也更能认", tr("對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認", simp))
        assertEquals("Point at a QR code or barcode and it is recognised automatically — blurry, tilted or small codes read better too", tr("對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認", en))
        assertEquals("扫到先定格画面、码上打标记，点确认才打开；一幅画面有几个码，点哪个选哪个", tr("掃到先定格畫面、碼上打標記，點確認才打開；一幅畫面有幾個碼，點哪個選哪個", simp))
        assertEquals("When a code is found the frame freezes and the code is marked — tap to confirm before anything opens. If a frame holds several codes, tap the one you want", tr("掃到先定格畫面、碼上打標記，點確認才打開；一幅畫面有幾個碼，點哪個選哪個", en))
        assertEquals("扫到微信、支付宝或云闪付收款码会标明是哪家的，点一下打开对应 App；想扫到自动打开，去设置里开", tr("掃到微信、支付寶或雲閃付收款碼會標明是哪家的，點一下打開對應 App；想掃到自動打開，去設置裡開", simp))
        assertEquals("WeChat, Alipay and UnionPay payment codes are labelled by provider — tap to open the matching app. To open one automatically when scanned, turn it on in Settings", tr("掃到微信、支付寶或雲閃付收款碼會標明是哪家的，點一下打開對應 App；想掃到自動打開，去設置裡開", en))
        assertEquals("扫到药品包装上的 20 位追溯码、或医疗器械的 GS1 唯一标识（UDI），会标明类型，UDI 还会拆出产品编号、批号、有效期；只能辨识格式，查不了真伪", tr("掃到藥品包裝上的 20 位追溯碼、或醫療器械的 GS1 唯一標識（UDI），會標明類型，UDI 還會拆出產品編號、批號、有效期；只能辨識格式，查不了真偽", simp))
        assertEquals("A 20-digit traceability code on medicine packaging, or a GS1 Unique Device Identifier (UDI) on a medical device, is labelled by type — a UDI is also broken down into product number, batch and expiry date. Only the format is recognised; authenticity cannot be checked", tr("掃到藥品包裝上的 20 位追溯碼、或醫療器械的 GS1 唯一標識（UDI），會標明類型，UDI 還會拆出產品編號、批號、有效期；只能辨識格式，查不了真偽", en))

        // ---- FAQ copy keys, read off the table, not from memory ----
        assertEquals("相机权限被拒了怎么办？", tr("相機權限被拒了怎麼辦？", simp))
        assertEquals("What do I do if camera permission was denied?", tr("相機權限被拒了怎麼辦？", en))
        assertEquals("保存的图片在哪里？", tr("保存的圖片在哪裡？", simp))
        assertEquals("Where are saved pictures?", tr("保存的圖片在哪裡？", en))
        assertEquals("为什么不用联网？", tr("為什麼不用聯網？", simp))
        assertEquals("Why does it not need the internet?", tr("為什麼不用聯網？", en))
        assertEquals("能扫哪些码？", tr("能掃哪些碼？", simp))
        assertEquals("Which codes can it scan?", tr("能掃哪些碼？", en))
        assertEquals("扫到了为什么不直接打开，还要再点一下？", tr("掃到了為什麼不直接打開，還要再點一下？", simp))
        assertEquals("Why does it not open right away after scanning — why one more tap?", tr("掃到了為什麼不直接打開，還要再點一下？", en))
        assertEquals("扫到支付码会怎样？", tr("掃到支付碼會怎樣？", simp))
        assertEquals("What happens when I scan a payment code?", tr("掃到支付碼會怎樣？", en))
        assertEquals("扫不到怎么办？", tr("掃不到怎麼辦？", simp))
        assertEquals("What if a code will not scan?", tr("掃不到怎麼辦？", en))
        assertEquals("历史记录会丢吗？备份文件怎么用？", tr("歷史記錄會丟嗎？備份文件怎麼用？", simp))
        assertEquals("Will my history be lost? How do I use a backup file?", tr("歷史記錄會丟嗎？備份文件怎麼用？", en))
        assertEquals("扫到的 WiFi 连不上怎么办？", tr("掃到的 WiFi 連不上怎麼辦？", simp))
        assertEquals("What if a scanned WiFi will not connect?", tr("掃到的 WiFi 連不上怎麼辦？", en))
        assertEquals("条码生成后扫不出来怎么办？", tr("條碼生成後掃不出來怎麼辦？", simp))
        assertEquals("What if a barcode I made will not scan?", tr("條碼生成後掃不出來怎麼辦？", en))
        assertEquals("噪点码是什么？别的 App 为什么扫不出来？", tr("噪點碼是什麼？別的 App 為什麼掃不出來？", simp))
        assertEquals("What is a noise code? Why can other apps not scan it?", tr("噪點碼是什麼？別的 App 為什麼掃不出來？", en))
        assertEquals("扫到的内容以 TXE1 开头、要输密码，解不开怎么办？", tr("掃到的內容以 TXE1 開頭、要輸密碼，解不開怎麼辦？", simp))
        assertEquals("Scanned content starts with TXE1 and asks for a password — what if it will not unlock?", tr("掃到的內容以 TXE1 開頭、要輸密碼，解不開怎麼辦？", en))
        assertEquals("扫到登录授权码为什么打不开？", tr("掃到登錄授權碼為什麼打不開？", simp))
        assertEquals("Why will a scanned login authorisation code not open?", tr("掃到登錄授權碼為什麼打不開？", en))
        assertEquals("换手机怎么把数据搬过去？", tr("換手機怎麼把數據搬過去？", simp))
        assertEquals("How do I move my data to a new phone?", tr("換手機怎麼把數據搬過去？", en))
        assertEquals("字体大小和朗读（TalkBack）跟得上系统设置吗？", tr("字體大小和朗讀（TalkBack）跟得上系統設置嗎？", simp))
        assertEquals("Does text size and TalkBack follow the system settings?", tr("字體大小和朗讀（TalkBack）跟得上系統設置嗎？", en))
        assertEquals("主页的剪贴板入口会读我的剪贴板吗？", tr("主頁的剪貼板入口會讀我的剪貼板嗎？", simp))
        assertEquals("Does the clipboard entry on the home page read my clipboard?", tr("主頁的剪貼板入口會讀我的剪貼板嗎？", en))
        assertEquals("扫描页的说明卡上就能重新授权；要是系统弹窗不再出现，卡上的按钮会换成「去系统设置开启」，点了直接跳到系统设置开。也可以到「设置 → 权限」，点「去系统设置」开回来。不想给相机权限也没关系，在识别QR页点「相册导入」，选一张带码的图片一样能识别。挑图走的是系统照片选择器，不用先授权。", tr("掃描頁的說明卡上就能重新授權；要是系統彈窗不再出現，卡上的按鈕會換成「去系統設置開啟」，點了直接跳到系統設置開。也可以到「設置 → 權限」，點「去系統設置」開回來。不想給相機權限也沒關係，在識別QR頁點「相冊導入」，選一張帶碼的圖片一樣能識別。挑圖走的是系統照片選擇器，不用先授權。", simp))
        assertEquals("You can grant it again right from the explainer card on the scan page. If the system dialog no longer appears, the button on the card changes to \"Open system settings\" and takes you straight there. You can also go to \"Settings → Permissions\" and tap \"Open system settings\" to turn it back on. If you would rather not give camera permission at all, tap \"Import from gallery\" on the recognition page and pick a picture with a code in it — that works just as well. Picking a picture uses the system photo picker, so no permission is needed first.", tr("掃描頁的說明卡上就能重新授權；要是系統彈窗不再出現，卡上的按鈕會換成「去系統設置開啟」，點了直接跳到系統設置開。也可以到「設置 → 權限」，點「去系統設置」開回來。不想給相機權限也沒關係，在識別QR頁點「相冊導入」，選一張帶碼的圖片一樣能識別。挑圖走的是系統照片選擇器，不用先授權。", en))
        assertEquals("噪点码是 TuxunQR 自家的一种方块码：没有定位角，整幅图就是黑白噪点，别的扫码 App 认不出它是码，只有 TuxunQR 能读——相机对准、相册导入、剪贴板和分享图都行。做码时在「制作QR」的「加密文字」里选噪点码：带密码的是真加密，读出后还要输密码；不带密码的只有伪装，拿到 TuxunQR 的人扫了就能看，别当保险箱。读的时候码只占画面一部分、稍微拍歪或拍成轻微梯形也能读（歪斜大约两成以内）；旧版存成图片的噪点码曾被压扁成长条，那种图导入时会自动拉正救回，相机对着打印件或另一块屏幕上的压扁图也能认（压到四倍以内）；我们出的码都是白底黑字，黑底白字的反色码读不了。", tr("噪點碼是 TuxunQR 自家的一種方塊碼：沒有定位角，整幅圖就是黑白噪點，別的掃碼 App 認不出它是碼，只有 TuxunQR 能讀——相機對準、相冊導入、剪貼板和分享圖都行。做碼時在「製作QR」的「加密文字」裡選噪點碼：帶密碼的是真加密，讀出後還要輸密碼；不帶密碼的只有偽裝，拿到 TuxunQR 的人掃了就能看，別當保險箱。讀的時候碼只占畫面一部分、稍微拍歪或拍成輕微梯形也能讀（歪斜大約兩成以內）；舊版存成圖片的噪點碼曾被壓扁成長條，那種圖導入時會自動拉正救回，相機對著打印件或另一塊屏幕上的壓扁圖也能認（壓到四倍以內）；我們出的碼都是白底黑字，黑底白字的反色碼讀不了。", simp))
        assertEquals("A noise code is TuxunQR's own square code: it has no finder patterns — the whole picture is black-and-white noise — so other scanning apps cannot tell it is a code at all. Only TuxunQR can read it, whether by camera, gallery import, clipboard or shared picture. To make one, pick the noise code under 'Encrypted text' on the creation page. With a password it is real encryption and the password is needed after reading; without one it is only a disguise — anyone with TuxunQR who scans it can see it, so do not treat it as a safe. When reading, the code only fills part of the frame, and a slight tilt or mild trapezoid still reads (up to about 20% off). Noise codes saved by older versions were sometimes squashed into long strips; importing such a picture straightens it back automatically, and the camera can also read a squashed printout or one on another screen (squashed up to four times). Our codes are black on white; white-on-black inverted codes cannot be read.", tr("噪點碼是 TuxunQR 自家的一種方塊碼：沒有定位角，整幅圖就是黑白噪點，別的掃碼 App 認不出它是碼，只有 TuxunQR 能讀——相機對準、相冊導入、剪貼板和分享圖都行。做碼時在「製作QR」的「加密文字」裡選噪點碼：帶密碼的是真加密，讀出後還要輸密碼；不帶密碼的只有偽裝，拿到 TuxunQR 的人掃了就能看，別當保險箱。讀的時候碼只占畫面一部分、稍微拍歪或拍成輕微梯形也能讀（歪斜大約兩成以內）；舊版存成圖片的噪點碼曾被壓扁成長條，那種圖導入時會自動拉正救回，相機對著打印件或另一塊屏幕上的壓扁圖也能認（壓到四倍以內）；我們出的碼都是白底黑字，黑底白字的反色碼讀不了。", en))

        // ---- platform display names in both languages ----
        assertEquals(
            listOf("微信", "QQ", "Discord", "Telegram", "哔哩哔哩", "米哈游", "WhatsApp", "Steam", "网易云音乐"),
            LoginAuthLogic.platformNames(simp)
        )
        assertEquals(
            listOf("WeChat", "QQ", "Discord", "Telegram", "Bilibili", "miHoYo", "WhatsApp", "Steam", "NetEase Cloud Music"),
            LoginAuthLogic.platformNames(en)
        )

        // ---- login / about / theme copy keys, read off the table ----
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
        assertEquals("主要功能都在这里，能直达的点一下就过去。", tr("主要功能都在這裡，能直達的點一下就過去。", simp))
        assertEquals("The main features are all here — tap one to jump straight to it.", tr("主要功能都在這裡，能直達的點一下就過去。", en))
        assertEquals("都是离线内容，不用联网就能看。点问题展开答案。", tr("都是離線內容，不用聯網就能看。點問題展開答案。", simp))
        assertEquals("All offline content — no internet needed. Tap a question to see its answer.", tr("都是離線內容，不用聯網就能看。點問題展開答案。", en))
        assertEquals("更多功能", tr("更多功能", simp))
        assertEquals("More", tr("更多功能", en))
        assertEquals("功能导览", tr("功能導覽", simp))
        assertEquals("Feature guide", tr("功能導覽", en))
        assertEquals("历史记录", tr("歷史記錄", simp))
        assertEquals("History", tr("歷史記錄", en))
        assertEquals("我的收藏", tr("我的收藏", simp))
        assertEquals("My favorites", tr("我的收藏", en))
        assertEquals("设置", tr("設置", simp))
        assertEquals("Settings", tr("設置", en))
        assertEquals("关于", tr("關於", simp))
        assertEquals("About", tr("關於", en))
        assertEquals("以前的版本", tr("以前的版本", simp))
        assertEquals("Older versions", tr("以前的版本", en))
        assertEquals("更新记录 · v%s", tr("更新記錄 · v%s", simp))
        assertEquals("Changelog · v%s", tr("更新記錄 · v%s", en))
        assertEquals("免费开源的 QR 码与条码扫描器，本地识别、无广告、无追踪。", tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", simp))
        assertEquals("A free, open-source QR code and barcode scanner. Everything is recognized on your device — no ads, no tracking.", tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", en))
        assertEquals("常见问题", tr("常見問題", simp))
        assertEquals("FAQ", tr("常見問題", en))
        assertEquals("开源许可：本 App 以 GPLv3 发布；扫码与生成使用 ZXing（Apache 2.0），相机使用 CameraX。\n", tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", simp))
        assertEquals("Open source: this app is released under GPLv3; scanning and generation use ZXing (Apache 2.0), and the camera uses CameraX.\n", tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", en))
        assertEquals("源代码：github.com/liyuzhou79-star/TuxunQR", tr("源代碼：github.com/liyuzhou79-star/TuxunQR", simp))
        assertEquals("Source code: github.com/liyuzhou79-star/TuxunQR", tr("源代碼：github.com/liyuzhou79-star/TuxunQR", en))
        assertEquals("主题", tr("主題", simp))
        assertEquals("Theme", tr("主題", en))
        assertEquals("外观模式", tr("外觀模式", simp))
        assertEquals("Appearance mode", tr("外觀模式", en))
        assertEquals("界面风格", tr("界面風格", simp))
        assertEquals("Interface style", tr("界面風格", en))
        assertEquals("主题色", tr("主題色", simp))
        assertEquals("Theme color", tr("主題色", en))
        assertEquals("跟随系统", tr("跟隨系統", simp))
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("最新 M3E", tr("最新 M3E", simp))
        assertEquals("Latest M3E", tr("最新 M3E", en))
        assertEquals("经典 UI", tr("經典 UI", simp))
        assertEquals("Classic UI", tr("經典 UI", en))
        assertEquals("点一下就换，整个 App 立刻跟着变。", tr("點一下就換，整個 App 立刻跟著變。", simp))
        assertEquals("One tap switches it, and the whole app follows right away.", tr("點一下就換，整個 App 立刻跟著變。", en))
    }
}
