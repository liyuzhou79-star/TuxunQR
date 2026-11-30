package com.tuxunqr.android

import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrLogicTest {

    @Test
    fun wifiPayloadRoundTripsThroughClassifier() {
        val payload = QrBuilders.buildWifi("Home;Net", "p@ss:word", "WPA")
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.Wifi)
        content as ScanContent.Wifi
        assertEquals("Home;Net", content.ssid)
        assertEquals("p@ss:word", content.password)
        assertEquals("WPA", content.security)
    }

    @Test
    fun wifiOpenNetworkHasNoPassword() {
        val payload = QrBuilders.buildWifi("Cafe", null, "nopass")
        val content = classifyContent(payload, "QR_CODE") as ScanContent.Wifi
        assertEquals("Cafe", content.ssid)
        assertTrue(content.password.isNullOrEmpty())
        assertEquals("nopass", content.security)
    }

    @Test
    fun vCardRoundTripsThroughClassifier() {
        val payload = QrBuilders.buildVCard("張三", "13800000000", "a@b.com", "Tuxun")
        val content = classifyContent(payload, "QR_CODE")
        assertTrue(content is ScanContent.Contact)
        content as ScanContent.Contact
        assertEquals("張三", content.name)
        assertTrue(content.phones.contains("13800000000"))
        assertTrue(content.emails.contains("a@b.com"))
    }

    @Test
    fun urlClassifiesAsUrl() {
        val content = classifyContent("https://example.com/path?q=1", "QR_CODE")
        assertTrue(content is ScanContent.Url)
        assertEquals("https://example.com/path?q=1", (content as ScanContent.Url).url)
    }

    @Test
    fun plainTextStaysPlain() {
        val content = classifyContent("今天天氣不錯", "QR_CODE")
        assertTrue(content is ScanContent.PlainText)
    }

    @Test
    fun barcodeDigitsStayPlainText() {
        val content = classifyContent("6901234567892", "EAN_13")
        assertTrue(content is ScanContent.PlainText)
        assertEquals("EAN_13", (content as ScanContent.PlainText).format)
    }

    @Test
    fun normalizeUrlAddsHttps() {
        assertEquals("https://example.com", QrBuilders.normalizeUrlInput("example.com"))
        assertEquals("http://a.com", QrBuilders.normalizeUrlInput("http://a.com"))
        assertEquals("https://a.com", QrBuilders.normalizeUrlInput("  https://a.com  "))
    }

    @Test
    fun qrEncodeDecodeRoundTrip() {
        val samples = listOf(
            "https://tuxunboke.cc.cd",
            "WIFI:T:WPA;S:Home;P:secret;;",
            "你好，世界",
            "BEGIN:VCARD\nVERSION:3.0\nFN:李四\nEND:VCARD"
        )
        for (sample in samples) {
            val matrix = QrCodec.encodeQrMatrix(sample)
            val pixels = QrCodec.matrixToPixels(matrix)
            val decoded = QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)
            assertEquals(sample, decoded?.text)
            assertEquals("QR_CODE", decoded?.format)
        }
    }

    @Test
    fun blankImageDoesNotDecode() {
        val pixels = IntArray(100 * 100) { 0xFFFFFFFF.toInt() }
        assertNull(QrCodec.decodeFromPixels(pixels, 100, 100))
    }
}
