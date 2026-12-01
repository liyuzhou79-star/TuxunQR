package com.tuxunqr.android

import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.121: the login-authorisation table — every verified row
 * hits, near-miss links from the same platforms do not, payment
 * codes never collide, and classification claims a login payload
 * before the generic URL branch can.
 */
class LoginAuthLogicTest {

    @Test
    fun verifiedRowsHit() {
        assertEquals(
            "微信",
            LoginAuthLogic.detect("https://login.weixin.qq.com/l/AbCdEf123")
        )
        assertEquals(
            "微信",
            LoginAuthLogic.detect(
                "https://open.weixin.qq.com/connect/qrconnect" +
                    "?appid=wx123&scope=snsapi_login&state=x"
            )
        )
        assertEquals(
            "QQ",
            LoginAuthLogic.detect("https://txz.qq.com/p?k=AbCdEf%3D&f=7136")
        )
        assertEquals(
            "Discord",
            LoginAuthLogic.detect("https://discord.com/ra/9f8e7d6c5b")
        )
        assertEquals(
            "Telegram",
            LoginAuthLogic.detect("tg://login?token=AbCdEf123456")
        )
        assertEquals(
            "嗶哩嗶哩",
            LoginAuthLogic.detect(
                "https://passport.bilibili.com/x/passport-login/web/qrcode/generate"
            )
        )
    }

    @Test
    fun ordinaryPlatformLinksMiss() {
        // Same platforms, ordinary content: never claimed.
        assertNull(LoginAuthLogic.detect("https://www.qq.com/news"))
        assertNull(LoginAuthLogic.detect("https://weixin.qq.com/r/abc"))
        assertNull(
            LoginAuthLogic.detect(
                "https://open.weixin.qq.com/connect/oauth2/authorize?appid=wx1"
            )
        )
        assertNull(LoginAuthLogic.detect("https://txz.qq.com/p"))
        assertNull(LoginAuthLogic.detect("https://txz.qq.com/p?f=7136"))
        assertNull(LoginAuthLogic.detect("https://discord.com/channels/123/456"))
        assertNull(LoginAuthLogic.detect("https://discord.com/invite/abcdef"))
        assertNull(LoginAuthLogic.detect("https://t.me/somechannel"))
        assertNull(LoginAuthLogic.detect("tg://resolve?domain=somechannel"))
        assertNull(
            LoginAuthLogic.detect("https://passport.bilibili.com/login")
        )
        assertNull(LoginAuthLogic.detect("https://example.com/login"))
        assertNull(LoginAuthLogic.detect("hello world"))
        assertNull(LoginAuthLogic.detect(""))
    }

    @Test
    fun paymentCodesNeverCollide() {
        // A WeChat payment payload is not a login payload and
        // vice versa: the two tables stay mutually exclusive.
        val pay = "https://payapp.weixin.qq.com/qrp/01123456789"
        assertNull(LoginAuthLogic.detect(pay))
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT, PaymentCodeLogic.detect(pay)
        )
        assertNull(
            PaymentCodeLogic.detect("https://login.weixin.qq.com/l/AbCdEf123")
        )
        assertNull(PaymentCodeLogic.detect("https://txz.qq.com/p?k=AbCd&f=1"))
    }

    @Test
    fun classifyClaimsLoginBeforeUrl() {
        val content = classifyContent(
            "https://login.weixin.qq.com/l/AbCdEf123", "QR_CODE"
        )
        assertTrue(content is ScanContent.LoginAuth)
        assertEquals("微信", (content as ScanContent.LoginAuth).platform)
        assertEquals("登錄授權碼 · 微信", ResultCardLogic.typeLabel(content))
        // An ordinary URL still classifies as a URL.
        assertTrue(
            classifyContent("https://example.com/page", "QR_CODE")
                is ScanContent.Url
        )
    }
}
