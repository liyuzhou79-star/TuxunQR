package com.tuxunqr.android

import com.tuxunqr.android.qr.UrlParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPartsTest {

    @Test
    fun parsesCommonShapes() {
        assertEquals(
            UrlParts.Parts("https", "example.com"),
            UrlParts.parse("https://example.com/path?q=1&r=2")
        )
        // Port stays on the host, exactly as written.
        assertEquals(
            UrlParts.Parts("http", "example.com:8080"),
            UrlParts.parse("http://example.com:8080/a/b?x=1#frag")
        )
        // Userinfo is stripped, never shown as part of the host.
        assertEquals(
            UrlParts.Parts("https", "example.com"),
            UrlParts.parse("https://user:secret@example.com/login")
        )
        // A Chinese domain is shown verbatim — no punycode, no folding.
        assertEquals(
            UrlParts.Parts("https", "例子.中國"),
            UrlParts.parse("https://例子.中國/路徑")
        )
        assertEquals(
            UrlParts.Parts("http", "192.168.0.1:8080"),
            UrlParts.parse("http://192.168.0.1:8080/admin")
        )
        assertEquals(
            UrlParts.Parts("https", "[2001:db8::1]:8443"),
            UrlParts.parse("https://[2001:db8::1]:8443/x")
        )
        // Scheme is normalised to lowercase; the host keeps its case.
        assertEquals(
            UrlParts.Parts("http", "EXAMPLE.COM"),
            UrlParts.parse("HTTP://EXAMPLE.COM/")
        )
    }

    @Test
    fun unparseableShapesReturnNull() {
        assertNull(UrlParts.parse("example.com/path"))
        assertNull(UrlParts.parse("www.example.com"))
        assertNull(UrlParts.parse("https://"))
        assertNull(UrlParts.parse("https:///path-only"))
        assertNull(UrlParts.parse("://example.com"))
        assertNull(UrlParts.parse(""))
        assertNull(UrlParts.parse("1http://example.com"))
        assertNull(UrlParts.parse("http://user@/path"))
    }

    @Test
    fun unencryptedDetectionIsHttpOnly() {
        assertTrue(UrlParts.isUnencryptedHttp("http://example.com"))
        assertFalse(UrlParts.isUnencryptedHttp("https://example.com"))
        assertFalse(UrlParts.isUnencryptedHttp("example.com"))
        assertFalse(UrlParts.isUnencryptedHttp(""))
    }

    @Test
    fun cardLinesWarnOnlyForHttp() {
        assertEquals(
            listOf("協議" to "https", "域名" to "example.com"),
            UrlParts.cardLines("https://example.com/a?b=1")
        )
        val httpLines = UrlParts.cardLines("http://example.com:8080/a")
        assertEquals(3, httpLines!!.size)
        assertEquals("協議" to "http", httpLines[0])
        assertEquals("域名" to "example.com:8080", httpLines[1])
        assertEquals("提醒", httpLines[2].first)
        assertTrue(httpLines[2].second.contains("未加密連接"))
        assertNull(UrlParts.cardLines("not a url"))
    }

    @Test
    fun historyWarningOnlyForHttpUrls() {
        assertEquals(
            "未加密連接",
            UrlParts.historyWarning("QR_CODE", "http://example.com/a")
        )
        assertNull(UrlParts.historyWarning("QR_CODE", "https://example.com/a"))
        // 1D product barcodes never classify as URLs, digits or not.
        assertNull(UrlParts.historyWarning("EAN_13", "6901234567892"))
        assertNull(UrlParts.historyWarning("QR_CODE", "只是一段文字"))
        assertNull(UrlParts.historyWarning(null, "https://example.com"))
    }
}
