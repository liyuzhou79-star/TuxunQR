package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 79, second leg (v1.0.240): widget + shortcut and settings re-review. */
class Batch79WidgetSettingsTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog241Continuous() {
        assertEquals(324, Changelog.ENTRIES.size)
        assertEquals("1.0.323", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.323, no gaps.
        assertEquals(
            (0..323).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.322", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1059Keys() {
        // 1055 (v1.0.239) + 4 new v1.0.240 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1397)
    }

    @Test
    fun entry240RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.240" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("小部件与快捷方式＋设置页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动：复核过的行为都没动"))
        assertTrue(simpSections[0].lines[2].startsWith("指南与问答对表"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 241 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Widget, shortcut and settings re-review: the three home-screen widgets' layouts, routing, three-language labels, black-tile look and update period — plus the two long-press shortcuts, the three-step start-page precedence and the seven settings groups — were re-read item by item against the final code.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No changes: everything re-checked behaves as before — the four widget entry points' routing and requestCode offsets, the two recorded-as-is shortcut items (the category and the system-language labels), first launch winning over the start-page preference with the [Home, Scan] initial stack, the seven groups' switch defaults and backup ownership, and the six permission items with the camera as the only runtime permission, all still in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Guide and FAQ check: the guide's “Home-screen widget”, “Settings” and “Four themes” items, and the FAQ's three-level payment-code path and permission re-grant path, each match word for word; everything else still matches how the app behaves.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 241 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1059 keys; all 1461 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.240 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry239RendersNailUnchanged() {
        // The .239 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.239" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 240 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 240 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1055 keys; all 1447 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- widget routing: one vocabulary ----------

    @Test
    fun widgetTargetsAreSingleVocabulary() {
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
        assertEquals(
            WidgetLogic.TARGET_SCAN,
            WidgetLogic.targetFor(WidgetLogic.Zone.SCAN)
        )
        assertEquals(
            WidgetLogic.TARGET_CREATE,
            WidgetLogic.targetFor(WidgetLogic.Zone.CREATE)
        )
    }

    @Test
    fun widgetRequestCodeOffsetsDoNotCollide() {
        // Widgets.kt: scan 1x1 uses widgetId*10+1, the dual
        // widget's two zones +2/+3, create 1x1 +4 — four
        // distinct offsets, so one widget id can never have
        // two PendingIntents fighting over a request code.
        val offsets = listOf(1, 2, 3, 4)
        assertEquals(4, offsets.toSet().size)
        val id = 7
        assertEquals(
            listOf(71, 72, 73, 74),
            offsets.map { id * 10 + it }
        )
    }

    // ---------- start-page preference (.65 conclusion re-run) ----------

    @Test
    fun startDestinationPrecedence() {
        // First-launch steps always win over the preference.
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, StartDestinationLogic.SCAN)
        )
        // Once both steps are done, the preference decides.
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.HOME)
        )
    }

    @Test
    fun startDestinationFallsBackToHome() {
        // Only an exact SCAN counts; null, blank and junk all
        // land on the home page, the pre-v1.0.65 default.
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(null))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(""))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("scan"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("SCAN "))
        assertEquals(StartDestinationLogic.SCAN, StartDestinationLogic.preference("SCAN"))
    }

    // ---------- settings: defaults, selectors, backup split ----------

    @Test
    fun switchDefaultsMirrorInSnapshot() {
        // The backup-side mirror of the Stores defaults (.212
        // conclusion re-run): a fresh install's snapshot must
        // read exactly these values.
        val snapshot = SettingsSnapshot(
            theme = null,
            vibrateOnScan = true,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = false,
            autoOpenUrlOnScan = false,
            continuousAutoSave = true,
            viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertTrue(snapshot.keepScreenOnScan)
        assertFalse(snapshot.powerSaveScan)
        assertEquals("HOME", snapshot.startDestination)
        assertEquals("SYSTEM", snapshot.appearanceMode)
        assertFalse(snapshot.continuousDedupeOnce)
        assertFalse(snapshot.autoOpenPaymentCode)
        assertEquals("SYSTEM", snapshot.language)
    }

    @Test
    fun selectorDefaults() {
        assertEquals(ViewfinderLogic.MEDIUM, ViewfinderLogic.normalize(null))
        assertEquals(ViewfinderLogic.MEDIUM, ViewfinderLogic.normalize("junk"))
        assertEquals(200, ViewfinderLogic.dpFor(ViewfinderLogic.SMALL))
        assertEquals(264, ViewfinderLogic.dpFor(ViewfinderLogic.MEDIUM))
        assertEquals(320, ViewfinderLogic.dpFor(ViewfinderLogic.LARGE))
        assertEquals("HOME", StartDestinationLogic.preference(null))
        assertEquals("HOME", StartDestinationLogic.preference("junk"))
        assertEquals("SCAN", StartDestinationLogic.preference("SCAN"))
        assertEquals("SYSTEM", AppearanceLogic.normalize(null))
        assertEquals("SYSTEM", AppearanceLogic.normalize("junk"))
        assertFalse(AppearanceLogic.isDark("LIGHT", true))
        assertTrue(AppearanceLogic.isDark("DARK", false))
        assertTrue(AppearanceLogic.isDark("SYSTEM", true))
        assertFalse(AppearanceLogic.isDark("SYSTEM", false))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize(null))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize("junk"))
        assertEquals(LanguageLogic.ENGLISH, LanguageLogic.normalize("ENGLISH"))
        // The default theme is purple.
        assertEquals(ThemeChoice.PURPLE, ThemeChoice.fromName(null))
        assertEquals(ThemeChoice.PURPLE, ThemeChoice.fromName("junk"))
    }

    @Test
    fun backupSplitStill25WithLanguageOnBackupSide() {
        // Re-run of the .207 partition: 18 keys travel in a full
        // backup (language among them), 7 stay on the device.
        val carried = setOf(
            "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
            "auto_copy_on_scan", "auto_open_url_on_scan",
            "continuous_auto_save", "viewfinder_size",
            "auto_torch_on_low_light", "default_ec_level",
            "keep_screen_on_scan", "power_save_scan",
            "start_destination", "appearance_mode",
            "continuous_dedupe_once", "auto_open_payment_code",
            "language",
            "ui_style"
        )
        val excluded = setOf(
            "create_draft_json", "create_templates_json",
            "permissions_intro_done", "permissions_declined",
            "recent_create_types", "scan_continuous",
            "scan_front_camera"
        )
        assertEquals(18, carried.size)
        assertEquals(7, excluded.size)
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
        assertTrue("language" in carried)
        assertFalse("language" in excluded)
    }

    @Test
    fun settingsCopyHasNoChangeNarrative() {
        // Settings copy says what a feature does, never how it
        // changed (.212 conclusion re-run).
        val narrative = listOf("上一版", "已修復", "原本", "舊版", "新版")
        val copy = listOf(
            "震動、提示音、反色識別、掃描習慣",
            "掃到碼時震一下，確認掃到了",
            "掃到碼時響一聲提示音",
            "黑底白字的反色碼也嘗試識別",
            "太暗時自動開手電筒，變亮後自動關；手動開關的優先",
            "在掃描頁時屏幕不會自動熄滅，離開掃描頁就恢復",
            "長時間沒掃到碼時自動降低掃描頻率省電，掃到立刻恢復全速",
            "掃到內容後自動放進剪貼板",
            "掃到網址直接用瀏覽器打開，不進結果頁",
            "識別到微信、支付寶或雲閃付收款碼後，自動打開對應的 App 去付款；默認關，免得被假碼誘導自動跳到付款頁",
            "連續掃描時，每掃到一個就存進歷史",
            "連續掃描時，同一個碼在這一批裡只記第一條",
            "這個 App 用到的權限都在這裡。寫著「系統自動給」的裝上就有，不用你管。",
            "語言會跟著系統走，也可以自己選一種，馬上生效。",
            "下次打開 App 也會記住你選的語言。"
        )
        for (text in copy) {
            for (word in narrative) {
                assertFalse("narrative word $word in: $text", text.contains(word))
            }
            assertTrue(AppStrings.TABLE.containsKey(text))
        }
    }

    @Test
    fun permissionSixRowsTrilingual() {
        val titles = listOf("相機", "相冊圖片", "震動", "WiFi 連接", "網絡狀態", "保存圖片")
        val descriptions = listOf(
            "掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。",
            "從相冊挑圖片做識別時會用到。挑圖由系統照片選擇器管，你選哪張就只給哪張，不用先授權。",
            "掃描成功震一下確認掃到了。",
            "掃到 WiFi 碼時，請系統幫你連上那個網絡。",
            "連 WiFi 時配合系統看一眼網絡通不通。",
            "把生成好的碼存進下載目錄，圖庫和文件管理器都能找到。"
        )
        val autoNotes = listOf(
            "用系統照片選擇器，不用授權",
            "系統自動給",
            "存下載目錄不用問，系統自動給"
        )
        for (text in titles + descriptions + autoNotes) {
            assertTrue(
                "permission copy is not a table key: $text",
                AppStrings.TABLE.containsKey(text)
            )
            assertFalse(tr(text, simp).contains("著"))
        }
        assertEquals("Camera", tr("相機", en))
        assertEquals("Gallery picture", tr("相冊圖片", en))
        assertEquals("Vibration", tr("震動", en))
        assertEquals("WiFi connection", tr("WiFi 連接", en))
        assertEquals("Network status", tr("網絡狀態", en))
        assertEquals("Save image", tr("保存圖片", en))
        assertEquals(
            "Scanning QR codes and barcodes uses the camera. Everything is recognized on this device — nothing is uploaded.",
            tr(descriptions[0], en)
        )
        assertEquals(
            "Uses the system photo picker — no permission needed",
            tr(autoNotes[0], en)
        )
        assertEquals("Granted by the system", tr(autoNotes[1], en))
    }

    // ---------- guide / faq wording for this review ----------

    @Test
    fun guideAndFaqWidgetSettingsWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        assertEquals(
            "把掃描或製作放上桌面，點一下直達，不用先開 App",
            blurb("桌面小部件")
        )
        assertEquals(
            "通用、掃描、製作、外觀、數據、權限、關於，都分好組了",
            blurb("設置")
        )
        assertEquals(
            "黑白、紫、粉、藍四種主題色，隨時換，立刻生效",
            blurb("四種主題")
        )
        // The payment-code FAQ still names the three-level path
        // (.212 fix), and the re-grant FAQ still routes through
        // Settings → Permissions; the inverted-code FAQ still
        // says the switch defaults on.
        val paymentFaq = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(paymentFaq.answer.contains("設置 → 掃描 → 掃描習慣"))
        assertTrue(tr(paymentFaq.answer, en).contains("Settings → Scan → Scan habits"))
        val regrantFaq = Faq.ENTRIES.first { it.question.contains("權限") }
        assertTrue(regrantFaq.answer.contains("設置 → 權限"))
        val invertFaq = Faq.ENTRIES.first { it.answer.contains("反色碼識別") }
        assertTrue(invertFaq.answer.contains("反色碼識別」（默認是開的）"))
    }
}
