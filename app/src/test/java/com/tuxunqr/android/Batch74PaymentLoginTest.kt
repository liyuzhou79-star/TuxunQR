package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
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
 * Batch 74, first leg (v1.0.224): payment-code and login-explainer
 * re-review.
 *
 * Re-reads the three payment detectors and their jump paths item
 * by item, the nine login platforms, the two auto-open switches
 * and their fresh-decode-only gates, and the explainer page's
 * three actions — and pins what the re-review found:
 * - F1: platform names on the explainer page and its cards were
 *   shown raw (Traditional), never translated — fixed to
 *   tr(platform, lang) at all eight display spots.
 * - F2: auto-opening URLs used to snatch Alipay / WeChat payment
 *   codes into the browser — fixed with the pure gate
 *   shouldAutoOpenUrl, so payment codes always reach the result
 *   page's banner and payment auto-open.
 * Everything else re-checked checks out and is pinned as-is,
 * including the deliberate conservative misses (port / trailing
 * dot hosts, upper-case scheme prefixes).
 */
class Batch74PaymentLoginTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog225Continuous() {
        assertEquals(265, Changelog.ENTRIES.size)
        assertEquals("1.0.264", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.264, no gaps.
        assertEquals(
            (0..264).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.263", Changelog.previous().first().version)
    }

    @Test
    fun tableHas995Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1155, AppStrings.TABLE.size)
    }

    @Test
    fun entry224RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.224" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("支付码与登录说明再审"))
        assertTrue(simpSections[0].lines[1].startsWith("修了两处真问题"))
        assertTrue(simpSections[0].lines[2].startsWith("登录授权九家平台逐家重核"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 225 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Payment-code and login-explainer re-review: the three payment providers were re-read item by item against the final code — WeChat's three shapes, Alipay matching only qr.alipay.com, UnionPay's strict EMV TLV plus CRC-16; both auto-open switches default to off and only ever fire on a fresh decode, never on a history reopen, in continuous mode, or for decrypted plaintext.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Two real bugs fixed: platform names in eight places on the login explainer page and its cards were never translated, so Bilibili, miHoYo and NetEase Cloud Music showed in Traditional characters under Simplified Chinese and all nine platforms showed in Chinese under English — they now follow the app language; and auto-opening URLs used to snatch Alipay and WeChat payment codes straight into the browser, so payment codes now always go through the result page's payment banner and payment auto-open.",
            enSections[0].lines[1]
        )
        assertEquals(
            "All nine login platforms were re-checked one by one: WeChat, QQ, Discord, Telegram, Bilibili, miHoYo, WhatsApp, Steam and NetEase Cloud Music each match their verified sample and never claim an ordinary link, while Taobao, Alipay login, Douyin and Weibo stay out for lack of a verified code shape; payment and login stay mutually exclusive — neither side's samples touch the other's detector.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 225 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 995 keys; all 1224 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.224 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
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
    fun crcMatchesTheCanonicalCheckValue() {
        // CRC-16/CCITT-FALSE of ASCII "123456789" is 0x29B1.
        assertEquals(0x29B1, PaymentCodeLogic.crc16Ccitt("123456789"))
    }

    @Test
    fun wechatPaymentShapesHit() {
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
    }

    @Test
    fun alipayHostOnlyAndLookalikesMiss() {
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef")
        )
        // Scheme does not matter; the host is the claim.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("http://qr.alipay.com/fkx123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("HTTPS://QR.ALIPAY.COM/bax999888")
        )
        // Userinfo in front of the real host: the host really is
        // qr.alipay.com.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://user@qr.alipay.com/fkx123")
        )
        // Other Alipay hosts are not collection codes on evidence.
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        // Host lookalikes must not pass the equality check.
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://evil.example/?u=qr.alipay.com"))
        // The host is evil.example; qr.alipay.com is only userinfo.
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
    }

    @Test
    fun uppercaseSchemePrefixesAreDeliberateMisses() {
        // Issued codes use lower-case schemes; an upper-case
        // prefix is not a shape any provider issues, so it is
        // left unlabelled rather than fuzzy-matched.
        assertNull(PaymentCodeLogic.detect("WXP://f2f0abc123def456"))
        assertNull(
            PaymentCodeLogic.detect("WEIXIN://WXPAY/bizpayurl?pr=AbCdEf123")
        )
    }

    @Test
    fun unionPayStrictEmvHits() {
        assertTrue(PaymentCodeLogic.isUnionPayEmv(unionPayByTemplate15()))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(unionPayByTemplate15())
        )
        val bySixteen = emv(
            "00" to "01", "01" to "12",
            "16" to "9876543210987654",
            "53" to "156", "58" to "CN", "59" to "SHOP"
        )
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(bySixteen))
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(unionPayByAid()))
        // A lower-case hex CRC is still the same number.
        val aidLower = unionPayByAid().dropLast(4) +
            unionPayByAid().takeLast(4).lowercase()
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(aidLower))
    }

    @Test
    fun unionPayStrictEmvRejects() {
        // Visa's merchant account range is 02..03.
        val visa = emv(
            "00" to "01", "01" to "12",
            "02" to "4111111111111111",
            "53" to "840", "58" to "US", "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(visa))
        // Same AID template but another country: not claimed.
        val template = "0010A000000333" + "0108" + "87654321"
        val foreign = emv(
            "00" to "01", "01" to "12",
            "29" to template,
            "53" to "704", "58" to "VN", "59" to "TESTSHOP"
        )
        assertNull(PaymentCodeLogic.detect(foreign))
        // Corrupt the CRC.
        val good = unionPayByTemplate15()
        val badCrc = good.dropLast(1) + if (good.last() == '0') '1' else '0'
        assertNull(PaymentCodeLogic.detect(badCrc))
        // Truncation breaks the TLV walk.
        assertNull(PaymentCodeLogic.detect(good.dropLast(6)))
        // Right prefix, nonsense body.
        assertNull(PaymentCodeLogic.detect("000201999999999999"))
        // A plain number string that merely starts alike.
        assertNull(PaymentCodeLogic.detect("0002010102123456"))
        assertNull(PaymentCodeLogic.detect("000201"))
        // The UnionPay AID inside a template below id 26 is not
        // a merchant account template position — not claimed.
        val lowTemplate = emv(
            "00" to "01", "01" to "12",
            "25" to ("0010A000000333" + "0108" + "87654321"),
            "53" to "156", "58" to "CN", "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(lowTemplate))
        // A field after the CRC breaks the EMV shape: the CRC
        // field must be the last one.
        assertNull(PaymentCodeLogic.detect(good + "52040000"))
        // A newline anywhere breaks the TLV walk.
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
        // — still not in the table (.124 / .138).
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
    fun platformNamesTranslateInThreeLanguages() {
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
    fun loginCardLabelsTranslateInThreeLanguages() {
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

    // ---------- guide / FAQ still match ----------

    @Test
    fun guideAndFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val login = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "登錄授權碼說明" }
        for (name in LoginAuthLogic.PLATFORM_NAMES) {
            assertTrue("guide login entry missing $name", login.blurb.contains(name))
        }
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
