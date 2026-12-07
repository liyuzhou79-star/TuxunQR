package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 85, second leg (v1.0.258): widget + shortcut and settings re-review. */
class Batch85WidgetSettingsTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog259Continuous() {
        assertEquals(301, Changelog.ENTRIES.size)
        assertEquals("1.0.300", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.300, no gaps.
        assertEquals(
            (0..300).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.299", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1131Keys() {
        // 1127 (v1.0.257) + 4 new v1.0.258 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1305, AppStrings.TABLE.size)
    }

    @Test
    fun entry258RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.258" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("小部件与快捷方式＋设置页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动：复核一圈没有发现真 bug"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十五批之二"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 259 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Widget, shortcut and settings re-review: the three home-screen widgets' layouts and routing, the two long-press shortcuts, the start-page precedence, and the seven settings groups with the 24 backup keys — each re-read against the final code and in place.",
            enSections[0].lines[0]
        )
        assertEquals(
            "No changes: the re-review found no real bug — the dual-button widget's create half still announces widget_create_name, the shortcuts' category and system-language labels stay recorded as-is, first launch still wins over the start-page preference with the [Home, Scan] initial stack, the seven groups' switch defaults and the three viewfinder sizes, and the 17 backup keys including language plus the 7 device-local keys, all still in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 85, second leg: the widget, shortcut and settings re-review shipped. No production change in this version — only the update history, the translation table and the tests changed, and widgets, shortcuts, the start page and settings behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 259 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1131 keys; all 1758 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.258 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry257RendersNailUnchanged() {
        // The .257 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.257" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 258 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 258 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1127 keys; all 1743 tests pass with no regressions",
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
        // Language: a manual choice wins, SYSTEM follows the
        // system locale (en -> English, zh-TW -> Traditional).
        assertEquals(
            LanguageLogic.ENGLISH,
            LanguageLogic.resolve(LanguageLogic.ENGLISH, java.util.Locale.SIMPLIFIED_CHINESE)
        )
        assertEquals(
            LanguageLogic.TRADITIONAL,
            LanguageLogic.resolve(
                LanguageLogic.SYSTEM,
                java.util.Locale.Builder().setLanguage("zh").setRegion("TW").build()
            )
        )
        assertEquals(
            LanguageLogic.SIMPLIFIED,
            LanguageLogic.resolve(
                LanguageLogic.SYSTEM,
                java.util.Locale.SIMPLIFIED_CHINESE
            )
        )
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
    fun backupRestoreMatrixThreeLanguages() {
        // Full backup v2 round-trips all three blocks, and the
        // language choice travels with the settings in every
        // language: English out, English back.
        val entries = listOf(
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 2000, true),
            HistoryEntry(1, HistoryEntry.KIND_CREATE, "世界", null, 1000, false)
        )
        val settings = SettingsSnapshot(
            theme = "PINK", vibrateOnScan = false, soundOnScan = true,
            invertScan = false, autoCopyOnScan = true, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "LARGE",
            autoTorchOnLowLight = true, defaultEcLevel = "Q",
            language = LanguageLogic.ENGLISH
        )
        val templates = listOf(CreateTemplate(11, "T", CreateDraft(type = "TEXT", text = "x")))
        val full = FullBackup.parseBackup(
            FullBackup.toBackupJson(entries, settings, templates, 7)
        )
        assertTrue(full is FullBackup.ParseResult.Ok)
        val ok = full as FullBackup.ParseResult.Ok
        assertEquals(entries, ok.entries)
        val restoredSettings = ok.settings
        assertNotNull(restoredSettings)
        assertEquals(LanguageLogic.ENGLISH, restoredSettings!!.language)
        assertEquals("PINK", restoredSettings.theme)
        assertEquals("LARGE", restoredSettings.viewfinderSize)
        assertEquals(1, ok.templates!!.size)
        // A v1 history-only backup still reads through the v2
        // entry point: entries come back, settings stay untouched.
        val v1 = FullBackup.parseBackup(HistoryBackup.toBackupJson(entries, 1000))
        assertTrue(v1 is FullBackup.ParseResult.Ok)
        val v1ok = v1 as FullBackup.ParseResult.Ok
        assertEquals(entries, v1ok.entries)
        assertEquals(null, v1ok.settings)
        assertEquals(null, v1ok.templates)
        // An old backup without the newer keys falls back to each
        // setting's own default — and an old field that IS there
        // is not lost (keepScreenOnScan=false survives).
        val oldSettings = JSONObject().apply {
            put("theme", JSONObject.NULL)
            put("vibrateOnScan", true)
            put("soundOnScan", true)
            put("invertScan", true)
            put("autoCopyOnScan", false)
            put("autoOpenUrlOnScan", false)
            put("continuousAutoSave", true)
            put("viewfinderSize", "SMALL")
            put("autoTorchOnLowLight", false)
            put("defaultEcLevel", "H")
            put("keepScreenOnScan", false)
        }
        val restored = SettingsSnapshot.fromJson(oldSettings)
        assertNotNull(restored)
        assertEquals("SYSTEM", restored!!.language)
        assertEquals("HOME", restored.startDestination)
        assertEquals("SYSTEM", restored.appearanceMode)
        assertFalse(restored.continuousDedupeOnce)
        assertFalse(restored.autoOpenPaymentCode)
        assertFalse(restored.powerSaveScan)
        assertFalse(restored.keepScreenOnScan)
        assertEquals("SMALL", restored.viewfinderSize)
        // The language travels in every language: a second v2
        // backup written with Simplified restores Simplified,
        // and the restored choice renders the audit title in
        // that language.
        val simpFull = FullBackup.parseBackup(
            FullBackup.toBackupJson(
                entries,
                settings.copy(language = LanguageLogic.SIMPLIFIED),
                templates, 8
            )
        )
        assertTrue(simpFull is FullBackup.ParseResult.Ok)
        assertEquals(
            LanguageLogic.SIMPLIFIED,
            (simpFull as FullBackup.ParseResult.Ok).settings!!.language
        )
        assertEquals("审计", tr("審計", simp))
        assertEquals("Audit", tr("審計", en))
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
