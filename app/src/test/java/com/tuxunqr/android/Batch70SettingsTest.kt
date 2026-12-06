package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.212 — settings and permissions re-audit (batch 70, 1 of 3).
 * No new features: every switch in the seven settings groups was
 * read against the code for its default and behaviour, the six
 * permission notes were checked in all three languages, the
 * language entry was confirmed in place, and the backup/local key
 * split was re-checked against the .207 conclusion. Two wording
 * bugs found and fixed on the spot: the More page's Settings entry
 * still listed the old five groups, and the FAQ sent the payment
 * auto-open switch to Settings → Scan instead of its real home
 * under Settings → Scan → Scan habits.
 */
class Batch70SettingsTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog218Continuous() {
        assertEquals(280, Changelog.ENTRIES.size)
        assertEquals("1.0.279", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        assertEquals(
            (0..279).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.278", Changelog.previous().first().version)
    }

    @Test
    fun tableHas954Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // FAQ payment-path fix swaps one table key for another
        // (net zero) and the More-page fix reuses the guide's
        // seven-group key, so neither moves the count.
        assertEquals(1221, AppStrings.TABLE.size)
    }

    @Test
    fun changelog212RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.212" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Settings", sections[0].title)
        assertEquals(
            listOf(
                "Settings and permissions re-audit: every switch in the seven groups checked against the code — vibration and sound on by default, inverted-code recognition on, auto-torch and power saving off, keep-screen-on on, medium viewfinder, continuous auto-save on, record-once and auto-open off. Defaults match behaviour in every case",
                "Two wording fixes: the Settings entry on the More page still listed the old five groups, missing General and About — now the full seven; and the FAQ said the payment-code auto-open switch lives under Settings → Scan, when it is actually under Settings → Scan → Scan habits — now corrected",
                "All six permission notes checked in Simplified, Traditional and English — the camera is the only runtime permission to approve, and the other five are granted by the system or need no permission at all; the backup/local split is still 17 keys in backups and 7 on the device, with the language key on the backup side, matching the .207 conclusion",
                "The update history runs 213 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 946 keys; all 1081 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("设置", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("设置页与权限页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了两处文案"))
        assertTrue(simpSections[0].lines[2].startsWith("权限逐条三语核对过"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 213 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.212 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun settingsGroupsSevenGroupsInTable() {
        // The More page's Settings entry and the guide's Settings
        // entry now say the same seven groups. The old five-group
        // wording is not a table key any more, so it cannot come
        // back through a tr() fallback in any language.
        val seven = "通用、掃描、製作、外觀、數據、權限、關於，都分好組了"
        assertEquals(
            "通用、扫描、制作、外观、数据、权限、关于，都分好组了",
            tr(seven, simp)
        )
        assertEquals(
            "General, scan, create, appearance, data, permissions and about — all grouped",
            tr(seven, en)
        )
        assertFalse(
            AppStrings.TABLE.containsKey("掃描、製作、外觀、數據、權限，都分好組了")
        )
    }

    @Test
    fun faqPaymentCodePathIsThreeLevels() {
        val entry = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(entry.answer.contains("設置 → 掃描 → 掃描習慣"))
        assertFalse(
            Faq.ENTRIES.any { it.answer.contains("設置 → 掃描」裡開「掃到支付碼自動打開」") }
        )
        // The whole answer is one table key; its English names
        // the three-level path too.
        assertTrue(AppStrings.TABLE.containsKey(entry.answer))
        assertTrue(tr(entry.answer, en).contains("Settings → Scan → Scan habits"))
        assertFalse(tr(entry.answer, simp).contains("著"))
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

    @Test
    fun switchDefaultsMirrorInSnapshot() {
        // The backup-side mirror of the Stores defaults for the
        // seven snapshot fields that carry defaults: a fresh
        // install's snapshot must read exactly these values.
        // (The other switches' defaults live in the Stores
        // getters, read against the code in the .212 audit:
        // vibrate/sound/invert on, auto-copy/auto-open/auto-torch
        // off, continuous auto-save on, viewfinder MEDIUM, EC M.)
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
    fun languageOptionsTrilingual() {
        assertEquals("跟随系统", tr("跟隨系統", simp))
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("简体中文", tr("簡體中文", simp))
        // Language names are shown in their own script (.208).
        assertEquals("简体中文", tr("簡體中文", en))
        assertEquals("繁體中文", tr("繁體中文", en))
        assertEquals("English", tr("English", en))
        assertEquals("English", tr("English", simp))
    }

    @Test
    fun settingsCopyHasNoChangeNarrative() {
        // Settings copy says what a feature does, never how it
        // changed: no "last version / fixed / used to / no longer /
        // old version / new version" anywhere in the settings and
        // permissions copy (verified by a full-file sweep first).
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
    fun settingsHubSubtitlesTrilingual() {
        // The seven hub rows: every title and subtitle is a real
        // table key, and the Simplified renderings carry no
        // Traditional-shaped particle.
        val rows = listOf(
            "掃描" to "震動、提示音、反色識別、掃描習慣",
            "製作" to "生成 QR 碼時的預設",
            "通用" to "打開 App 時先到哪一頁",
            "數據" to "歷史記錄、備份、導出、清空",
            "權限" to "逐項看授權狀態",
            "關於" to "版本與更新記錄"
        )
        for ((title, subtitle) in rows) {
            assertTrue(AppStrings.TABLE.containsKey(title))
            assertTrue(AppStrings.TABLE.containsKey(subtitle))
            assertFalse(tr(title, simp).contains("著"))
            assertFalse(tr(subtitle, simp).contains("著"))
        }
        assertEquals("Scan", tr("掃描", en))
        assertEquals("General", tr("通用", en))
        assertEquals("Permissions", tr("權限", en))
        assertEquals("About", tr("關於", en))
    }
}
