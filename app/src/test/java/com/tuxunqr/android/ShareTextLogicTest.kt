package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** v1.0.57: structured results share human-readable text. */
class ShareTextLogicTest {

    private fun timeText(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))

    @Test
    fun urlSharesRawVerbatim() {
        val content = ScanContent.Url("https://example.com/a?b=1", "https://example.com/a?b=1")
        assertEquals("https://example.com/a?b=1", ShareTextLogic.textFor(content, "QR_CODE"))
    }

    @Test
    fun plainTextSharesRawVerbatim() {
        val content = ScanContent.PlainText("第一行\n第二行", "QR_CODE")
        assertEquals("第一行\n第二行", ShareTextLogic.textFor(content, "QR_CODE"))
    }

    @Test
    fun wifiSharesReadableLinesNotMachinePayload() {
        val content = ScanContent.Wifi(
            raw = "WIFI:T:WPA;S:Home;P:secret;;",
            ssid = "Home", password = "secret", security = "WPA", hidden = false
        )
        val text = ShareTextLogic.textFor(content, "QR_CODE")
        assertEquals("WiFi\n名稱：Home\n密碼：secret\n加密：WPA", text)
        assertFalse(text.contains("WIFI:"))
    }

    @Test
    fun wifiWithoutPasswordSaysSo() {
        val content = ScanContent.Wifi(
            raw = "WIFI:T:nopass;S:Cafe;;",
            ssid = "Cafe", password = null, security = "nopass", hidden = false
        )
        assertEquals(
            "WiFi\n名稱：Cafe\n密碼：（無密碼）\n加密：nopass",
            ShareTextLogic.textFor(content, "QR_CODE")
        )
    }

    @Test
    fun contactSharesFieldLines() {
        val content = ScanContent.Contact(
            raw = "BEGIN:VCARD",
            name = "張三",
            phones = listOf("13800000000", "01012345678"),
            emails = listOf("a@example.com"),
            org = "圖尋",
            address = null, url = null, note = null
        )
        assertEquals(
            "名片\n姓名：張三\n電話：13800000000\n電話：01012345678\n郵箱：a@example.com\n公司：圖尋",
            ShareTextLogic.textFor(content, "QR_CODE")
        )
    }

    @Test
    fun phoneEmailSmsGeoShareTheirFields() {
        assertEquals(
            "電話\n號碼：13800000000",
            ShareTextLogic.textFor(ScanContent.Phone("tel:13800000000", "13800000000"))
        )
        assertEquals(
            "郵箱\n郵箱：a@example.com\n主題：你好\n正文：內容",
            ShareTextLogic.textFor(
                ScanContent.Email("mailto:a@example.com", "a@example.com", "你好", "內容")
            )
        )
        assertEquals(
            "短信\n號碼：10086\n內容：查詢",
            ShareTextLogic.textFor(ScanContent.Sms("smsto:10086:查詢", "10086", "查詢"))
        )
        assertEquals(
            "位置\n緯度：31.23\n經度：121.47\n地點：外灘",
            ShareTextLogic.textFor(ScanContent.Geo("geo:31.23,121.47", 31.23, 121.47, "外灘"))
        )
    }

    @Test
    fun timedEventSharesTimes() {
        val begin = 1798194600000L
        val end = 1798198200000L
        val content = ScanContent.CalendarEvent(
            raw = "BEGIN:VEVENT", title = "開會",
            beginMs = begin, endMs = end, location = "三樓", description = null
        )
        assertEquals(
            "日曆事件\n標題：開會\n開始：${timeText(begin)}\n結束：${timeText(end)}\n地點：三樓",
            ShareTextLogic.textFor(content, "QR_CODE")
        )
    }

    @Test
    fun allDayEventSharesDates() {
        val begin = 1798156800000L // 2026-12-25T00:00:00Z
        val content = ScanContent.CalendarEvent(
            raw = "BEGIN:VEVENT", title = "聖誕節",
            beginMs = begin, endMs = begin + 86_400_000L,
            location = null, description = null, allDay = true
        )
        assertEquals(
            "日曆事件\n標題：聖誕節\n時間：全天\n開始日期：2026-12-25\n結束日期：2026-12-25",
            ShareTextLogic.textFor(content, "QR_CODE")
        )
    }

    @Test
    fun entryNoteRidesAlongAsLastLine() {
        val content = ScanContent.Wifi(
            raw = "WIFI:T:WPA;S:Home;P:secret;;",
            ssid = "Home", password = "secret", security = "WPA", hidden = false
        )
        val text = ShareTextLogic.textFor(content, "QR_CODE", entryNote = "家裡的")
        assertEquals("WiFi\n名稱：Home\n密碼：secret\n加密：WPA\n備註：家裡的", text)
    }
}
