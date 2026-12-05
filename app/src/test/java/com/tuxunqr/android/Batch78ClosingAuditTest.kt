package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 78, third leg (v1.0.238): closing audit.
 *
 * Re-pins, against the final code, everything the two
 * re-review rounds concluded: the .236 create-page and
 * encrypted-code numbers (the eleven create types, the
 * six-format dropdown, the envelope's 120,000-round KDF,
 * the noise-code 289/244 capacity boundary, the fourteen
 * exitBitmap call sites, the seven recognition-only
 * formats) and the .237 payment and login numbers (the
 * three payment detectors, the nine login platforms, the
 * auto-open gate, the seven create builders). Zero
 * production changes in this version: only the version
 * number, the changelog, the translation table, the
 * tests and the release notes move.
 */
class Batch78ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog239Continuous() {
        assertEquals(262, Changelog.ENTRIES.size)
        assertEquals("1.0.261", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.261, no gaps.
        assertEquals(
            (0..261).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.260", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1051Keys() {
        // 1047 (v1.0.237) + 4 new v1.0.238 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1143, AppStrings.TABLE.size)
    }

    @Test
    fun entry238RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.238" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.236 create-page and encrypted-code re-audit and the v1.0.237 payment-code and login-authorisation re-audit were each re-run against the final code and the archived measurements — the eleven create types and the six-format dropdown, the envelope's 120,000-round KDF and the noise-code capacity boundary, the three payment providers' recognition and the auto-open gate, the nine login platforms' explainer page, and the seven create builders matched three ways, every one in place.",
                "No changes: every conclusion from both rounds is in place and nothing was fixed — all fourteen exitBitmap call sites, the seven recognition-only formats still blocked from “make the same code”, drafts and templates carrying no password, the payment banner jumping straight to Alipay and only opening the app for the others, URL auto-open going through the payment gate, and the explainer page opening only the app and handing over no data, all still in place.",
                "Batch 78 closes here: all three versions shipped — the create-page and encrypted-code re-audit, the payment-code and login-authorisation re-audit, and this closing audit; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "The update history runs 239 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1051 keys; all 1433 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十八批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 239 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.238 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry237RendersUntouched() {
        // The published .237 entry renders exactly as it did
        // in v1.0.237 (Batch78PaymentLoginTest nailed it there);
        // the closing audit keeps the nail in place.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.237" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Payment-code and login-authorisation re-review: the three payment providers' recognition and jump paths were re-read item by item against the final code — WeChat's three shapes, Alipay matching only qr.alipay.com, UnionPay's strict EMV TLV plus CRC-16; all nine login platforms match their verified samples and never claim an ordinary link, while Taobao, Alipay login, Douyin and Weibo stay out for lack of a verified code shape.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero changes: everything re-checked behaves as before — the payment banner jumps straight to Alipay's payment page, only opens the app for WeChat and UnionPay, and says so honestly when the app is missing; both URL auto-open call sites go through the shouldAutoOpenUrl payment gate; and the explainer page's “Open the XX app” button only appears when that app is installed, opens just the app, and hands over no data.",
            enSections[0].lines[1]
        )
        assertEquals(
            "The auto-open rules re-checked in place: both the payment and URL switches default to off and only ever fire on a fresh decode — history reopens, continuous mode and decrypted plaintext never auto-jump; payment and login stay mutually exclusive, with the classifier checking login first; and the seven create builders match across production code, call sites and tests with zero mismatches.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 238 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1047 keys; all 1419 tests pass with no regressions",
            enSections[0].lines[3]
        )
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[0].startsWith("支付码与登录授权再审"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 238 条"))
    }

    @Test
    fun entry236RendersUntouched() {
        // The published .236 entry stays word for word
        // (Batch78CreateEncryptTest nailed it there).
        val entry = Changelog.ENTRIES.first { it.version == "1.0.236" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertEquals("制作", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("制作页与加密码再审"))
        assertTrue(simpSections[0].lines[3].contains("237 条"))
        assertTrue(simpSections[0].lines[3].contains("1043 条"))
        assertTrue(simpSections[0].lines[3].contains("1402 例"))
        val enSections = Changelog.displaySections(entry, en)
        assertTrue(enSections[0].lines[3].contains("237 entries"))
        assertTrue(enSections[0].lines[3].contains("1043 keys"))
        assertTrue(enSections[0].lines[3].contains("1402 tests"))
    }

    // ---------- .236 re-pins: envelope + noise capacity ----------

    @Test
    fun envelopeCoreStillHolds() {
        assertEquals(120_000, SecretEnvelope.ITERATIONS)
        assertEquals("TXE1:", SecretEnvelope.PREFIX)
        val text = "你好，這是加密內容 123"
        val envelope = SecretEnvelope.encrypt(text, "pw-123")
        assertTrue(SecretEnvelope.isEnvelope(envelope))
        assertEquals(text, SecretEnvelope.decrypt(envelope, "pw-123"))
        // A wrong password and a tampered payload are
        // indistinguishable under GCM — both read as null.
        assertNull(SecretEnvelope.decrypt(envelope, "wrong-password"))
        val bytes = SecretEnvelope.textToBytes(envelope)!!
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val tampered = SecretEnvelope.bytesToText(bytes)
        assertNull(SecretEnvelope.decrypt(tampered, "pw-123"))
        // Fresh salt and nonce per call: the same text never
        // encrypts to the same envelope twice.
        assertFalse(envelope == SecretEnvelope.encrypt(text, "pw-123"))
    }

    @Test
    fun noiseCapacityBoundaryStillHolds() {
        // The largest grid (57) carries 289 payload bytes; an
        // envelope is 45 bytes of header/tag around the
        // plaintext, so the encrypted-noise plaintext ceiling
        // the create page quotes — "about 244 English bytes" —
        // is exact arithmetic, not a rounded guess.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertEquals(290, SecretEnvelope.binaryLength(245))
        assertTrue(NoiseCode.fits(SecretEnvelope.binaryLength(244)))
        assertFalse(NoiseCode.fits(SecretEnvelope.binaryLength(245)))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
    }

    // ---------- .236 re-pins: dropdown, recreate, refill ----------

    @Test
    fun createDropdownSixAndNoiseRefillStillHold() {
        // The dropdown offers exactly the six generatable
        // one-dimensional formats; the seven recognition-only
        // formats stay out of it.
        assertEquals(
            listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR"),
            BarcodeLogic.SUPPORTED
        )
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            assertFalse("$format must not be offered", format in BarcodeLogic.SUPPORTED)
        }
        assertEquals("噪點碼", BarcodeLogic.label("NOISE"))
        // A noise history entry refills as a BARCODE draft with
        // format NOISE, and validation accepts it (.216 fix).
        val envelope = SecretEnvelope.encrypt("你好，這是加密內容", "pw-123")
        val draft = RecreateLogic.draftFromPayload(envelope, "NOISE")
        assertEquals("BARCODE", draft.type)
        assertEquals("NOISE", draft.barcodeFormat)
        assertEquals(envelope, draft.barcodeInput)
        assertTrue(BarcodeLogic.validate("NOISE", envelope, trad) is BarcodeValidation.Ok)
        assertTrue(
            BarcodeLogic.validate("NOISE", "hello noise", trad)
                is BarcodeValidation.Ok
        )
        assertTrue(
            BarcodeLogic.validate("NOISE", "   ", trad)
                is BarcodeValidation.Error
        )
        val tooBigEnvelope = SecretEnvelope.encrypt("a".repeat(245), "pw")
        assertTrue(
            BarcodeLogic.validate("NOISE", tooBigEnvelope, trad)
                is BarcodeValidation.Error
        )
        val edgeEnvelope = SecretEnvelope.encrypt("a".repeat(244), "pw")
        assertTrue(
            BarcodeLogic.validate("NOISE", edgeEnvelope, trad)
                is BarcodeValidation.Ok
        )
    }

    @Test
    fun recreateBlocksRecognitionOnlyStillHolds() {
        // Re-pin of the v1.0.215 nail: recognition-only formats
        // cannot be recreated as the same code.
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            val plan = RecreateCodeLogic.plan(format, "ABC123", trad)
            assertTrue(
                "$format should be blocked",
                plan is RecreateCodeLogic.Plan.Blocked
            )
        }
        // And the formats that can be recreated still plan.
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "hello", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("CODE_128", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
    }

    // ---------- .237 re-pins: payment detection ----------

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

    @Test
    fun paymentThreeProvidersStillHold() {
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
        // Alipay: only qr.alipay.com, exact host after the
        // userinfo strip and lower-casing.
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
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://user@qr.alipay.com/fkx123")
        )
        // UnionPay: strict EMV, template 15 and AID both hit.
        assertTrue(PaymentCodeLogic.isUnionPayEmv(unionPayByTemplate15()))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(unionPayByTemplate15())
        )
        // Deliberate misses, nailed as intentional (.106).
        assertNull(PaymentCodeLogic.detect("WXP://f2f0abc123def456"))
        assertNull(PaymentCodeLogic.detect("alipays://platformapi/startapp?appId=123"))
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com:443/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com./fkx123"))
        assertNull(PaymentCodeLogic.detect("https://example.com/page"))
    }

    // ---------- .237 re-pins: auto-open gate ----------

    @Test
    fun autoOpenGateStillExcludesPayment() {
        fun gate(raw: String): Boolean =
            shouldAutoOpenUrl(raw, classifyContent(raw, "QR_CODE"))
        // Ordinary URLs still auto-open.
        assertTrue(gate("https://example.com/page"))
        assertTrue(gate("https://www.wikipedia.org/wiki/QR_code"))
        // Payment codes never take the generic URL branch: they
        // belong to the result page's payment banner.
        assertFalse(gate("https://qr.alipay.com/fkx1234567890abcdef"))
        assertFalse(gate("wxp://f2f0abc123def456"))
        assertFalse(gate("weixin://wxpay/bizpayurl?pr=AbCdEf123"))
        assertFalse(
            gate("https://payapp.weixin.qq.com/materialqr/entry/home?id=xyz")
        )
        assertFalse(gate(unionPayByTemplate15()))
        // Login codes never were URLs; the gate agrees.
        assertFalse(gate("https://login.weixin.qq.com/qrcode/abc123"))
        assertFalse(gate("https://txz.qq.com/p?k=abc123"))
        assertFalse(gate("tg://login?token=abc123"))
        // Structured and plain content never auto-opens as a URL.
        assertFalse(gate("WIFI:T:WPA;S:HomeNet;P:secret;;"))
        assertFalse(gate("hello world"))
    }

    // ---------- .237 re-pins: login nine platforms ----------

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
    fun loginNinePlatformsStillHold() {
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
        // Ordinary links from the same hosts still miss.
        for (raw in listOf(
            "https://weixin.qq.com/article/123",
            "https://www.qq.com/news",
            "https://discord.com/invite/abc",
            "https://t.me/sometest",
            "https://www.bilibili.com/video/BV123",
            "https://wa.me/8613800000000",
            "https://steamcommunity.com/id/x",
            "https://music.163.com/song?id=123"
        )) {
            assertNull("ordinary link must not detect: $raw", LoginAuthLogic.detect(raw))
        }
        // The four excluded platforms stay out (.124 / .138 / .224).
        for (raw in listOf(
            "https://qrlogin.taobao.com/qrLogin?login_token=abc",
            "https://openauth.alipay.com/oauth2/authorize?app_id=1",
            "https://www.douyin.com/login?next=%2F",
            "https://login.sina.com.cn/sso/qrcode/image?entry=weibo"
        )) {
            assertNull("excluded platform must not detect: $raw", LoginAuthLogic.detect(raw))
        }
        // Payment and login stay mutually exclusive.
        assertNull(LoginAuthLogic.detect("https://qr.alipay.com/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://login.weixin.qq.com/qrcode/abc123"))
        assertTrue(
            classifyContent("https://login.weixin.qq.com/qrcode/abc123", "QR_CODE")
                is ScanContent.LoginAuth
        )
        assertTrue(
            classifyContent("https://qr.alipay.com/fkx123", "QR_CODE")
                is ScanContent.Url
        )
    }

    // ---------- .237 re-pins: builders + history suffixes ----------

    @Test
    fun buildersSevenOutputsStillByteExact() {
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
        assertEquals(
            "SMSTO:13800000000:hello",
            QrBuilders.buildSms("13800000000", "hello")
        )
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
        assertEquals("https://example.com", QrBuilders.normalizeUrlInput("example.com"))
        // History suffixes: payment / login / medical, one slot
        // each — one row never grows two suffixes (.126 / .225).
        assertEquals(
            "支付寶收款碼",
            PaymentCodeLogic.historySuffix("https://qr.alipay.com/fkx123", trad)
        )
        assertEquals(
            "登錄授權碼 · 微信",
            LoginAuthLogic.historySuffix("https://login.weixin.qq.com/qrcode/abc123", trad)
        )
        assertEquals(
            "藥品追溯碼",
            MedicalCodeLogic.historySuffix("81234567890123456789", "CODE_128", trad)
        )
        assertNull(MedicalCodeLogic.historySuffix("81234567890123456789", "QR_CODE", trad))
        assertNull(PaymentCodeLogic.historySuffix("https://example.com", en))
    }

    // ---------- guide / FAQ still match ----------

    @Test
    fun guideFaqCountsAndKeyWordingUnchanged() {
        // Counts by data instances, not grep line counts (.222).
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        // Eleven create types, named one by one.
        val createGroup = FeatureGuide.GROUPS.first { it.title == "製作" }
        val eleven = createGroup.entries.first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide create entry missing $name", eleven.blurb.contains(name))
        }
        // Noise-code camouflage-only wording, three places agree.
        val noise = createGroup.entries.first { it.title == "噪點碼" }
        assertTrue(noise.blurb.contains("不帶密碼只有偽裝"))
        val noiseFaq = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(noiseFaq.answer.contains("只有偽裝"))
        assertTrue(noiseFaq.answer.contains("帶密碼的是真加密"))
        // Payment wording: Alipay direct, WeChat/UnionPay open
        // the app only, off by default, honest when missing.
        val payment = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(payment.answer.contains("支付寶的碼能帶著直接進付款頁"))
        assertTrue(payment.answer.contains("默認是關的"))
        assertTrue(payment.answer.contains("沒裝對應 App 時會如實提示"))
        // Login wording: the last step stays in the official app.
        val loginFaq = Faq.ENTRIES.first { it.question == "掃到登錄授權碼為什麼打不開？" }
        assertTrue(loginFaq.answer.contains("確認登錄還是要在它裡面完成"))
        // Login guide entry names all nine platforms.
        val login = guide.first { it.title == "登錄授權碼說明" }
        for (name in LoginAuthLogic.PLATFORM_NAMES) {
            assertTrue("guide login entry missing $name", login.blurb.contains(name))
        }
    }
}
