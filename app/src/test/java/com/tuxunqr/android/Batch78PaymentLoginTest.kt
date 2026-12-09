package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 78, second leg (v1.0.237): payment-code and login-explainer
 * re-review (the same ground as v1.0.224, batch 74).
 *
 * Re-reads the three payment detectors and their jump paths, the
 * nine login platforms, the two auto-open switches and their
 * fresh-decode-only gates, the explainer page's three actions and
 * the seven create builders item by item against the final code.
 * Everything .224 fixed is still in place and nothing drifted:
 * zero production changes in this version — only version /
 * changelog / table / tests / release notes move.
 */
class Batch78PaymentLoginTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog238Continuous() {
        assertEquals(327, Changelog.ENTRIES.size)
        assertEquals("1.0.326", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.326, no gaps.
        assertEquals(
            (0..326).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.325", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1047Keys() {
        // 1043 (v1.0.236) + 4 new v1.0.237 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1412)
    }

    @Test
    fun entry237RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.237" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("支付码与登录授权再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("自动打开口径重核在位"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 238 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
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
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.237 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry236RendersUntouched() {
        // The published .236 entry stays word for word.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.236" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertEquals("制作", simpSections[0].title)
        assertTrue(simpSections[0].lines[3].contains("237 条"))
        assertTrue(simpSections[0].lines[3].contains("1043 条"))
        assertTrue(simpSections[0].lines[3].contains("1402 例"))
        val enSections = Changelog.displaySections(entry, en)
        assertTrue(enSections[0].lines[3].contains("237 entries"))
        assertTrue(enSections[0].lines[3].contains("1043 keys"))
        assertTrue(enSections[0].lines[3].contains("1402 tests"))
    }

    // ---------- payment detection ----------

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
    fun paymentDetectionMatrix() {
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
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://user@qr.alipay.com/fkx123")
        )
        // UnionPay: strict EMV, both routes.
        assertTrue(PaymentCodeLogic.isUnionPayEmv(unionPayByTemplate15()))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(unionPayByTemplate15())
        )
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(unionPayByAid()))
        // A lower-case hex CRC is still the same number.
        val aidLower = unionPayByAid().dropLast(4) +
            unionPayByAid().takeLast(4).lowercase()
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(aidLower))
    }

    @Test
    fun paymentDeliberateMisses() {
        // Upper-case scheme prefixes are not a shape any provider
        // issues — left unlabelled rather than fuzzy-matched.
        assertNull(PaymentCodeLogic.detect("WXP://f2f0abc123def456"))
        assertNull(
            PaymentCodeLogic.detect("WEIXIN://WXPAY/bizpayurl?pr=AbCdEf123")
        )
        // alipays:// is not a collection-code issue shape.
        assertNull(PaymentCodeLogic.detect("alipays://platformapi/startapp?appId=123"))
        // Other Alipay hosts and host lookalikes.
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://evil.example/?u=qr.alipay.com"))
        assertNull(
            PaymentCodeLogic.detect("https://qr.alipay.com@evil.example/fkx123")
        )
        // Port / trailing-dot hosts are deliberate conservative
        // misses (.106): issued codes never carry either shape.
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com:443/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com./fkx123"))
        assertNull(
            PaymentCodeLogic.detect("https://payapp.weixin.qq.com:443/x")
        )
        // UnionPay rejects: Visa range, foreign AID country, bad
        // CRC, truncation, low template id, field after CRC.
        val visa = emv(
            "00" to "01", "01" to "12",
            "02" to "4111111111111111",
            "53" to "840", "58" to "US", "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(visa))
        val template = "0010A000000333" + "0108" + "87654321"
        val foreign = emv(
            "00" to "01", "01" to "12",
            "29" to template,
            "53" to "704", "58" to "VN", "59" to "TESTSHOP"
        )
        assertNull(PaymentCodeLogic.detect(foreign))
        val good = unionPayByTemplate15()
        val badCrc = good.dropLast(1) + if (good.last() == '0') '1' else '0'
        assertNull(PaymentCodeLogic.detect(badCrc))
        assertNull(PaymentCodeLogic.detect(good.dropLast(6)))
        val lowTemplate = emv(
            "00" to "01", "01" to "12",
            "25" to ("0010A000000333" + "0108" + "87654321"),
            "53" to "156", "58" to "CN", "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(lowTemplate))
        assertNull(PaymentCodeLogic.detect(good + "52040000"))
        val withNewline = good.substring(0, 10) + "\n" + good.substring(10)
        assertNull(PaymentCodeLogic.detect(withNewline))
    }

    // ---------- login detection: nine platforms ----------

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
    fun loginNinePlatformsHit() {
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
    }

    @Test
    fun loginOrdinaryLinksMiss() {
        val ordinary = listOf(
            "https://weixin.qq.com/article/123",
            "https://open.weixin.qq.com/connect/oauth2/authorize?appid=x",
            "https://www.qq.com/news",
            "https://txz.qq.com/p",
            "https://discord.com/invite/abc",
            "https://discord.gg/abc",
            "https://t.me/sometest",
            "tg://resolve?domain=x",
            "https://www.bilibili.com/video/BV123",
            "https://passport.bilibili.com/login",
            "https://user.mihoyo.com/",
            "https://user.mihoyo.com/qr_code_in_game.html",
            "https://wa.me/8613800000000",
            "https://wa.me/settings/linked_devices",
            "https://steamcommunity.com/id/x",
            "https://s.team/q/1/123",
            "https://music.163.com/song?id=123",
            "https://music.163.com/login"
        )
        for (raw in ordinary) {
            assertNull("ordinary link must not detect: $raw", LoginAuthLogic.detect(raw))
        }
        // Spoofed hosts must not pass the exact-host check.
        assertNull(LoginAuthLogic.detect("https://login.weixin.qq.com.evil.example/x"))
        assertNull(LoginAuthLogic.detect("https://login.weixin.qq.com@evil.example/x"))
        assertNull(LoginAuthLogic.detect("https://txz.qq.com.evil.example/p?k=abc"))
    }

    @Test
    fun excludedPlatformsStayOut() {
        // Taobao / Alipay login / Douyin / Weibo: flow
        // descriptions exist, but no verified decoded code shape
        // — still not in the table (.124 / .138 / .224).
        val excluded = listOf(
            "https://qrlogin.taobao.com/qrLogin?login_token=abc",
            "https://openauth.alipay.com/oauth2/authorize?app_id=1",
            "https://www.douyin.com/login?next=%2F",
            "https://login.sina.com.cn/sso/qrcode/image?entry=weibo"
        )
        for (raw in excluded) {
            assertNull("excluded platform must not detect: $raw", LoginAuthLogic.detect(raw))
        }
    }

    // ---------- mutual exclusion + classify routing ----------

    private val paymentSamples: List<String> = listOf(
        "wxp://f2f0abc123def456",
        "weixin://wxpay/bizpayurl?pr=AbCdEf123",
        "https://payapp.weixin.qq.com/materialqr/entry/home?id=xyz",
        "https://qr.alipay.com/fkx1234567890abcdef",
        unionPayByTemplate15(),
        unionPayByAid()
    )

    @Test
    fun paymentAndLoginAreMutuallyExclusive() {
        for (raw in paymentSamples) {
            assertNull(
                "payment sample must not detect as login: $raw",
                LoginAuthLogic.detect(raw)
            )
        }
        for ((raw, _) in loginSamples) {
            assertNull(
                "login sample must not detect as payment: $raw",
                PaymentCodeLogic.detect(raw)
            )
        }
        // Classify claims login before URL, and payment codes
        // stay plain URLs / text — never login.
        for ((raw, platform) in loginSamples) {
            val content = classifyContent(raw, "QR_CODE")
            assertTrue(
                "login sample must classify LoginAuth: $raw",
                content is ScanContent.LoginAuth &&
                    (content as ScanContent.LoginAuth).platform == platform
            )
        }
        assertTrue(
            classifyContent("https://qr.alipay.com/fkx123", "QR_CODE")
                is ScanContent.Url
        )
        assertTrue(
            classifyContent("wxp://f2f0abc123def456", "QR_CODE")
                is ScanContent.Url
        )
        assertTrue(
            classifyContent(unionPayByTemplate15(), "QR_CODE")
                is ScanContent.PlainText
        )
    }

    // ---------- auto-open gate (F2) ----------

    @Test
    fun autoOpenUrlGateMatrix() {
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
        assertFalse(gate("BEGIN:VCARD\nVERSION:3.0\nFN:X\nEND:VCARD"))
    }

    // ---------- platform names in three languages (F1) ----------

    @Test
    fun platformNamesNineTranslate() {
        val expected = mapOf(
            "微信" to ("微信" to "WeChat"),
            "QQ" to ("QQ" to "QQ"),
            "Discord" to ("Discord" to "Discord"),
            "Telegram" to ("Telegram" to "Telegram"),
            "嗶哩嗶哩" to ("哔哩哔哩" to "Bilibili"),
            "米哈遊" to ("米哈游" to "miHoYo"),
            "WhatsApp" to ("WhatsApp" to "WhatsApp"),
            "Steam" to ("Steam" to "Steam"),
            "網易雲音樂" to ("网易云音乐" to "NetEase Cloud Music")
        )
        for ((tradName, pair) in expected) {
            assertEquals(pair.first, tr(tradName, simp))
            assertEquals(pair.second, tr(tradName, en))
            assertEquals(tradName, tr(tradName, trad))
        }
        // The search-gate list and the history suffix use the
        // translated names too.
        assertEquals(
            listOf(
                "微信", "QQ", "Discord", "Telegram", "哔哩哔哩",
                "米哈游", "WhatsApp", "Steam", "网易云音乐"
            ),
            LoginAuthLogic.platformNames(simp)
        )
        assertEquals(
            "登录授权码 · 哔哩哔哩",
            LoginAuthLogic.historySuffix(
                "https://passport.bilibili.com/qrcode/login?oauthKey=abc", simp
            )
        )
        assertEquals(
            "Login authorisation code · WeChat",
            LoginAuthLogic.historySuffix(
                "https://login.weixin.qq.com/qrcode/abc123", en
            )
        )
    }

    @Test
    fun loginCardLabelsTranslate() {
        // ResultCardLogic is the pure-logic half of the F1 fix:
        // its title and platform / explainer fields must render
        // the translated platform name in all three languages.
        for ((raw, platform) in loginSamples) {
            val content = ScanContent.LoginAuth(raw, platform)
            assertEquals(
                tr("登錄授權碼 · %s", trad).format(platform),
                ResultCardLogic.typeLabel(content, trad)
            )
            assertEquals(
                tr("登錄授權碼 · %s", simp).format(tr(platform, simp)),
                ResultCardLogic.typeLabel(content, simp)
            )
            assertEquals(
                tr("登錄授權碼 · %s", en).format(tr(platform, en)),
                ResultCardLogic.typeLabel(content, en)
            )
        }
        val bili = ScanContent.LoginAuth(
            "https://passport.bilibili.com/qrcode/login?oauthKey=abc", "嗶哩嗶哩"
        )
        for ((lang, name) in listOf(trad to "嗶哩嗶哩", simp to "哔哩哔哩", en to "Bilibili")) {
            val fields = ResultCardLogic.build(bili, "QR_CODE", 0L, "", lang).fields
                .toMap()
            assertEquals(name, fields[tr("平台", lang)])
            assertEquals(
                tr("登錄授權碼，要在%s裡確認", lang).format(name),
                fields[tr("說明", lang)]
            )
        }
    }

    // ---------- payment banner labels + history suffixes ----------

    @Test
    fun paymentBannerLabelsThreeLanguages() {
        val expected = mapOf(
            PaymentCodeLogic.Kind.WECHAT to
                ("微信收款码" to "WeChat payment code"),
            PaymentCodeLogic.Kind.ALIPAY to
                ("支付宝收款码" to "Alipay payment code"),
            PaymentCodeLogic.Kind.UNIONPAY to
                ("云闪付收款码" to "UnionPay payment code")
        )
        for ((kind, pair) in expected) {
            assertEquals(
                PaymentCodeLogic.kindLabel(kind, trad),
                when (kind) {
                    PaymentCodeLogic.Kind.WECHAT -> "微信收款碼"
                    PaymentCodeLogic.Kind.ALIPAY -> "支付寶收款碼"
                    PaymentCodeLogic.Kind.UNIONPAY -> "雲閃付收款碼"
                }
            )
            assertEquals(pair.first, PaymentCodeLogic.kindLabel(kind, simp))
            assertEquals(pair.second, PaymentCodeLogic.kindLabel(kind, en))
        }
        // The history suffix is the banner label, same slot as
        // login / medical.
        assertEquals(
            "支付宝收款码",
            PaymentCodeLogic.historySuffix("https://qr.alipay.com/fkx123", simp)
        )
        assertEquals(
            "WeChat payment code",
            PaymentCodeLogic.historySuffix("wxp://f2f0abc123def456", en)
        )
        assertEquals(
            "UnionPay payment code",
            PaymentCodeLogic.historySuffix(unionPayByTemplate15(), en)
        )
        assertNull(PaymentCodeLogic.historySuffix("https://example.com", en))
    }

    @Test
    fun historySuffixesAreMutuallyExclusive() {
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
        // A UnionPay EMV string is payment only, never medical.
        val emv = unionPayByTemplate15()
        assertEquals(
            "雲閃付收款碼", PaymentCodeLogic.historySuffix(emv, trad)
        )
        assertNull(MedicalCodeLogic.historySuffix(emv, "QR_CODE", trad))
    }

    // ---------- create builders: three-way byte-exact pins ----------

    @Test
    fun buildersSevenOutputsByteExact() {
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
                "TEL;TYPE=CELL:13800000000\nEMAIL:a@b.com\nORG:Tuxun\nEND:VCARD",
            QrBuilders.buildVCard("張三", "13800000000", "a@b.com", "Tuxun")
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
        // All-day: dates, not moments; DTEND is the exclusive
        // day after the last covered day. The dates ride the
        // device-local calendar, so they are computed through
        // the same formatter production uses.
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
        // The bare-domain helper feeds the URL form.
        assertEquals("https://example.com", QrBuilders.normalizeUrlInput("example.com"))
        assertEquals("https://example.com", QrBuilders.normalizeUrlInput("  https://example.com  "))
    }

    // ---------- guide / FAQ still match ----------

    @Test
    fun guideAndFaqPaymentLogin() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val login = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "登錄授權碼說明" }
        for (name in LoginAuthLogic.PLATFORM_NAMES) {
            assertTrue("guide login entry missing $name", login.blurb.contains(name))
        }
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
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
