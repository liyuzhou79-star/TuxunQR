package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryCopyLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sensitivity flag for clipboard copies (v1.0.191): only
 * structurally-known secrets — a WiFi password, a one-time login
 * token — are flagged ClipDescription.EXTRA_IS_SENSITIVE so the
 * system does not preview them. Everything else copies plain.
 */
class ClipboardSensitivityTest {

    @Test
    fun wifiWithPasswordIsSensitive() {
        val content = classifyContent("WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE")
        assertTrue(ClipboardLogic.isSensitive(content))
    }

    @Test
    fun wifiWithoutPasswordIsNotSensitive() {
        val open = classifyContent("WIFI:T:nopass;S:Cafe;;", "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(open))
        val blank = classifyContent("WIFI:T:WPA;S:Home;P:;;", "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(blank))
    }

    @Test
    fun everyLoginPlatformIsSensitive() {
        // Shapes taken from the verified samples in
        // LoginAuthRound2Test / LoginAuthHistoryTest.
        val raws = listOf(
            "https://login.weixin.qq.com/l/abc123",
            "https://txz.qq.com/p?k=abc123",
            "https://discord.com/ra/abc123",
            "tg://login?token=abc123",
            "https://passport.bilibili.com/qrcode/h5/login?oauthKey=abc",
            "https://user.mihoyo.com/qr_code_in_game.html?app_id=12&ticket=xyz",
            "https://wa.me/settings/linked_devices#aaaa,bbbb,cccc,dddd",
            "https://s.team/q/1/1711614348354244891",
            "https://music.163.com/login?codekey=abc"
        )
        for (raw in raws) {
            val content = classifyContent(raw, "QR_CODE")
            assertTrue(
                "expected LoginAuth to be sensitive: $raw",
                ClipboardLogic.isSensitive(content)
            )
        }
    }

    @Test
    fun ordinaryContentIsNotSensitive() {
        val raws = listOf(
            "https://example.com",
            "hello world",
            "TEL:+8613800000000",
            "WIFI:T:WPA;S:Home;P:secret;;".replace("P:secret", "P:"),
            "TXE1AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
            "BEGIN:VCARD\nVERSION:3.0\nFN:Someone\nEND:VCARD"
        )
        for (raw in raws) {
            val content = classifyContent(raw, "QR_CODE")
            assertFalse(
                "expected not sensitive: $raw",
                ClipboardLogic.isSensitive(content)
            )
        }
    }

    @Test
    fun historyCopySensitivityMatchesClassification() {
        val wifi = HistoryEntry(1, "scan", "WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE", 0L)
        assertTrue(HistoryCopyLogic.isSensitive(wifi))
        val plain = HistoryEntry(2, "scan", "hello world", "QR_CODE", 0L)
        assertFalse(HistoryCopyLogic.isSensitive(plain))
        val login = HistoryEntry(3, "scan", "tg://login?token=abc123", "QR_CODE", 0L)
        assertTrue(HistoryCopyLogic.isSensitive(login))
    }
}
