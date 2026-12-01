package com.tuxunqr.android

import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.126 audit of the whole classification chain. The real
 * order in classifyContent is:
 *
 *   1. TXE1 envelope            -> Encrypted (unlock page)
 *   2. login-auth table         -> LoginAuth (explain page)
 *   3. mailto hand-parse        -> Email
 *   4. ZXing structured types   -> Wifi / Contact / Phone / …
 *   5. URL (2D formats)         -> Url — the payment claim is
 *      NOT here: ResultScreen consults PaymentCodeLogic only
 *      for content that reached the normal result page, so a
 *      login code can never grow a payment banner and a payment
 *      code never detours to the explain page.
 *
 * Every entry path — camera (onScanDecoded), gallery import,
 * clipboard image (onClipboardImageDecoded -> onScanDecoded),
 * shared image (the import flow), history reopen (onOpenScan /
 * onOpenLatest) — funnels through this one classifyContent and
 * the one Screen.Result dispatch that splits LoginAuth off to
 * its explain page, so pinning classifyContent pins all paths.
 */
class ClassifyChainAuditTest {

    private val loginSamples = listOf(
        "https://login.weixin.qq.com/l/AbCdEf" to "微信",
        "https://txz.qq.com/p?k=AbCd&f=7150" to "QQ",
        "https://discord.com/ra/9f8e7d6c5b" to "Discord",
        "tg://login?token=AbCdEf" to "Telegram",
        "https://passport.bilibili.com/x/passport-login/web/qrcode/generate" to
            "嗶哩嗶哩",
        "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=ab12" to
            "米哈遊",
        "https://wa.me/settings/linked_devices#r1,n2,i3,a4,3" to "WhatsApp"
    )

    private fun unionPayEmv(): String {
        val fields = listOf(
            "00" to "01", "01" to "12",
            "15" to "1234567890123456",
            "53" to "156", "58" to "CN", "59" to "TESTSHOP"
        )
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

    @Test
    fun everySampleLandsOnExactlyOnePage() {
        // Envelope beats everything; it is not a URL shape, so
        // neither table may claim it.
        val envelope = "TXE1:AAAAbbbbCCCC"
        assertTrue(classifyContent(envelope, "QR_CODE") is ScanContent.Encrypted)
        assertNull(LoginAuthLogic.detect(envelope))
        assertNull(PaymentCodeLogic.detect(envelope))

        // Login samples: explain page, never a payment banner.
        for ((raw, platform) in loginSamples) {
            val content = classifyContent(raw, "QR_CODE")
            assertTrue("$raw must be LoginAuth", content is ScanContent.LoginAuth)
            assertEquals(platform, (content as ScanContent.LoginAuth).platform)
            assertNull("$raw must not be payment", PaymentCodeLogic.detect(raw))
        }

        // Payment samples: normal result page (Url / PlainText),
        // never the explain page, always payment-claimed.
        val wxp = "wxp://f2f0AbCd1234EfGh"
        assertTrue(classifyContent(wxp, "QR_CODE") !is ScanContent.LoginAuth)
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT, PaymentCodeLogic.detect(wxp)
        )
        val alipay = "https://qr.alipay.com/fkx12345abcdef"
        assertTrue(classifyContent(alipay, "QR_CODE") is ScanContent.Url)
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY, PaymentCodeLogic.detect(alipay)
        )
        val union = unionPayEmv()
        assertTrue(classifyContent(union, "QR_CODE") !is ScanContent.LoginAuth)
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(union)
        )

        // Ordinary content: neither table speaks.
        val url = "https://example.com/some/page"
        assertTrue(classifyContent(url, "QR_CODE") is ScanContent.Url)
        assertNull(LoginAuthLogic.detect(url))
        assertNull(PaymentCodeLogic.detect(url))
        val text = "just some words"
        assertTrue(classifyContent(text, "QR_CODE") is ScanContent.PlainText)
        assertNull(LoginAuthLogic.detect(text))
        assertNull(PaymentCodeLogic.detect(text))
    }

    @Test
    fun spoofDrillsNeverHitLogin() {
        val spoofs = listOf(
            // Real host as a suffix of an attacker host.
            "https://login.weixin.qq.com.evil.com/l/AbCd",
            "https://user.mihoyo.com.evil.com/qr_code_in_game.html?ticket=a",
            "https://wa.me.evil.com/settings/linked_devices#a,b,c,d",
            "https://passport.bilibili.com.evil.com/x/passport-login/web/qrcode/generate",
            "https://txz.qq.com.evil.com/p?k=AbCd",
            "https://discord.com.evil.com/ra/9f8e",
            // A subdomain of the real host is still not the host.
            "https://sub.login.weixin.qq.com/l/AbCd",
            "https://www.txz.qq.com/p?k=AbCd",
            // Real host parked in the userinfo slot.
            "https://login.weixin.qq.com@evil.com/l/AbCd",
            "https://user.mihoyo.com@evil.com/qr_code_in_game.html?ticket=a",
            "https://wa.me@evil.com/settings/linked_devices#a,b,c,d",
            // Real host as path or fragment of an attacker URL.
            "https://evil.com/login.weixin.qq.com/l/AbCd",
            "https://evil.com/#https://login.weixin.qq.com/l/AbCd",
            // Trailing-dot host is a different host string.
            "https://login.weixin.qq.com./l/AbCd",
            // Percent-encoded host does not parse to the real host.
            "https://login%2Eweixin.qq.com/l/AbCd",
            // Right host, missing the piece that makes it a login.
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=12",
            "https://user.mihoyo.com/login-platform/api?x=1",
            "https://wa.me/settings/linked_devices",
            "https://wa.me/settings/linked_devices#onlyonepart"
        )
        for (raw in spoofs) {
            assertNull("must miss: $raw", LoginAuthLogic.detect(raw))
            assertTrue(
                "must not open the explain page: $raw",
                classifyContent(raw, "QR_CODE") !is ScanContent.LoginAuth
            )
        }
    }

    @Test
    fun paymentSpoofsMissToo() {
        val spoofs = listOf(
            "https://qr.alipay.com.evil.com/fkx12345",
            "https://evil.com/qr.alipay.com/fkx12345",
            "https://qr.alipay.com@evil.com/fkx12345"
        )
        for (raw in spoofs) {
            assertNull("must miss: $raw", PaymentCodeLogic.detect(raw))
        }
    }

    @Test
    fun byDesignRulings() {
        // Host case is not significant: URI normalises it, and a
        // real login code presented in upper case is still the
        // platform's own code.
        assertEquals(
            "微信",
            LoginAuthLogic.detect("HTTPS://LOGIN.WEIXIN.QQ.COM/l/AbCd")
        )
        // A port is not part of host identity: the platform's own
        // service may legitimately sit behind one, and stripping
        // it cannot move the code to a different owner — the host
        // still has to be exactly the platform's. Same ruling for
        // every row of both tables.
        assertEquals(
            "微信",
            LoginAuthLogic.detect("https://login.weixin.qq.com:443/l/AbCd")
        )
        assertEquals(
            "米哈遊",
            LoginAuthLogic.detect(
                "https://user.mihoyo.com:8443/qr_code_in_game.html?ticket=a"
            )
        )
    }
}
