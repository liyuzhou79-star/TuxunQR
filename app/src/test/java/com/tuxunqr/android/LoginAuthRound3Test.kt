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
 * v1.0.138: round three of the login-authorisation table. Two
 * platforms joined on verifiable evidence; four were checked
 * again and stay out (recorded in LoginAuthLogic's header).
 *
 * - Steam: a real decoded sample published in the Evil QR
 *   phishing research (unsafe.sh) —
 *   https://s.team/q/1/1711614348354244891 — and the
 *   challenge_url contract in node-steam-session /
 *   steamguard-cli (the QR content is exactly that URL).
 * - NetEase Cloud Music: independent open-source clients (the
 *   Kodi music163 plugin, the NeteaseCloudMusicApi ecosystem)
 *   build the QR from https://music.163.com/login?codekey=
 *   {unikey}, the shape the official /login/qr/create returns.
 *
 * Every spoofing shape — evil suffix hosts, the real host in
 * the userinfo slot, missing parameters, near-miss paths —
 * must miss, and ordinary links from both platforms must land
 * on the normal result page.
 */
class LoginAuthRound3Test {

    @Test
    fun steamRowHits() {
        // The verified decoded sample, verbatim.
        assertEquals(
            "Steam",
            LoginAuthLogic.detect("https://s.team/q/1/1711614348354244891")
        )
        // Same shape, another challenge id.
        assertEquals(
            "Steam",
            LoginAuthLogic.detect("https://s.team/q/1/987654321234567890")
        )
    }

    @Test
    fun neteaseRowHits() {
        assertEquals(
            "網易雲音樂",
            LoginAuthLogic.detect(
                "https://music.163.com/login?codekey=9f8e7d6c5b4a"
            )
        )
        // codekey among other parameters still hits.
        assertEquals(
            "網易雲音樂",
            LoginAuthLogic.detect(
                "https://music.163.com/login?from=web&codekey=abc123"
            )
        )
    }

    @Test
    fun spoofedShapesMiss() {
        // Evil suffix hosts.
        assertNull(LoginAuthLogic.detect("https://s.team.evil.com/q/1/1711614348354244891"))
        assertNull(LoginAuthLogic.detect("https://music.163.com.evil.com/login?codekey=abc"))
        // The real host parked in the userinfo slot.
        assertNull(LoginAuthLogic.detect("https://s.team@evil.com/q/1/1711614348354244891"))
        assertNull(LoginAuthLogic.detect("https://music.163.com@evil.com/login?codekey=abc"))
        // Steam near-misses: missing segment, short id, non-digits,
        // wrong first segment, extra segment.
        assertNull(LoginAuthLogic.detect("https://s.team/q/1"))
        assertNull(LoginAuthLogic.detect("https://s.team/q/1/1234567"))
        assertNull(LoginAuthLogic.detect("https://s.team/q/1/abcdefghijklmnop"))
        assertNull(LoginAuthLogic.detect("https://s.team/q/x/1711614348354244891"))
        assertNull(LoginAuthLogic.detect("https://s.team/x/1/1711614348354244891"))
        assertNull(LoginAuthLogic.detect("https://s.team/q/1/1711614348354244891/extra"))
        // NetEase near-misses: no codekey, codekey on another path.
        assertNull(LoginAuthLogic.detect("https://music.163.com/login"))
        assertNull(LoginAuthLogic.detect("https://music.163.com/login?from=web"))
        assertNull(LoginAuthLogic.detect("https://music.163.com/song?codekey=abc"))
    }

    @Test
    fun ordinaryPlatformLinksMiss() {
        // Steam community / store links are ordinary URLs.
        assertNull(LoginAuthLogic.detect("https://steamcommunity.com/id/someuser"))
        assertNull(LoginAuthLogic.detect("https://store.steampowered.com/app/730"))
        assertNull(LoginAuthLogic.detect("https://s.team/chat/12345"))
        // NetEase song / playlist links are ordinary URLs.
        assertNull(LoginAuthLogic.detect("https://music.163.com/song?id=123456"))
        assertNull(LoginAuthLogic.detect("https://music.163.com/playlist?id=789"))
        assertNull(LoginAuthLogic.detect("https://music.163.com/"))
    }

    @Test
    fun chainAuditNewRowsLandOnExplainPageOnly() {
        val steam = "https://s.team/q/1/1711614348354244891"
        val netease = "https://music.163.com/login?codekey=9f8e7d6c5b4a"
        for ((raw, platform) in listOf(steam to "Steam", netease to "網易雲音樂")) {
            val content = classifyContent(raw, "QR_CODE")
            assertTrue("$raw must be LoginAuth", content is ScanContent.LoginAuth)
            assertEquals(platform, (content as ScanContent.LoginAuth).platform)
            assertNull("$raw must not be payment", PaymentCodeLogic.detect(raw))
        }
        // Ordinary links from both platforms stay plain URLs.
        assertTrue(
            classifyContent("https://music.163.com/song?id=1", "QR_CODE")
                is ScanContent.Url
        )
        assertTrue(
            classifyContent("https://steamcommunity.com/id/x", "QR_CODE")
                is ScanContent.Url
        )
    }

    @Test
    fun openAppMappingCoversNewPlatforms() {
        assertEquals(
            "com.valvesoftware.android.steam.community",
            LoginAuthLogic.appPackageName("Steam")
        )
        assertEquals(
            "com.netease.cloudmusic",
            LoginAuthLogic.appPackageName("網易雲音樂")
        )
    }

    @Test
    fun historyMarksAndFindsNewPlatforms() {
        val steam = "https://s.team/q/1/1711614348354244891"
        val netease = "https://music.163.com/login?codekey=9f8e7d6c5b4a"
        assertEquals("登錄授權碼 · Steam", LoginAuthLogic.historySuffix(steam))
        assertEquals("登錄授權碼 · 網易雲音樂", LoginAuthLogic.historySuffix(netease))
        assertTrue(LoginAuthLogic.matchesQuery(steam, "Steam"))
        assertTrue(LoginAuthLogic.matchesQuery(netease, "網易"))
        assertTrue(LoginAuthLogic.matchesQuery(netease, "登錄授權"))
    }

    @Test
    fun stillExcludedPlatformsStayOut() {
        // Round-three re-checks that remain unverifiable: no row
        // may claim these shapes (Taobao / Alipay login / Douyin
        // / Weibo have no verified payload, so nothing about
        // them is in the table at all).
        assertNull(LoginAuthLogic.appPackageName("淘寶"))
        assertNull(LoginAuthLogic.appPackageName("抖音"))
        assertNull(LoginAuthLogic.appPackageName("微博"))
        assertNull(LoginAuthLogic.detect("https://qrlogin.taobao.com/qrcodeLogin.htm?lgToken=abc"))
        assertNull(LoginAuthLogic.detect("https://www.douyin.com/login"))
        assertNull(LoginAuthLogic.detect("https://login.sina.com.cn/sso/qrcode/image"))
    }
}
