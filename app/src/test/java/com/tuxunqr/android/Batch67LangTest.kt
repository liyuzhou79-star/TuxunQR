package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.ShareTextLogic
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.203 — trilingual support (Simplified / Traditional /
 * English). The language decision lives in one place
 * (LanguageLogic), the strings in one table (AppStrings), and a
 * missing key always falls back to the Traditional text, never
 * to a blank or a crash.
 */
class Batch67LangTest {

    // ---- language resolution -----------------------------------

    @Test
    fun resolveFollowsSystemLocale() {
        assertEquals(
            LanguageLogic.SIMPLIFIED,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh", "CN"))
        )
        assertEquals(
            LanguageLogic.SIMPLIFIED,
            LanguageLogic.resolve(
                LanguageLogic.SYSTEM,
                Locale.Builder().setLanguage("zh").setScript("Hans").build()
            )
        )
        assertEquals(
            LanguageLogic.TRADITIONAL,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh", "TW"))
        )
        assertEquals(
            LanguageLogic.TRADITIONAL,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh", "HK"))
        )
        assertEquals(
            LanguageLogic.TRADITIONAL,
            LanguageLogic.resolve(
                LanguageLogic.SYSTEM,
                Locale.Builder().setLanguage("zh").setScript("Hant").build()
            )
        )
        // A bare "zh" carries no script or region evidence for
        // Simplified, so it stays with the language the app
        // shipped with.
        assertEquals(
            LanguageLogic.TRADITIONAL,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("zh"))
        )
        assertEquals(
            LanguageLogic.ENGLISH,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("en", "US"))
        )
        // Outside the three languages the ruling is English.
        assertEquals(
            LanguageLogic.ENGLISH,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("fr"))
        )
        assertEquals(
            LanguageLogic.ENGLISH,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, Locale("ja", "JP"))
        )
        assertEquals(
            LanguageLogic.ENGLISH,
            LanguageLogic.resolve(LanguageLogic.SYSTEM, null)
        )
    }

    @Test
    fun manualChoiceBeatsSystem() {
        for (choice in listOf(
            LanguageLogic.SIMPLIFIED,
            LanguageLogic.TRADITIONAL,
            LanguageLogic.ENGLISH
        )) {
            assertEquals(
                choice,
                LanguageLogic.resolve(choice, Locale("zh", "CN"))
            )
            assertEquals(
                choice,
                LanguageLogic.resolve(choice, Locale("en", "US"))
            )
        }
    }

    @Test
    fun normalizeUnknownIsSystem() {
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize(null))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize(""))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize("FRENCH"))
        assertEquals(
            LanguageLogic.SIMPLIFIED,
            LanguageLogic.normalize(LanguageLogic.SIMPLIFIED)
        )
    }

    // ---- the string table --------------------------------------

    /** Counts %s placeholders, ignoring %% (a literal percent). */
    private fun placeholders(text: String): Int =
        Regex("(?<!%)%s").findAll(text).count()

    @Test
    fun everyTableEntryHasBothLanguages() {
        assertTrue(AppStrings.TABLE.isNotEmpty())
        for ((key, pair) in AppStrings.TABLE) {
            assertTrue("empty key", key.isNotBlank())
            assertTrue("empty Simplified for $key", pair.first.isNotBlank())
            assertTrue("empty English for $key", pair.second.isNotBlank())
            assertEquals(
                "placeholder mismatch for $key",
                placeholders(key),
                placeholders(pair.first)
            )
            assertEquals(
                "placeholder mismatch for $key",
                placeholders(key),
                placeholders(pair.second)
            )
        }
    }

    @Test
    fun unknownKeyFallsBackToTraditional() {
        val missing = "這句話不在表裡"
        assertEquals(missing, tr(missing, LanguageLogic.ENGLISH))
        assertEquals(missing, tr(missing, LanguageLogic.SIMPLIFIED))
        assertEquals(missing, tr(missing, "GARBAGE"))
        assertEquals("取消", tr("取消", "GARBAGE"))
    }

    @Test
    fun spotCheckCoreWords() {
        assertEquals("Cancel", tr("取消", LanguageLogic.ENGLISH))
        assertEquals("取消", tr("取消", LanguageLogic.SIMPLIFIED))
        assertEquals("取消", tr("取消", LanguageLogic.TRADITIONAL))
        assertEquals("Scan result", tr("掃描結果", LanguageLogic.ENGLISH))
        assertEquals("扫描结果", tr("掃描結果", LanguageLogic.SIMPLIFIED))
        assertEquals("Continuous scan", tr("連續掃描", LanguageLogic.ENGLISH))
        assertEquals("Language", tr("語言", LanguageLogic.ENGLISH))
        assertEquals("语言", tr("語言", LanguageLogic.SIMPLIFIED))
        assertEquals("Follow system", tr("跟隨系統", LanguageLogic.ENGLISH))
        // Language names stay in their own language.
        assertEquals("简体中文", tr("簡體中文", LanguageLogic.SIMPLIFIED))
        assertEquals("繁體中文", tr("繁體中文", LanguageLogic.TRADITIONAL))
        assertEquals("English", tr("English", LanguageLogic.ENGLISH))
        // Simplified is mainland wording, not a mechanical
        // character swap: 軟件 stays 软件, never 軟件.
        assertEquals(
            "开源软件 · 本地识别 · 不收集任何数据",
            tr("開源軟件 · 本地識別 · 不收集任何數據", LanguageLogic.SIMPLIFIED)
        )
    }

    @Test
    fun formatTemplatesRoundTrip() {
        assertEquals(
            "Scanned 3 · made 2 today",
            tr("已掃 %s 條 · 已做 %s 條", LanguageLogic.ENGLISH).format(3, 2)
        )
        assertEquals(
            "已扫 3 条 · 已做 2 条",
            tr("已掃 %s 條 · 已做 %s 條", LanguageLogic.SIMPLIFIED).format(3, 2)
        )
        assertEquals(
            "Found 2 codes in this picture. Tap a marker to see its result.",
            tr(
                "這張圖裡找到 %s 個碼，點一個標記看它的結果",
                LanguageLogic.ENGLISH
            ).format(2)
        )
        // A literal percent survives String.format as one percent.
        assertEquals(
            "Code 39 doesn't support the character \"x\". Use uppercase " +
                "letters, digits and - . space $ / + % only",
            tr(
                "Code 39 不支持「%s」這個字符，只能用大寫字母、數字和 - . 空格 $ / + %%",
                LanguageLogic.ENGLISH
            ).format("x")
        )
    }

    // ---- display-site coverage: logic still returns Traditional,
    // ---- the table must hold every string the core pages show ---

    @Test
    fun scanHintsAreAllTableKeys() {
        for (hint in ScanHintLogic.Hint.entries) {
            val text = ScanHintLogic.text(hint)
            assertTrue("hint not in table: $text", text in AppStrings.TABLE)
            assertTrue(tr(text, LanguageLogic.ENGLISH).isNotBlank())
            assertTrue(tr(text, LanguageLogic.SIMPLIFIED).isNotBlank())
        }
    }

    @Test
    fun formatDisplayNamesTranslate() {
        val formats = listOf(
            null, "", "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE",
            "MAXICODE", "DATA_MATRIX", "PDF_417", "AZTEC",
            "EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128",
            "CODE_39", "CODE_93", "ITF", "CODABAR",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED", "NOISE"
        )
        for (format in formats) {
            val name = FormatNames.displayName(format)
            assertTrue(tr(name, LanguageLogic.ENGLISH).isNotBlank())
            assertTrue(tr(name, LanguageLogic.SIMPLIFIED).isNotBlank())
        }
        assertEquals("QR code", FormatNames.displayName("QR_CODE", LanguageLogic.ENGLISH))
        assertEquals("QR 码", FormatNames.displayName("QR_CODE", LanguageLogic.SIMPLIFIED))
        assertEquals("Noise code", FormatNames.displayName("NOISE", LanguageLogic.ENGLISH))
        assertEquals("GS1 DataBar Expanded", FormatNames.displayName("DATA_BAR_EXPANDED", LanguageLogic.ENGLISH))
    }

    @Test
    fun resultCardBuildInEnglish() {
        val wifi = ScanContent.Wifi(
            raw = "WIFI:S:HomeNet;T:WPA;P:secret;;",
            ssid = "HomeNet", password = "secret",
            security = "WPA", hidden = false
        )
        val model = ResultCardLogic.build(
            wifi, "QR_CODE", 0L, "", LanguageLogic.ENGLISH
        )
        assertEquals("WiFi · QR code", model.badge)
        assertEquals(
            listOf("Name" to "HomeNet", "Password" to "secret", "Encryption" to "WPA"),
            model.fields
        )
        val login = ScanContent.LoginAuth(raw = "weixin://login", platform = "微信")
        val loginModel = ResultCardLogic.build(
            login, "QR_CODE", 0L, "", LanguageLogic.ENGLISH
        )
        assertEquals("Login authorisation code · 微信 · QR code", loginModel.badge)
        assertEquals(
            "A login authorisation code — confirm it inside 微信",
            loginModel.fields.first { it.first == "Details" }.second
        )
        // Traditional callers (no language arg) are unchanged.
        val tradModel = ResultCardLogic.build(wifi, "QR_CODE", 0L, "")
        assertEquals("WiFi · QR 碼", tradModel.badge)
        assertEquals("名稱" to "HomeNet", tradModel.fields[0])
    }

    @Test
    fun shareTextInEnglish() {
        val wifi = ScanContent.Wifi(
            raw = "WIFI:S:HomeNet;T:WPA;P:secret;;",
            ssid = "HomeNet", password = "secret",
            security = "WPA", hidden = false
        )
        assertEquals(
            "WiFi\nName：HomeNet\nPassword：secret\nEncryption：WPA",
            ShareTextLogic.textFor(wifi, "QR_CODE", "", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "WiFi\n名稱：HomeNet\n密碼：secret\n加密：WPA",
            ShareTextLogic.textFor(wifi, "QR_CODE", "")
        )
    }

    // ---- backup classification ---------------------------------

    @Test
    fun languageIsBackedUp() {
        assertTrue("language" in SettingsStore.KNOWN_KEYS)
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
        val snapshot = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = true, soundOnScan = true,
            invertScan = true, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", keepScreenOnScan = true,
            powerSaveScan = false, startDestination = "HOME",
            appearanceMode = "SYSTEM", continuousDedupeOnce = false,
            autoOpenPaymentCode = false, language = LanguageLogic.ENGLISH
        )
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
        // Backups written before v1.0.203 have no language key:
        // they read back as SYSTEM instead of dropping the block.
        val oldJson = snapshot.toJson()
        oldJson.remove("language")
        assertEquals(
            LanguageLogic.SYSTEM,
            SettingsSnapshot.fromJson(oldJson)?.language
        )
        // And the full backup carries it end to end.
        val doc = FullBackup.toBackupJson(
            entries = emptyList(), settings = snapshot,
            templates = emptyList(), exportedAtMs = 1L
        )
        val restored = FullBackup.parseBackup(doc) as? FullBackup.ParseResult.Ok
        assertEquals(LanguageLogic.ENGLISH, restored?.settings?.language)
    }
}
