package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.ChangelogEntry
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.CreateValidation
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.ScanInfoLogic
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.UrlParts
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
        // v1.0.224: the platform name is translated (F1) — the
        // English card used to show the raw Traditional name.
        assertEquals("Login authorisation code · WeChat · QR code", loginModel.badge)
        assertEquals(
            "A login authorisation code — confirm it inside WeChat",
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


    // ---- v1.0.204: the rest of the pages -------------------------

    @Test
    fun everyTemplateFormatsCleanly() {
        // A template whose literal % was not escaped as %% blows
        // up String.format at the call site (v1.0.204 caught the
        // Code 39 one this way). Every template must survive a
        // format pass in both languages.
        for ((key, pair) in AppStrings.TABLE) {
            val sCount = Regex("(?<!%)%s").findAll(key).count()
            val dCount = Regex("(?<!%)%d").findAll(key).count()
            if (sCount == 0 && dCount == 0) continue
            val args = Array<Any?>(sCount + dCount) { i ->
                if (i < sCount) "x" else 3
            }
            for (language in listOf(
                LanguageLogic.SIMPLIFIED, LanguageLogic.ENGLISH
            )) {
                val text = tr(key, language)
                val formatted = text.format(*args)
                assertFalse("unformatted %s left in $key", "%s" in formatted)
                assertFalse("unformatted %d left in $key", "%d" in formatted)
            }
        }
    }

    @Test
    fun gs1CountryNamesTranslate() {
        assertEquals(
            "China",
            Gs1Prefix.registrationPlace("EAN_13", "6901234567890", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "中国",
            Gs1Prefix.registrationPlace("EAN_13", "6901234567890", LanguageLogic.SIMPLIFIED)
        )
        assertEquals(
            "日本",
            Gs1Prefix.registrationPlace("EAN_13", "4901234567890", LanguageLogic.SIMPLIFIED)
        )
        assertEquals(
            "United States",
            Gs1Prefix.registrationPlace("EAN_13", "0012345678905", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Books (ISBN)",
            Gs1Prefix.specialKind("EAN_13", "9781234567890", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Registered in China",
            Gs1Prefix.historySuffix("EAN_13", "6901234567890", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "注册地 中国",
            Gs1Prefix.historySuffix("EAN_13", "6901234567890", LanguageLogic.SIMPLIFIED)
        )
        // Traditional callers (no language arg) are unchanged.
        assertEquals(
            "中國",
            Gs1Prefix.registrationPlace("EAN_13", "6901234567890")
        )
    }

    @Test
    fun historySuffixesInEnglish() {
        assertEquals(
            "WeChat payment code",
            PaymentCodeLogic.historySuffix("wxp://f2f0", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "微信收款码",
            PaymentCodeLogic.historySuffix("wxp://f2f0", LanguageLogic.SIMPLIFIED)
        )
        assertEquals(
            "Drug traceability code",
            MedicalCodeLogic.kindLabel(
                MedicalCodeLogic.Kind.DRUG_TRACE, LanguageLogic.ENGLISH
            )
        )
        assertEquals(
            "Medical device UDI",
            MedicalCodeLogic.kindLabel(
                MedicalCodeLogic.Kind.GS1_UDI, LanguageLogic.ENGLISH
            )
        )
        assertEquals(
            "Login authorisation code · WeChat",
            LoginAuthLogic.historySuffix(
                "https://login.weixin.qq.com/l/abc123", LanguageLogic.ENGLISH
            )
        )
        assertEquals(
            listOf(
                "WeChat", "QQ", "Discord", "Telegram", "Bilibili",
                "miHoYo", "WhatsApp", "Steam", "NetEase Cloud Music"
            ),
            LoginAuthLogic.platformNames(LanguageLogic.ENGLISH)
        )
    }

    @Test
    fun englishSearchFindsByTranslatedLabels() {
        val url = HistoryEntry(
            1L, HistoryEntry.KIND_SCAN, "https://example.com", "QR_CODE", 0L
        )
        assertTrue(HistorySearchLogic.matches(url, "link", LanguageLogic.ENGLISH))
        assertTrue(HistorySearchLogic.matches(url, "連結", LanguageLogic.TRADITIONAL))
        assertFalse(HistorySearchLogic.matches(url, "link", LanguageLogic.TRADITIONAL))
        assertTrue("Link" in HistorySearchLogic.typeLabels(url, LanguageLogic.ENGLISH))
        val barcode = HistoryEntry(
            2L, HistoryEntry.KIND_SCAN, "6901234567890", "EAN_13", 0L
        )
        assertTrue(
            HistorySearchLogic.matches(barcode, "barcode", LanguageLogic.ENGLISH)
        )
        assertTrue(
            HistorySearchLogic.matches(barcode, "條碼", LanguageLogic.TRADITIONAL)
        )
        val login = HistoryEntry(
            3L, HistoryEntry.KIND_SCAN,
            "https://login.weixin.qq.com/l/abc123", "QR_CODE", 0L
        )
        assertTrue(
            HistorySearchLogic.matches(login, "WeChat", LanguageLogic.ENGLISH)
        )
        assertTrue(
            HistorySearchLogic.matches(login, "微信", LanguageLogic.TRADITIONAL)
        )
        // The label list itself is translated, not just the gate.
        assertTrue(
            "Barcode" in HistorySearchLogic.allTypeLabels(LanguageLogic.ENGLISH)
        )
        assertTrue(
            "条码" in HistorySearchLogic.allTypeLabels(LanguageLogic.SIMPLIFIED)
        )
    }

    @Test
    fun exportHeadersInEnglish() {
        val entry = HistoryEntry(
            1L, HistoryEntry.KIND_SCAN, "https://example.com", "QR_CODE", 0L
        )
        val csv = HistoryExport.formatCsv(listOf(entry), LanguageLogic.ENGLISH)
        assertTrue(csv.startsWith("\uFEFFType,Format,Content,Time,Favorite\n"))
        assertTrue("\"Scan\"" in csv)
        assertTrue("\"QR code\"" in csv)
        assertEquals(
            "TuxunQR history (2 items)",
            HistoryExport.txtHeader(2, LanguageLogic.ENGLISH)
        )
        assertEquals(
            "TuxunQR 历史记录（共 2 条）",
            HistoryExport.txtHeader(2, LanguageLogic.SIMPLIFIED)
        )
        // Traditional callers (no language arg) are unchanged.
        assertTrue(
            HistoryExport.formatCsv(listOf(entry)).startsWith(
                "\uFEFF類型,格式,內容,時間,收藏\n"
            )
        )
    }

    @Test
    fun barcodeValidationInEnglish() {
        val digits = BarcodeLogic.validate("EAN_13", "12a", LanguageLogic.ENGLISH)
        assertEquals(
            BarcodeValidation.Error("EAN-13 takes digits only"), digits
        )
        val length = BarcodeLogic.validate("EAN_13", "123", LanguageLogic.ENGLISH)
        assertEquals(
            BarcodeValidation.Error(
                "Enter 12 digits (the check digit is added for you) " +
                    "or the full 13. You entered 3."
            ),
            length
        )
        val base = "690123456789"
        val expected = BarcodeLogic.ean13CheckDigit(base)
        val valid = BarcodeLogic.validate("EAN_13", base + expected, LanguageLogic.ENGLISH)
        assertTrue(valid is BarcodeValidation.Ok)
        val wrongDigit = (expected + 1) % 10
        val wrong = BarcodeLogic.validate(
            "EAN_13", base + wrongDigit, LanguageLogic.ENGLISH
        )
        assertEquals(
            BarcodeValidation.Error(
                "The last check digit is wrong — from the first 12 digits " +
                    "you entered, it should be $expected"
            ),
            wrong
        )
        // Code 39 uppercases the input first, so the refused
        // character in the message is the uppercased É.
        val code39 = BarcodeLogic.validate("CODE_39", "abc\u00e9", LanguageLogic.ENGLISH)
        assertEquals(
            BarcodeValidation.Error(
                "Code 39 doesn't support the character \"\u00c9\". Use uppercase " +
                    "letters, digits and - . space $ / + % only"
            ),
            code39
        )
        // Traditional callers (no language arg) are unchanged.
        assertEquals(
            BarcodeValidation.Error("EAN-13 只能填數字"),
            BarcodeLogic.validate("EAN_13", "12a")
        )
        assertEquals(
            BarcodeValidation.Error("先填內容再生成"),
            BarcodeLogic.validate("CODE_128", "   ")
        )
    }

    @Test
    fun clipboardMessagesInEnglish() {
        assertEquals(
            "No QR code or barcode in this picture — try a clearer one",
            ClipboardLogic.noCodeMessage(LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Can't read this picture — save it to your gallery first, " +
                "then import it from there",
            ClipboardLogic.unreadableMessage(LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Recognize pictures in the clipboard",
            ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE, LanguageLogic.ENGLISH)
        )
        assertEquals(
            "从剪贴板制作",
            ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT, LanguageLogic.SIMPLIFIED)
        )
        assertEquals(
            "剪貼板沒有文字或圖片",
            ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE)
        )
    }

    @Test
    fun createHintsInEnglish() {
        val hints = CreateValidation.hintsFor(
            "URL", emptyMap(), LanguageLogic.ENGLISH
        )
        assertEquals(1, hints.size)
        assertEquals(
            "No need to type https:// — it's added when the code is made",
            hints.first().message
        )
        assertFalse(hints.first().error)
    }

    @Test
    fun scanInfoAndUrlLinesInEnglish() {
        assertEquals(
            listOf("Protocol" to "https", "Domain" to "example.com"),
            UrlParts.cardLines("https://example.com", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Unencrypted connection",
            UrlParts.historyWarning("QR_CODE", "http://example.com", LanguageLogic.ENGLISH)
        )
        val base = "690123456789"
        val expected = BarcodeLogic.ean13CheckDigit(base)
        assertEquals(
            "Checked",
            Gs1CheckDigit.cardValue("EAN_13", base + expected, LanguageLogic.ENGLISH)
        )
        assertEquals(
            "Doesn't match — it may be misread (it should be $expected)",
            Gs1CheckDigit.cardValue(
                "EAN_13", base + (expected + 1) % 10, LanguageLogic.ENGLISH
            )
        )
        assertEquals(
            listOf(
                "Error correction level" to "M (survives about 15% damage)",
                "Decode repair" to "Fixed 3 errors"
            ),
            ScanInfoLogic.displayLines(
                "QR_CODE",
                mapOf("ERROR_CORRECTION_LEVEL" to "M", "ERRORS_CORRECTED" to "3"),
                LanguageLogic.ENGLISH
            )
        )
    }

    @Test
    fun batchPlanErrorsInEnglish() {
        val failed = BatchGenerateLogic.plan(
            listOf("12a"), "EAN_13", LanguageLogic.ENGLISH
        ).first()
        assertEquals(
            BatchGenerateLogic.Planned.Failed("12a", "EAN-13 takes digits only"),
            failed
        )
        val ok = BatchGenerateLogic.plan(
            listOf("690123456789"), "EAN_13", LanguageLogic.ENGLISH
        ).first()
        assertTrue(ok is BatchGenerateLogic.Planned.Ok)
        // Traditional callers (no language arg) are unchanged.
        assertEquals(
            BatchGenerateLogic.Planned.Failed("12a", "EAN-13 只能填數字"),
            BatchGenerateLogic.plan(listOf("12a"), "EAN_13").first()
        )
    }


    // ---- v1.0.205: guide, FAQ and update history ---------------
    // (tableHas917Keys lived here; v1.0.206 replaces it with
    // tableHas921Keys in Batch68LangTest.)

    @Test
    fun guideAndFaqAreTableKeys() {
        assertEquals(4, FeatureGuide.GROUPS.size)
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val strings = ArrayList<String>()
        for (group in FeatureGuide.GROUPS) {
            strings += group.title
            for (entry in group.entries) {
                strings += entry.title
                strings += entry.blurb
            }
        }
        for (entry in Faq.ENTRIES) {
            strings += entry.question
            strings += entry.answer
        }
        assertEquals(86, strings.toSet().size)
        for (text in strings) {
            val pair = AppStrings.TABLE[text]
            assertTrue("guide/FAQ string not in table: $text", pair != null)
            assertTrue("empty Simplified for $text", pair!!.first.isNotBlank())
            assertTrue("empty English for $text", pair.second.isNotBlank())
        }
    }

    @Test
    fun guideFaqSpotChecks() {
        assertEquals(
            "Live camera scanning",
            tr("相機實時掃描", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "相机实时扫描",
            tr("相機實時掃描", LanguageLogic.SIMPLIFIED)
        )
        assertEquals("More", tr("其他", LanguageLogic.ENGLISH))
        assertEquals(
            "What if a code will not scan?",
            tr("掃不到怎麼辦？", LanguageLogic.ENGLISH)
        )
        assertEquals(
            "What is a noise code? Why can other apps not scan it?",
            tr("噪點碼是什麼？別的 App 為什麼掃不出來？", LanguageLogic.ENGLISH)
        )
        assertTrue(
            tr(
                "一共 19 種：QR、Micro QR、rMQR、Data Matrix、PDF417、Aztec、MaxiCode 七種二維碼，和 EAN-13、EAN-8、UPC-A、UPC-E、Code 128、Code 39、Code 93、ITF、Codabar、GS1 DataBar、GS1 DataBar 擴展、GS1 DataBar 有限十二種條碼；自家的噪點碼也能掃（見下面噪點碼那條）。漢信碼和微信小程序碼不在這個清單裡，掃不出來。識別主力是 zxing-cpp 引擎，它認不出的，還有第二個引擎接著試；QR 碼前兩個都認不出的，還有一套微信同款的檢測模型在本機兜底。",
                LanguageLogic.ENGLISH
            ).startsWith(
                "19 kinds in total: seven 2D codes — QR, Micro QR, rMQR, " +
                    "Data Matrix, PDF417, Aztec and MaxiCode — and twelve barcodes"
            )
        )
    }

    @Test
    fun changelogSupportsLanguagesBoundary() {
        assertFalse(
            Changelog.supportsLanguages(ChangelogEntry("1.0.204", emptyList()))
        )
        assertFalse(
            Changelog.supportsLanguages(ChangelogEntry("1.0.99", emptyList()))
        )
        assertFalse(
            Changelog.supportsLanguages(ChangelogEntry("x", emptyList()))
        )
        assertTrue(
            Changelog.supportsLanguages(ChangelogEntry("1.0.205", emptyList()))
        )
        assertTrue(
            Changelog.supportsLanguages(ChangelogEntry("1.0.206", emptyList()))
        )
    }

    @Test
    fun changelog205RendersInEnglish() {
        // The 1.0.205 entry is no longer current() (v1.0.206 is),
        // so pin it by version instead of by position.
        val current = Changelog.ENTRIES.first { it.version == "1.0.205" }
        assertEquals("1.0.205", current.version)
        val sections = Changelog.displaySections(current, LanguageLogic.ENGLISH)
        assertEquals(1, sections.size)
        assertEquals("Language", sections[0].title)
        assertEquals(
            listOf(
                "Trilingual support, part three: all 25 guide entries and 16 FAQ entries now speak three languages, and update history runs in three languages from this version on — older entries stay exactly as written",
                "The guide and FAQ follow the display language: all four groups — scan, create, history and more — plus every expanded FAQ answer",
                "Update history is trilingual from new entries on: headings and lines show in the display language, while entries from 1.0.204 and earlier keep their original Traditional text",
                "Missing-key tests cover all 917 entries in the translation table (836 + 81), and 6 new trilingual tests pin down the guide, FAQ and update history; update history runs 206 entries from 1.0.0 to this version with no gaps; all 1015 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        // Simplified renders too.
        val simp = Changelog.displaySections(current, LanguageLogic.SIMPLIFIED)
        assertEquals("语言", simp[0].title)
        assertTrue(simp[0].lines[0].startsWith("三语支持第三版"))
    }

    @Test
    fun changelogOldEntriesStayVerbatim() {
        // Every pre-1.0.205 entry renders exactly as stored, in
        // every language — even a line that happens to match a
        // table key must not change.
        var checked = 0
        for (entry in Changelog.ENTRIES) {
            if (Changelog.supportsLanguages(entry)) continue
            for (language in listOf(
                LanguageLogic.SIMPLIFIED,
                LanguageLogic.ENGLISH,
                LanguageLogic.TRADITIONAL
            )) {
                assertEquals(
                    "entry ${entry.version} changed under $language",
                    entry.sections,
                    Changelog.displaySections(entry, language)
                )
            }
            checked++
        }
        assertEquals(205, checked)
    }

    // ---- backup classification ---------------------------------

    @Test
    fun languageIsBackedUp() {
        assertTrue("language" in SettingsStore.KNOWN_KEYS)
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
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
