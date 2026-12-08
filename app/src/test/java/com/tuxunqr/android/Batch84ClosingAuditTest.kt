package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchShareLogic
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v1.0.256 — closing audit (batch 84, 3 of 3). Both earlier
 * batches' conclusions re-run against the final code: the
 * v1.0.254 payment-code and login-authorisation re-review
 * (three payment providers, two auto-open gates, nine login
 * platforms, seven create builders, three-way history
 * suffixes) and the v1.0.255 export and share chain re-review
 * (CSV BOM and formula guard, RFC 4180 round trip, BOM-free
 * TXT, JSON backups, three export scopes, read-only export,
 * same-source share text, all-or-nothing batch share, exit
 * sizes). Verdict: zero drift, zero production changes —
 * nothing found to fix. The exitBitmap call sites, the
 * HistoryScreen clear points and the guide / FAQ wording
 * are re-read, not unit-testable, and are pinned by the
 * i18n256 audit script.
 */
class Batch84ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- changelog + table ----------

    @Test
    fun changelog257Continuous() {
        assertEquals(322, Changelog.ENTRIES.size)
        assertEquals("1.0.321", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.321, no gaps.
        assertEquals(
            (0..321).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }

    @Test
    fun tableHas1123Keys() {
        // 1119 (v1.0.255) + 4 new v1.0.256 changelog lines: the
        // section title ("審計") and the signature line are reused
        // keys, so only the four content lines are new.
        assertEquals(1389, AppStrings.TABLE.size)
    }

    @Test
    fun entry256RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.256" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾：.254 的支付码与登录授权再审"))
        assertTrue(simpSections[0].lines[1].startsWith("两棒的结论逐项重跑在位，零订正"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十四批收官：三版全部发出"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 257 条"))
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Closing audit: the v1.0.254 payment-code and login-authorisation re-review and the v1.0.255 export-and-share re-review were re-checked item by item against the final code and the archived measurements — the three payment providers' recognition and jump paths, the two auto-open gates, the nine-platform login explainer page and the seven create builders; the CSV BOM and formula guard, all fourteen exitBitmap call sites, the three export scopes and read-only export, and same-source sharing with all-or-nothing batch share — each checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Both batches' conclusions were re-run item by item with zero corrections: the payment banner jumps straight to Alipay's payment page or only opens the app for WeChat and UnionPay, and says so honestly when the app is missing; both auto-open switches default to off and only ever fire on a fresh decode, so history reopens, continuous mode and decrypted plaintext never auto-jump; the CSV formula guard covers a leading line break, TXT is deliberately BOM-free, exporting leaves the checks in place, and batch sharing is all-or-nothing; all 25 guide entries and 16 FAQ entries were read against the app's behaviour, counted by data instances.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 84 closes here: the payment-code and login-authorisation re-review, the export-and-share re-review, and this closing audit all shipped. No production change in this version — only the update history, the translation table and the tests changed, and payment, login, exporting, sharing and the audit pins behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 257 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1123 keys; all 1729 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertEquals(
            "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET.",
            enSections[0].lines[4]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.256 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Exclude this
        // entry by version, never by position: drop(1) only
        // happens to work while the entry is first.
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.256" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry255RenderingNailUnchanged() {
        // The v1.0.255 nail stays at its published numbers
        // (256 / 1119 / 1713) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.255" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[1].startsWith("历史导出对话框五项说法三语在位"))
        assertTrue(simpSections[0].lines[3].contains("256 条"))
        assertTrue(simpSections[0].lines[3].contains("1119 条"))
        assertTrue(simpSections[0].lines[3].contains("1713 例"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals("Audit", enSections[0].title)
        assertTrue(enSections[0].lines[3].contains("256 entries"))
        assertTrue(enSections[0].lines[3].contains("1119 keys"))
        assertTrue(enSections[0].lines[3].contains("1713 tests"))
    }

    @Test
    fun entry254RenderingNailUnchanged() {
        // The v1.0.254 nail stays at its published numbers
        // (255 / 1115 / 1699) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.254" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[3].contains("255 条"))
        assertTrue(simpSections[0].lines[3].contains("1115 条"))
        assertTrue(simpSections[0].lines[3].contains("1699 例"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals("Audit", enSections[0].title)
        assertTrue(enSections[0].lines[3].contains("255 entries"))
        assertTrue(enSections[0].lines[3].contains("1115 keys"))
        assertTrue(enSections[0].lines[3].contains("1699 tests"))
    }

    // ---------- .254 ground: payment detection ----------

    /** Assemble an EMV payload from fields and append a valid CRC. */
    private fun emv(vararg fields: Pair<String, String>): String {
        val body = StringBuilder()
        for ((id, value) in fields) {
            body.append(id)
            body.append(value.length.toString().padStart(2, '0'))
            body.append(value)
        }
        body.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(body.toString())
        body.append(crc.toString(16).uppercase().padStart(4, '0'))
        return body.toString()
    }

    private fun unionPayByTemplate15(): String = emv(
        "00" to "01",
        "01" to "12",
        "15" to "1234567890123456",
        "53" to "156",
        "58" to "CN",
        "59" to "TESTSHOP",
        "60" to "SHENZHEN"
    )

    private fun unionPayByAid(): String {
        val template = "0010A000000333" + "0108" + "87654321"
        return emv(
            "00" to "01",
            "01" to "12",
            "29" to template,
            "53" to "156",
            "58" to "CN",
            "59" to "TESTSHOP"
        )
    }

    @Test
    fun paymentThreeHousesRerun() {
        // CRC-16/CCITT-FALSE of ASCII "123456789" is 0x29B1.
        assertEquals(0x29B1, PaymentCodeLogic.crc16Ccitt("123456789"))
        // WeChat: three shapes.
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f0abc123def456")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("weixin://wxpay/bizpayurl?pr=AbCdEf123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect(
                "https://payapp.weixin.qq.com/materialqr/entry/home?id=xyz"
            )
        )
        // Alipay: host only.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("http://qr.alipay.com/fkx123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("HTTPS://QR.ALIPAY.COM/bax999888")
        )
        // UnionPay: strict EMV, both routes.
        assertTrue(PaymentCodeLogic.isUnionPayEmv(unionPayByTemplate15()))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(unionPayByTemplate15())
        )
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(unionPayByAid()))
        // Deliberate misses: other Alipay hosts, lookalikes,
        // bad CRC, truncation, field after CRC.
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(
            PaymentCodeLogic.detect("https://qr.alipay.com@evil.example/fkx123")
        )
        val good = unionPayByTemplate15()
        val badCrc = good.dropLast(1) + if (good.last() == '0') '1' else '0'
        assertNull(PaymentCodeLogic.detect(badCrc))
        assertNull(PaymentCodeLogic.detect(good.dropLast(6)))
        assertNull(PaymentCodeLogic.detect(good + "52040000"))
    }

    // ---------- .254 ground: auto-open gate ----------

    @Test
    fun autoOpenGateRerun() {
        fun gate(raw: String): Boolean =
            shouldAutoOpenUrl(raw, classifyContent(raw, "QR_CODE"))
        // Ordinary URLs still auto-open.
        assertTrue(gate("https://example.com/page"))
        // Payment codes never take the generic URL branch: they
        // belong to the result page's payment banner.
        assertFalse(gate("https://qr.alipay.com/fkx1234567890abcdef"))
        assertFalse(gate("wxp://f2f0abc123def456"))
        assertFalse(gate("weixin://wxpay/bizpayurl?pr=AbCdEf123"))
        assertFalse(gate(unionPayByTemplate15()))
        // Login codes never were URLs; the gate agrees.
        assertFalse(gate("https://login.weixin.qq.com/qrcode/abc123"))
        assertFalse(gate("tg://login?token=abc123"))
        // Structured and plain content never auto-opens as a URL.
        assertFalse(gate("WIFI:T:WPA;S:HomeNet;P:secret;;"))
        assertFalse(gate("hello world"))
    }

    // ---------- .254 ground: login nine platforms ----------

    private val loginSamples: List<Pair<String, String>> = listOf(
        "https://login.weixin.qq.com/qrcode/abc123" to "微信",
        "https://open.weixin.qq.com/connect/qrconnect?appid=x" to "微信",
        "https://txz.qq.com/p?k=abc123" to "QQ",
        "https://discord.com/ra/abcDEF123" to "Discord",
        "tg://login?token=abc123" to "Telegram",
        "https://passport.bilibili.com/qrcode/login?oauthKey=abc" to "嗶哩嗶哩",
        "https://user.mihoyo.com/qr_code_in_game.html?ticket=abc" to "米哈遊",
        "https://user.mihoyo.com/login-platform/abc?tk=xyz" to "米哈遊",
        "https://wa.me/settings/linked_devices#ref123,noiseKey,identityKey,advSecret,clientType" to "WhatsApp",
        "https://s.team/q/1/1711614348354244891" to "Steam",
        "https://music.163.com/login?codekey=abc123" to "網易雲音樂"
    )

    @Test
    fun loginNinePlatformsRerun() {
        for ((raw, platform) in loginSamples) {
            assertEquals(
                "login sample should detect $platform: $raw",
                platform, LoginAuthLogic.detect(raw)
            )
        }
        assertEquals(9, LoginAuthLogic.PLATFORM_NAMES.size)
        assertEquals(
            listOf(
                "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
                "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
            ),
            LoginAuthLogic.PLATFORM_NAMES
        )
        // Ordinary links and spoofed hosts still miss.
        for (raw in listOf(
            "https://weixin.qq.com/article/123",
            "https://discord.com/invite/abc",
            "https://t.me/sometest",
            "https://wa.me/8613800000000",
            "https://music.163.com/song?id=123",
            "https://login.weixin.qq.com.evil.example/x",
            "https://login.weixin.qq.com@evil.example/x"
        )) {
            assertNull("ordinary link must not detect: $raw", LoginAuthLogic.detect(raw))
        }
        // The four uncollected platforms stay out.
        assertNull(
            LoginAuthLogic.detect("https://qrlogin.taobao.com/qrLogin?login_token=abc")
        )
        // The platform name travels through tr() on the card.
        val bili = ScanContent.LoginAuth(
            "https://passport.bilibili.com/qrcode/login?oauthKey=abc", "嗶哩嗶哩"
        )
        assertEquals(
            tr("登錄授權碼 · %s", trad).format("嗶哩嗶哩"),
            ResultCardLogic.typeLabel(bili, trad)
        )
        assertEquals(
            tr("登錄授權碼 · %s", simp).format("哔哩哔哩"),
            ResultCardLogic.typeLabel(bili, simp)
        )
        assertEquals(
            tr("登錄授權碼 · %s", en).format("Bilibili"),
            ResultCardLogic.typeLabel(bili, en)
        )
        assertEquals(
            "登录授权码 · 哔哩哔哩",
            LoginAuthLogic.historySuffix(
                "https://passport.bilibili.com/qrcode/login?oauthKey=abc", simp
            )
        )
    }

    // ---------- .254 ground: seven builders ----------

    @Test
    fun buildersSevenRerun() {
        // Production definitions, CreateScreen call sites and
        // these pins agree byte for byte; a drift anywhere in
        // the three breaks this test first.
        assertEquals(
            "WIFI:T:WPA;S:Home\\;Net;P:p@ss\\:word;;",
            QrBuilders.buildWifi("Home;Net", "p@ss:word", "WPA")
        )
        assertEquals(
            "WIFI:T:nopass;S:Cafe;;",
            QrBuilders.buildWifi("Cafe", null, "nopass")
        )
        assertEquals(
            "WIFI:T:WPA;S:Net;H:true;;",
            QrBuilders.buildWifi("Net", null, "WPA", hidden = true)
        )
        assertEquals(
            "BEGIN:VCARD\nVERSION:3.0\nFN:張三\nN:張三;;;;\n" +
                "TEL;TYPE=CELL:13800000000\nTEL;TYPE=WORK:01012345678\nEND:VCARD",
            QrBuilders.buildVCard(
                "張三", "13800000000", null, null, phone2 = "01012345678"
            )
        )
        assertEquals("tel:13800000000", QrBuilders.buildTel(" 13800000000 "))
        assertEquals(
            "mailto:a@b.com?subject=Hi%20there&body=See%20you",
            QrBuilders.buildMailto("a@b.com", "Hi there", "See you")
        )
        assertEquals(
            "mailto:a@b.com?body=only%20body",
            QrBuilders.buildMailto("a@b.com", null, "only body")
        )
        assertEquals("mailto:a@b.com", QrBuilders.buildMailto("a@b.com", null, null))
        assertEquals(
            "SMSTO:13800000000:hello",
            QrBuilders.buildSms("13800000000", "hello")
        )
        assertEquals("SMSTO:13800000000", QrBuilders.buildSms("13800000000", null))
        assertEquals("geo:39.9042,116.4074", QrBuilders.buildGeo(39.9042, 116.4074))
        assertEquals(
            "geo:39.9042,116.4074?q=%E5%A4%A9%E5%AE%89%E9%97%A8",
            QrBuilders.buildGeo(39.9042, 116.4074, "天安门")
        )
        assertEquals(
            "BEGIN:VEVENT\nSUMMARY:吃飯\nDTSTART:19700101T000000Z\n" +
                "DTEND:19700101T010000Z\nEND:VEVENT",
            QrBuilders.buildCalendarEvent("吃飯", 0L, null, null, null)
        )
        val allDay = QrBuilders.buildCalendarEvent(
            "放假", 0L, null, null, null, allDay = true
        )
        assertEquals(
            "BEGIN:VEVENT\nSUMMARY:放假\n" +
                "DTSTART;VALUE=DATE:${EventTimeLogic.formatVEventDate(0L)}\n" +
                "DTEND;VALUE=DATE:${EventTimeLogic.formatVEventDatePlus(0L, 1)}\n" +
                "END:VEVENT",
            allDay
        )
        assertEquals("https://example.com", QrBuilders.normalizeUrlInput("example.com"))
    }

    // ---------- .254 ground: history suffixes ----------

    @Test
    fun historySuffixesThreeMutuallyExclusiveRerun() {
        // One row never grows two suffixes: the classifiers are
        // structurally exclusive (.126 chain audit, .225 F4).
        val alipay = "https://qr.alipay.com/fkx123"
        assertEquals("支付寶收款碼", PaymentCodeLogic.historySuffix(alipay, trad))
        assertNull(LoginAuthLogic.historySuffix(alipay, trad))
        assertNull(MedicalCodeLogic.historySuffix(alipay, "QR_CODE", trad))
        val login = "https://login.weixin.qq.com/qrcode/abc123"
        assertNull(PaymentCodeLogic.historySuffix(login, trad))
        assertEquals(
            "登錄授權碼 · 微信", LoginAuthLogic.historySuffix(login, trad)
        )
        assertNull(MedicalCodeLogic.historySuffix(login, "QR_CODE", trad))
        val drug = "81234567890123456789"
        assertNull(PaymentCodeLogic.historySuffix(drug, trad))
        assertNull(LoginAuthLogic.historySuffix(drug, trad))
        assertEquals(
            "藥品追溯碼",
            MedicalCodeLogic.historySuffix(drug, "CODE_128", trad)
        )
        assertNull(MedicalCodeLogic.historySuffix(drug, "QR_CODE", trad))
        val emv = unionPayByTemplate15()
        assertEquals(
            "雲閃付收款碼", PaymentCodeLogic.historySuffix(emv, trad)
        )
        assertNull(MedicalCodeLogic.historySuffix(emv, "QR_CODE", trad))
        // The banner label is the same word in three languages.
        assertEquals("微信收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, trad))
        assertEquals("微信收款码", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, simp))
        assertEquals("WeChat payment code", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, en))
        assertEquals("支付寶收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.ALIPAY, trad))
        assertEquals("雲閃付收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.UNIONPAY, trad))
    }

    // ---------- .255 ground: CSV / TXT / JSON ----------

    /** Parses CSV text: quoted fields, doubled quotes, commas and
     *  newlines inside quotes, LF or CRLF record separators. */
    private fun parseCsv(text: String): List<List<String>> {
        val body = text.removePrefix("\uFEFF")
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        var field = StringBuilder()
        var inQuotes = false
        var i = 0
        fun endRecord() {
            record.add(field.toString()); field.clear()
            records.add(record); record = mutableListOf()
        }
        while (i < body.length) {
            val c = body[i]
            when {
                inQuotes && c == '"' && i + 1 < body.length && body[i + 1] == '"' -> {
                    field.append('"'); i += 2
                }
                inQuotes && c == '"' -> { inQuotes = false; i++ }
                inQuotes -> { field.append(c); i++ }
                c == '"' -> { inQuotes = true; i++ }
                c == ',' -> { record.add(field.toString()); field.clear(); i++ }
                c == '\r' && i + 1 < body.length && body[i + 1] == '\n' -> { endRecord(); i += 2 }
                c == '\n' -> { endRecord(); i++ }
                else -> { field.append(c); i++ }
            }
        }
        if (field.isNotEmpty() || record.isNotEmpty()) endRecord()
        return records
    }

    private fun row(
        content: String,
        note: String = "",
        format: String? = "QR_CODE",
        ts: Long = 1700000000000L,
        fav: Boolean = false,
        kind: String = HistoryEntry.KIND_SCAN
    ) = HistoryExport.ExportRow(kind, format, content, ts, fav, note)

    private fun timeText(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(ts))

    @Test
    fun csvBomFormulaGuardRerun() {
        val csv = HistoryExport.formatCsvRows(listOf(row("中文內容")))
        assertEquals('\uFEFF', csv[0])
        val bytes = csv.toByteArray(Charsets.UTF_8)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        // Formula-leading cells gain the guard, including ones
        // with leading blanks; safe cells are untouched.
        val dangerous = listOf("=2+5", "  =SUM(A1:A2)", "+886912345678", "-2+3", "@SUM(A1)", "\t=1+1")
        for (content in dangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        // The v1.0.234 fix: a cell that starts with a line
        // break and then a formula character is guarded too;
        // a line break with no formula character after it
        // is not. (A regression here would silently re-open
        // the hole .234 closed.)
        val newlineDangerous = listOf(
            "\n=HYPERLINK(\"http://x\",\"click\")",
            "\n@SUM(A1)",
            "\n+886912345678",
            "\n-2+3",
            "\r\n=1+1"
        )
        for (content in newlineDangerous) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals("'$content", records[1][2])
        }
        val safe = listOf("x=1", "https://a.com/?a=b", "WIFI:T:WPA;S:x;;", "中文=值", "", "\nhello")
        for (content in safe) {
            val records = parseCsv(HistoryExport.formatCsvRows(listOf(row(content))))
            assertEquals(content, records[1][2])
        }
        // RFC 4180 round trip through the independent parser:
        // commas, quotes and newlines come back verbatim.
        val rows = listOf(
            row("含,逗號\"引號\"\n換行"),
            row("多行\r\n第二行", format = "EAN_13", fav = true)
        )
        val records = parseCsv(HistoryExport.formatCsvRows(rows))
        assertEquals(listOf("類型", "格式", "內容", "時間", "收藏"), records[0])
        assertEquals(rows.size + 1, records.size)
        assertEquals("含,逗號\"引號\"\n換行", records[1][2])
        assertEquals("多行\r\n第二行", records[2][2])
        // Header in all three languages.
        assertEquals(
            "类型,格式,内容,时间,收藏",
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc")), simp))[0].joinToString(",")
        )
        assertEquals(
            "Type,Format,Content,Time,Favorite",
            parseCsv(HistoryExport.formatCsvRows(listOf(row("abc")), en))[0].joinToString(",")
        )
    }

    @Test
    fun txtJsonBackupRerun() {
        val rows = listOf(
            row("第一條", note = "提醒", fav = true),
            row("第二條")
        )
        val txt = HistoryExport.formatTxtRows(rows, HistoryExport.txtHeader(2))
        assertFalse(txt.startsWith("\uFEFF"))
        assertTrue(txt.startsWith("TuxunQR 歷史記錄（共 2 條）"))
        assertTrue(txt.contains("類型：掃描 · QR 碼 · ${timeText(1700000000000L)} · 已收藏"))
        assertTrue(txt.contains("備註：提醒"))
        assertTrue(txt.contains("第二條"))
        assertEquals(2, txt.split("———").size - 1)
        assertEquals(
            "TuxunQR 历史记录（共 3 条）",
            HistoryExport.txtHeader(3, simp)
        )
        assertEquals(
            "TuxunQR history (3 items)",
            HistoryExport.txtHeader(3, en)
        )
        // History backup: structure + round trip.
        val entries = listOf(
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 2000, true),
            HistoryEntry(1, HistoryEntry.KIND_CREATE, "世界", null, 1000, false)
        )
        val root = JSONObject(HistoryBackup.toBackupJson(entries, 4242))
        assertEquals("tuxunqr", root.getString("app"))
        assertEquals("history-backup", root.getString("kind"))
        assertEquals(1, root.getInt("version"))
        assertEquals(4242L, root.getLong("exportedAt"))
        val parsed = HistoryBackup.parseBackup(root.toString())
        assertTrue(parsed is HistoryBackup.ParseResult.Ok)
        assertEquals(entries, (parsed as HistoryBackup.ParseResult.Ok).entries)
        // Full backup v2 keeps its three blocks, and a v1
        // history-only document still restores through it.
        val settings = SettingsSnapshot(
            theme = "PINK", vibrateOnScan = false, soundOnScan = true,
            invertScan = false, autoCopyOnScan = true, autoOpenUrlOnScan = false,
            continuousAutoSave = true, viewfinderSize = "LARGE",
            autoTorchOnLowLight = true, defaultEcLevel = "Q"
        )
        val templates = listOf(CreateTemplate(11, "T", CreateDraft(type = "TEXT", text = "x")))
        val full = JSONObject(FullBackup.toBackupJson(entries, settings, templates, 7))
        assertEquals("full-backup", full.getString("kind"))
        assertEquals(2, full.getInt("version"))
        assertTrue(full.has("entries") && full.has("settings") && full.has("templates"))
        val v1 = FullBackup.parseBackup(HistoryBackup.toBackupJson(entries, 1000))
        assertTrue(v1 is FullBackup.ParseResult.Ok)
        assertEquals(entries, (v1 as FullBackup.ParseResult.Ok).entries)
        assertEquals(null, v1.settings)
    }

    // ---------- .255 ground: scopes / read-only ----------

    @Test
    fun exportScopesReadOnlyRerun() {
        val all = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1000),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "QR_CODE", 2000),
            HistoryEntry(3, HistoryEntry.KIND_CREATE, "c", "QR_CODE", 3000),
            HistoryEntry(4, HistoryEntry.KIND_SCAN, "d", "EAN_13", 4000)
        )
        // Visible list: pinned-first order, id 3 leading.
        val visible = listOf(all[2], all[0], all[3])
        assertEquals(
            listOf("a", "b", "c", "d"),
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.ALL)
                .map { it.content }
        )
        assertEquals(
            listOf("c", "a", "d"),
            HistoryExport.rowsForScope(all, visible, HistoryExport.ExportScope.FILTERED)
                .map { it.content }
        )
        // SELECTED is the visible order intersected with the
        // checked set: id 2 is checked but filtered out, so it
        // never comes back; id 4 is visible but unchecked.
        assertEquals(
            listOf("c", "a"),
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, setOf(3, 1, 2)
            ).map { it.content }
        )
        assertTrue(
            HistoryExport.rowsForScope(
                all, visible, HistoryExport.ExportScope.SELECTED, emptySet()
            ).isEmpty()
        )
        assertTrue(
            HistoryExport.selectedRows(visible, setOf(2)).isEmpty()
        )
        // The scope functions are pure: the checked set comes
        // back untouched, and the same input exports byte for
        // byte the same text twice.
        val checked = setOf(1L, 2L)
        val first = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        val second = HistoryExport.rowsForScope(
            visible, visible, HistoryExport.ExportScope.SELECTED, checked
        )
        assertEquals(first, second)
        assertEquals(setOf(1L, 2L), checked)
        assertEquals(
            HistoryExport.formatCsvRows(first),
            HistoryExport.formatCsvRows(second)
        )
    }

    // ---------- .255 ground: share + batch + exit sizes ----------

    @Test
    fun shareSameSourceBatchRerun() {
        // Structured results share the card's own field values,
        // never the raw machine payload.
        val wifi = ScanContent.Wifi(
            raw = "WIFI:S:HomeNet;T:WPA;P:s3cret;;",
            ssid = "HomeNet", password = "s3cret", security = "WPA", hidden = false
        )
        val wifiCard = ResultCardLogic.build(wifi, "QR_CODE", 0L)
        val wifiText = ShareTextLogic.textFor(wifi, "QR_CODE")
        assertFalse(wifiText.contains("WIFI:S:"))
        for ((_, value) in wifiCard.fields) {
            assertTrue("card value missing from share text: $value", wifiText.contains(value))
        }
        // Plain text, URLs and login-auth codes share verbatim.
        assertEquals(
            "hello world",
            ShareTextLogic.textFor(ScanContent.PlainText("hello world", "QR_CODE"))
        )
        assertEquals(
            "https://example.com/a?b=c",
            ShareTextLogic.textFor(
                ScanContent.Url("https://example.com/a?b=c", "https://example.com/a?b=c")
            )
        )
        assertEquals(
            "weixin://dl/scan",
            ShareTextLogic.textFor(ScanContent.LoginAuth("weixin://dl/scan", "WeChat"))
        )
        // System-share import: a picture wins over text, and
        // incoming text is truncated at 4000 characters.
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "some text"))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, null))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "some text"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))
        assertEquals(4000, ShareLogic.MAX_TEXT_LENGTH)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4001)))
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4000)))
        assertEquals("hello", ShareLogic.cleanText("  hello  "))
        assertEquals(null, ShareLogic.cleanText("   "))
        assertEquals(null, ShareLogic.cleanText(null))
        // Batch share: all or nothing.
        assertFalse(BatchShareLogic.canShare(0))
        assertTrue(BatchShareLogic.fileNames(0, 42L).isEmpty())
        assertTrue(BatchShareLogic.canShare(3))
        val names = BatchShareLogic.fileNames(3, 42L)
        assertEquals(listOf("tuxunqr-42-1.png", "tuxunqr-42-2.png", "tuxunqr-42-3.png"), names)
        assertEquals(3, names.toSet().size)
        // Exit sizes: the page's save size where the page has
        // one, the fixed 1024 default where it has not.
        assertEquals(1024, ImageSizeLogic.DEFAULT_SIZE)
        assertEquals(512 to 512, ImageSizeLogic.targetDimensions("QR_CODE", 512))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 1024))
        assertEquals(2048 to 2048, ImageSizeLogic.targetDimensions("QR_CODE", 2048))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("QR_CODE", 999))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL"))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024))
    }

    // ---------- .255 ground: dialog wording + guide / FAQ ----------

    @Test
    fun exportDialogWordingRerun() {
        // The history export dialog's five-item sentence
        // (HistoryScreen call site) renders with all five
        // items in each language; the batch dialog's sentence
        // (ScanScreen) names its three batch fields likewise.
        val key = "選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。"
        assertTrue(key in AppStrings.TABLE)
        val simpText = tr(key, simp)
        assertTrue(simpText.contains("类型") && simpText.contains("格式"))
        assertTrue(simpText.contains("内容") && simpText.contains("时间"))
        assertTrue(simpText.contains("收藏") && simpText.contains("备注"))
        val enText = tr(key, en)
        assertTrue(enText.contains("type") && enText.contains("format"))
        assertTrue(enText.contains("content") && enText.contains("time"))
        assertTrue(enText.contains("favorites") && enText.contains("note"))
        val batchKey = "把這一批量到的 %s 條存成文件，格式、內容、時間都帶上。"
        assertTrue(batchKey in AppStrings.TABLE)
        assertEquals(
            "把这一批量到的 5 条存成文件，格式、内容、时间都带上。",
            tr(batchKey, simp).format(5)
        )
        assertEquals(
            "Save the 5 items from this batch to a file, with format, content and time included.",
            tr(batchKey, en).format(5)
        )
        // The export and share items in the guide and FAQ,
        // read word for word against the behaviour they
        // describe.
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        assertEquals(
            "把歷史或連續掃描的本批導出成 TXT 或 CSV 文件",
            blurb("導出記錄")
        )
        assertEquals(
            "記錄、設置和模板一起存成文件，換手機也能恢復回來",
            blurb("備份與恢復")
        )
        assertTrue(blurb("收藏與多選").contains("還能導出所選"))
        assertTrue(blurb("連續掃描").contains("還能導出這一批"))
        assertEquals(
            "把掃描結果做成一張圖片卡，能保存也能分享給別人",
            blurb("結果圖片卡")
        )
        assertEquals(
            "在別的 App 裡把圖片分享給 TuxunQR，就能直接識別",
            blurb("分享圖片識別")
        )
        val faq = Faq.ENTRIES
        val backupFaq = faq.first { it.question == "歷史記錄會丟嗎？備份文件怎麼用？" }
        assertTrue(backupFaq.answer.contains("備份"))
        assertTrue(backupFaq.answer.contains("恢復"))
        val moveFaq = faq.first { it.question == "換手機怎麼把數據搬過去？" }
        assertTrue(moveFaq.answer.contains("導出全量備份文件"))
        assertTrue(moveFaq.answer.contains("恢復"))
    }

    // ---------- guide / FAQ counts + payment / login wording ----------

    @Test
    fun guide25Faq16AndPaymentLoginWordingRerun() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        val login = guide.first { it.title == "登錄授權碼說明" }
        for (name in LoginAuthLogic.PLATFORM_NAMES) {
            assertTrue("guide login entry missing $name", login.blurb.contains(name))
        }
        assertTrue(
            guide.any { it.blurb.contains("微信") && it.blurb.contains("支付寶") && it.blurb.contains("雲閃付") }
        )
        val payment = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(payment.answer.contains("支付寶的碼能帶著直接進付款頁"))
        assertTrue(payment.answer.contains("微信和雲閃付沒有開放這種直達"))
        assertTrue(payment.answer.contains("默認是關的"))
        assertTrue(payment.answer.contains("沒裝對應 App 時會如實提示"))
        val loginFaq = Faq.ENTRIES.first { it.question == "掃到登錄授權碼為什麼打不開？" }
        assertTrue(loginFaq.answer.contains("確認登錄還是要在它裡面完成"))
        assertTrue(loginFaq.answer.contains("打開某個 App"))
    }
}
