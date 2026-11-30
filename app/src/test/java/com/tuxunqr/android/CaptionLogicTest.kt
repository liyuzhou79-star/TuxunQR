package com.tuxunqr.android

import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionLogicTest {

    @Test
    fun normalizeCollapsesWhitespaceAndNewlines() {
        assertEquals("會議室 WiFi", CaptionLogic.normalize("  會議室\n  WiFi\t "))
        assertEquals("", CaptionLogic.normalize("   \n  "))
        assertEquals("abc", CaptionLogic.normalize("abc"))
    }

    @Test
    fun normalizeCapsLength() {
        val long = "標".repeat(60)
        assertEquals(CaptionLogic.MAX_CHARS, CaptionLogic.normalize(long).length)
    }

    @Test
    fun hasCaptionFollowsNormalize() {
        assertFalse(CaptionLogic.hasCaption(""))
        assertFalse(CaptionLogic.hasCaption("  \n "))
        assertTrue(CaptionLogic.hasCaption(" 標題 "))
    }

    @Test
    fun noCaptionKeepsHeight() {
        assertEquals(1024, CaptionLogic.outputHeightPx(1024, 1024, ""))
        assertEquals(1024, CaptionLogic.outputHeightPx(1024, 1024, "   "))
    }

    @Test
    fun captionAddsExactlyBandHeight() {
        val width = 1024
        val band = CaptionLogic.bandHeightPx(width, CaptionLogic.textSizePx(width))
        assertEquals(1024 + band, CaptionLogic.outputHeightPx(1024, width, "標題"))
        assertTrue(band > 0)
    }

    @Test
    fun bandGrowsWithWidthAndTextSizeClamps() {
        val small = CaptionLogic.bandHeightPx(256, CaptionLogic.textSizePx(256))
        val big = CaptionLogic.bandHeightPx(2048, CaptionLogic.textSizePx(2048))
        assertTrue(big >= small)
        assertEquals(24f, CaptionLogic.textSizePx(100), 0.001f)
        assertEquals(96f, CaptionLogic.textSizePx(5000), 0.001f)
        assertEquals(64f, CaptionLogic.textSizePx(1024), 0.001f)
    }

    /**
     * The shipping claim: a white caption band appended under the
     * code (exactly the geometry withCaption draws) must not hurt
     * recognition — decoding the taller image returns the payload.
     */
    @Test
    fun codeStillDecodesWithCaptionBandBelow() {
        val payload = "https://example.com/caption-round-trip"
        val matrix = QrCodec.encodeQrMatrix(payload, size = 320)
        val w = matrix.width
        val band = CaptionLogic.bandHeightPx(w, CaptionLogic.textSizePx(w))
        val h = matrix.height + band
        assertEquals(h, CaptionLogic.outputHeightPx(matrix.height, w, "標題"))
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.height) {
            for (x in 0 until w) {
                if (matrix[x, y]) pixels[y * w + x] = 0xFF000000.toInt()
            }
        }
        val decoded = QrCodec.decodeFromPixels(pixels, w, h)
        assertEquals(payload, decoded?.text)
        assertEquals("QR_CODE", decoded?.format)
    }
}
