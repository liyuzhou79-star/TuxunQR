package com.tuxunqr.android

import com.tuxunqr.android.qr.LoginAuthLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v1.0.125: the explain page's "open the app" mapping. Every
 * platform the detection table can return has exactly one
 * package; anything else maps to null so no button is offered.
 * The button only ever launches the app itself — this mapping
 * is the whole contract, and the payload is never handed over.
 */
class LoginAuthOpenAppTest {

    @Test
    fun everyDetectedPlatformHasOnePackage() {
        assertEquals("com.tencent.mm", LoginAuthLogic.appPackageName("微信"))
        assertEquals(
            "com.tencent.mobileqq", LoginAuthLogic.appPackageName("QQ")
        )
        assertEquals("com.discord", LoginAuthLogic.appPackageName("Discord"))
        assertEquals(
            "org.telegram.messenger", LoginAuthLogic.appPackageName("Telegram")
        )
        assertEquals(
            "tv.danmaku.bili", LoginAuthLogic.appPackageName("嗶哩嗶哩")
        )
        assertEquals(
            "com.mihoyo.hyperion", LoginAuthLogic.appPackageName("米哈遊")
        )
        assertEquals("com.whatsapp", LoginAuthLogic.appPackageName("WhatsApp"))
    }

    @Test
    fun unknownPlatformsMapToNothing() {
        assertNull(LoginAuthLogic.appPackageName("支付寶"))
        assertNull(LoginAuthLogic.appPackageName("淘寶"))
        assertNull(LoginAuthLogic.appPackageName(""))
        assertNull(LoginAuthLogic.appPackageName("wechat"))
    }

    @Test
    fun detectResultsAlwaysHaveAPackage() {
        // Whatever detect() can return, the button mapping must
        // cover it — a detected platform with no package would
        // silently lose the button.
        val samples = listOf(
            "https://login.weixin.qq.com/l/AbCd",
            "https://txz.qq.com/p?k=AbCd&f=1",
            "https://discord.com/ra/9f8e7d",
            "tg://login?token=AbCdEf",
            "https://passport.bilibili.com/x/passport-login/web/qrcode/generate",
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=1&ticket=ab",
            "https://wa.me/settings/linked_devices#r,n,i,a,3"
        )
        for (sample in samples) {
            val platform = LoginAuthLogic.detect(sample)
            assertEquals(true, platform != null)
            assertEquals(true, LoginAuthLogic.appPackageName(platform!!) != null)
        }
    }
}
