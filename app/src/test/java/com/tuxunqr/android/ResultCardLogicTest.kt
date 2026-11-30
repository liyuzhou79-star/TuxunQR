package com.tuxunqr.android

import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.4: result-card model logic. */
class ResultCardLogicTest {

    @Test
    fun wifiCardHasFieldsBadgeAndRaw() {
        val content = ScanContent.Wifi(
            raw = "WIFI:T:WPA;S:Home;P:secret;;",
            ssid = "Home", password = "secret", security = "WPA", hidden = false
        )
        val model = ResultCardLogic.build(content, "QR_CODE", 0L)
        assertEquals("WiFi · QR 碼", model.badge)
        assertEquals(
            listOf("名稱" to "Home", "密碼" to "secret", "加密" to "WPA"),
            model.fields
        )
        assertNull(model.body)
        assertEquals("WIFI:T:WPA;S:Home;P:secret;;", model.rawText)
        assertTrue(model.footer.startsWith("TuxunQR · "))
    }

    @Test
    fun plainTextCardUsesBodyWithoutRaw() {
        val content = ScanContent.PlainText("hello world", "DATA_MATRIX")
        val model = ResultCardLogic.build(content, "DATA_MATRIX", 0L)
        assertEquals("文字 · Data Matrix", model.badge)
        assertTrue(model.fields.isEmpty())
        assertEquals("hello world", model.body)
        assertNull(model.rawText)
    }

    @Test
    fun urlCardBodyIsTheUrl() {
        val content = ScanContent.Url("https://a.com/x", "https://a.com/x")
        val model = ResultCardLogic.build(content, "PDF_417", 0L)
        assertEquals("網址 · PDF417", model.badge)
        assertEquals("https://a.com/x", model.body)
    }

    @Test
    fun clampTruncatesWithEllipsis() {
        assertEquals("abc", ResultCardLogic.clamp("abc", 10))
        assertEquals("abcd…", ResultCardLogic.clamp("abcdefgh", 4))
        val long = "x".repeat(5000)
        val model = ResultCardLogic.build(
            ScanContent.PlainText(long, "QR_CODE"), "QR_CODE", 0L
        )
        assertEquals(ResultCardLogic.MAX_BODY_CHARS + 1, model.body!!.length)
        assertTrue(model.body!!.endsWith("…"))
    }

    @Test
    fun contactCardListsAllFields() {
        val content = ScanContent.Contact(
            raw = "vcard", name = "張三",
            phones = listOf("111", "222"), emails = listOf("a@b.com"), org = "Tuxun"
        )
        val model = ResultCardLogic.build(content, "AZTEC", 0L)
        assertEquals("名片 · Aztec", model.badge)
        assertEquals(
            listOf(
                "姓名" to "張三", "電話" to "111", "電話" to "222",
                "郵箱" to "a@b.com", "公司" to "Tuxun"
            ),
            model.fields
        )
    }
}
