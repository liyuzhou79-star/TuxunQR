package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.averageLuminance
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.2: format names, low-light tracking, decode plan, 2D formats. */
class ScanUpgradeTest {

    // ---------- FormatNames ----------

    @Test
    fun formatNamesAreHumanReadable() {
        assertEquals("QR 碼", FormatNames.displayName("QR_CODE"))
        assertEquals("QR 碼", FormatNames.displayName(null))
        assertEquals("Data Matrix", FormatNames.displayName("DATA_MATRIX"))
        assertEquals("PDF417", FormatNames.displayName("PDF_417"))
        assertEquals("Aztec", FormatNames.displayName("AZTEC"))
        assertEquals("EAN-13", FormatNames.displayName("EAN_13"))
        assertEquals("UPC-A", FormatNames.displayName("UPC_A"))
        assertEquals("Code 128", FormatNames.displayName("CODE_128"))
        // Unknown formats pass through untouched instead of lying.
        assertEquals("SOMETHING_NEW", FormatNames.displayName("SOMETHING_NEW"))
    }

    // ---------- Low light ----------

    @Test
    fun averageLuminanceUsesUnsignedBytes() {
        val plane = ByteArray(64) { 100.toByte() }
        assertEquals(100, averageLuminance(plane, step = 1))
        val bright = ByteArray(64) { 0xFF.toByte() } // -1 signed, 255 unsigned
        assertEquals(255, averageLuminance(bright, step = 1))
        assertEquals(0, averageLuminance(ByteArray(0)))
    }

    @Test
    fun lowLightNeedsAStreakAndClearsWhenBright() {
        val tracker = LowLightTracker()
        assertFalse(tracker.record(30))
        assertFalse(tracker.record(30))
        assertTrue(tracker.record(30))
        assertTrue(tracker.isLowLight)
        // One clearly bright sample turns it straight back off.
        assertFalse(tracker.record(120))
        assertFalse(tracker.isLowLight)
    }

    @Test
    fun lowLightMidRangeResetsTheStreak() {
        val tracker = LowLightTracker()
        assertFalse(tracker.record(30))
        assertFalse(tracker.record(30))
        assertFalse(tracker.record(65)) // between thresholds: streak resets
        assertFalse(tracker.record(30))
        assertFalse(tracker.record(30))
        assertTrue(tracker.record(30))
    }

    // ---------- Decode plan ----------

    @Test
    fun decodePlanThrottlesRotations() {
        val fast = DecodePlan.attemptsFor(1, tryInverted = true)
        assertEquals(
            listOf(DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.INVERTED),
            fast
        )
        val full = DecodePlan.attemptsFor(4, tryInverted = true)
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.INVERTED
            ),
            full
        )
        val noInvert = DecodePlan.attemptsFor(0, tryInverted = false)
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                // Frame 0 is also a mirrored-pass frame
                // (0 % MIRRORED_EVERY == 0, v1.0.88); frame 4 in
                // the "full" case above is not.
                DecodePlan.Attempt.MIRRORED
            ),
            noInvert
        )
    }

    // ---------- New 2D symbologies round-trip ----------

    private fun roundTrip(format: BarcodeFormat, text: String, width: Int, height: Int): String? {
        val matrix = MultiFormatWriter().encode(text, format, width, height)
        val pixels = QrCodec.matrixToPixels(matrix)
        return QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)?.format
    }

    /** Render with a white quiet zone, like a printed code has. */
    private fun decodeWithQuietZone(
        format: BarcodeFormat, text: String, width: Int, height: Int, pad: Int = 24
    ): com.tuxunqr.android.qr.DecodedCode? {
        val matrix = MultiFormatWriter().encode(text, format, width, height)
        val w = matrix.width + pad * 2
        val h = matrix.height + pad * 2
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) pixels[(y + pad) * w + (x + pad)] = 0xFF000000.toInt()
            }
        }
        return QrCodec.decodeFromPixels(pixels, w, h)
    }

    @Test
    fun dataMatrixRoundTrips() {
        // The Data Matrix writer emits no quiet zone of its own, so
        // render with the white border a printed code would have.
        assertEquals(
            "DATA_MATRIX",
            decodeWithQuietZone(BarcodeFormat.DATA_MATRIX, "HELLO-DM-1234", 240, 240)?.format
        )
    }

    @Test
    fun aztecRoundTrips() {
        assertEquals(
            "AZTEC",
            roundTrip(BarcodeFormat.AZTEC, "HELLO-AZTEC-1234", 240, 240)
        )
    }

    @Test
    fun pdf417RoundTrips() {
        assertEquals(
            "PDF_417",
            roundTrip(BarcodeFormat.PDF_417, "HELLO-PDF417-1234", 800, 320)
        )
    }

    @Test
    fun dataMatrixWithUrlClassifiesAsUrl() {
        val decoded = decodeWithQuietZone(
            BarcodeFormat.DATA_MATRIX, "https://example.com/dm", 240, 240
        )
        assertEquals("DATA_MATRIX", decoded?.format)
        val content = classifyContent(decoded!!.text, decoded.format)
        assertTrue(content is ScanContent.Url)
    }

    @Test
    fun pdf417PlainTextStaysPlainWithFormat() {
        val content = classifyContent("DRIVER-LICENCE-XYZ", "PDF_417")
        assertTrue(content is ScanContent.PlainText)
        assertEquals("PDF_417", (content as ScanContent.PlainText).format)
    }
}
