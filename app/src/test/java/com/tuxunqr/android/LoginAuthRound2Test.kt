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
 * v1.0.124: round two of the login-authorisation table. The two
 * new platforms (miHoYo, WhatsApp) were verified against real
 * decoded samples / protocol source before being added; every
 * spoofing shape — evil suffix hosts, the real host parked in
 * the userinfo slot, missing ticket parameters — must miss.
 */
class LoginAuthRound2Test {

    @Test
    fun mihoyoRowsHit() {
        // Real decoded samples (MHY_Scanner project tests):
        // Zenless Zone Zero and Honkai Impact 3rd in-game codes.
        assertEquals(
            "米哈遊",
            LoginAuthLogic.detect(
                "https://user.mihoyo.com/qr_code_in_game.html?app_id=12" +
                    "&app_name=%E7%BB%9D%E5%8C%BA%E9%9B%B6&bbs=true" +
                    "&biz_key=nap_cn&expire=1725289083" +
                    "&ticket=66cf3afb2a1c7a308832bd56"
            )
        )
        assertEquals(
            "米哈遊",
            LoginAuthLogic.detect(
                "https://user.mihoyo.com/qr_code_in_game.html?app_id=1" +
                    "&app_name=%E5%B4%A9%E5%9D%8F3&bbs=true&biz_key=bh3_cn" +
                    "&expire=1683143216&ticket=644c22b06fd4de50d3fd5e36"
            )
        )
        // The /login-platform/ form (SIMNet's v2 handler shape).
        assertEquals(
            "米哈遊",
            LoginAuthLogic.detect(
                "https://user.mihoyo.com/login-platform/index.html" +
                    "?tk=AbCdEf123&token_types=1"
            )
        )
    }

    @Test
    fun whatsappRowHits() {
        // whatsmeow makeQRData shape: five comma-separated parts
        // in the fragment (ref, noise, identity, adv, client type).
        assertEquals(
            "WhatsApp",
            LoginAuthLogic.detect(
                "https://wa.me/settings/linked_devices" +
                    "#2Aliquidref,AbCdNoiseKey,AbCdIdentityKey,AbCdAdvSecret,3"
            )
        )
        // Four parts (an older client-type-less rendering) still hit.
        assertEquals(
            "WhatsApp",
            LoginAuthLogic.detect(
                "https://wa.me/settings/linked_devices" +
                    "#someref,AbCdNoiseKey,AbCdIdentityKey,AbCdAdvSecret"
            )
        )
    }

    @Test
    fun spoofedHostsMiss() {
        // Evil suffix / prefix hosts: host equality is exact, so
        // none of these may claim a platform.
        assertNull(
            LoginAuthLogic.detect("https://login.weixin.qq.com.evil.com/l/AbCd")
        )
        assertNull(
            LoginAuthLogic.detect("https://evil-login.weixin.qq.com/l/AbCd")
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://user.mihoyo.com.evil.com/qr_code_in_game.html?ticket=x"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://wa.me.evil.com/settings/linked_devices#a,b,c,d"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://passport.bilibili.com.evil.com/x/qrcode/generate"
            )
        )
        assertNull(LoginAuthLogic.detect("https://txz.qq.com.evil.com/p?k=x"))
        // The real host parked in the userinfo slot: the actual
        // host is evil.com, so this must miss too.
        assertNull(
            LoginAuthLogic.detect(
                "https://user.mihoyo.com@evil.com/qr_code_in_game.html?ticket=x"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://login.weixin.qq.com@evil.com/l/AbCd"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://wa.me@evil.com/settings/linked_devices#a,b,c,d"
            )
        )
    }

    @Test
    fun missingPiecesMiss() {
        // Same hosts, but the login-specific piece is absent.
        assertNull(
            LoginAuthLogic.detect(
                "https://user.mihoyo.com/qr_code_in_game.html?app_id=1&bbs=true"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://user.mihoyo.com/login-platform/index.html?token_types=1"
            )
        )
        assertNull(
            LoginAuthLogic.detect("https://user.mihoyo.com/#/account/home")
        )
        assertNull(LoginAuthLogic.detect("https://www.mihoyo.com/"))
        assertNull(LoginAuthLogic.detect("https://wa.me/85291234567"))
        assertNull(
            LoginAuthLogic.detect("https://wa.me/settings/linked_devices")
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://wa.me/settings/linked_devices#onlyonepart"
            )
        )
        assertNull(
            LoginAuthLogic.detect(
                "https://wa.me/settings/linked_devices#a,b,c"
            )
        )
        // The old bare comma string (no wa.me prefix) is not a
        // link and stays unmatched by design.
        assertNull(
            LoginAuthLogic.detect("someref,AbCdNoiseKey,AbCdIdentityKey,AbCdAdv")
        )
    }

    @Test
    fun newRowsStayExclusiveWithPayment() {
        val mhy =
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=1&ticket=ab12"
        val wa =
            "https://wa.me/settings/linked_devices#ref,noise,identity,adv,3"
        assertNull(PaymentCodeLogic.detect(mhy))
        assertNull(PaymentCodeLogic.detect(wa))
        // And payment payloads never claim the new platforms.
        assertNull(LoginAuthLogic.detect("https://qr.alipay.com/fkx123456"))
        assertNull(LoginAuthLogic.detect("wxp://f2f0AbCdEf"))
    }

    @Test
    fun classifyRoutesNewPlatforms() {
        val mhy = classifyContent(
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=1&ticket=ab12",
            "QR_CODE"
        )
        assertTrue(mhy is ScanContent.LoginAuth)
        assertEquals("米哈遊", (mhy as ScanContent.LoginAuth).platform)
        assertEquals("登錄授權碼 · 米哈遊", ResultCardLogic.typeLabel(mhy))
        val wa = classifyContent(
            "https://wa.me/settings/linked_devices#ref,noise,identity,adv,3",
            "QR_CODE"
        )
        assertTrue(wa is ScanContent.LoginAuth)
        assertEquals("WhatsApp", (wa as ScanContent.LoginAuth).platform)
        assertEquals("登錄授權碼 · WhatsApp", ResultCardLogic.typeLabel(wa))
    }
}
