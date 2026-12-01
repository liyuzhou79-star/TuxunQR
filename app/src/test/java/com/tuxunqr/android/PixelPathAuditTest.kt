package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.101: the misreport-chain audit for the still-image
 * routes. Gallery import, clipboard image and shared image
 * all funnel into QrCodec.decodeFromPixels and write history
 * on a single hit — a still photo of a periodic texture could
 * fake a barcode exactly like the camera stream did (measured:
 * 2 of 120 perspective-texture stills decoded an ITF fake).
 * The fix pinned here: a 1D hit must survive a rescale
 * re-decode (0.85x, same attempt chain, identical result)
 * before it is believed; 2D hits keep the format's own
 * error-correction as their evidence.
 */
class PixelPathAuditTest {

    private val fw = 1280
    private val fh = 720

    private fun yToPixels(y: ByteArray): IntArray = IntArray(y.size) {
        val v = y[it].toInt() and 0xFF
        (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }

    private fun frameWith(matrix: BitMatrix, scale: Int, rnd: Random): ByteArray {
        val cw = matrix.width * scale
        val ch = matrix.height * scale
        val ox = (fw - cw) / 2 + rnd.nextInt(-3, 4)
        val oy = (fh - ch) / 2 + rnd.nextInt(-3, 4)
        val bytes = ByteArray(fw * fh) { 235.toByte() }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                val px = ox + x * scale + dx
                val py = oy + y * scale + dy
                if (px in 0 until fw && py in 0 until fh) bytes[py * fw + px] = 25
            }
        }
        for (i in bytes.indices step 7) {
            val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-7, 8)
            bytes[i] = v.coerceIn(0, 255).toByte()
        }
        return bytes
    }

    // ---------- texture stills: nothing may be believed ----------

    @Test
    fun perspectiveTextureStillsNeverDecode() {
        // Same generator and seed as the v1.0.101 measurement
        // (2 of these 120 stills decoded an ITF fake before the
        // rescale check). Non-vacuity: the same frames fed to
        // the camera decoder DO produce raw hits — the texture
        // really is code-like; it is the check that stops it.
        val rnd = Random(7)
        var cameraRawHits = 0
        repeat(120) { f ->
            val dark = rnd.nextInt(35, 116)
            val light = rnd.nextInt(165, 256)
            val base = rnd.nextDouble(5.0, 11.0)
            val growth = rnd.nextDouble(0.004, 0.012)
            rnd.nextDouble(0.0, 20.0)
            val black = BooleanArray(fw)
            var x = 0
            var state = false
            while (x < fw) {
                val p = base * (1.0 + growth * x)
                val len = maxOf(1, (p / 2).toInt())
                for (k in 0 until len) {
                    if (x < fw) black[x] = state
                    x++
                }
                state = !state
            }
            val y = ByteArray(fw * fh) { i ->
                val v = if (black[i % fw]) dark else light
                (v + ((i / fw) % 5) - 2).coerceIn(0, 255).toByte()
            }
            if (QrCodec.decodeFromYPlane(y, fw, fh, true, 0L) != null) cameraRawHits++
            assertNull(
                "texture still $f decoded through the pixel path",
                QrCodec.decodeFromPixels(yToPixels(y), fw, fh)
            )
        }
        assertTrue("texture produced no raw hits; audit is vacuous", cameraRawHits > 0)
    }

    // ---------- real codes: the check must not eat them ----------

    @Test
    fun allThirteenFormatsStillDecodeFromStills() {
        data class Case(val format: String, val text: String, val matrix: BitMatrix, val scale: Int)
        val cases = listOf(
            Case("QR_CODE", "https://example.com/drill", QrCodec.encodeQrMatrix("https://example.com/drill", size = 200), 2),
            Case("DATA_MATRIX", "DM-DRILL-1234", QrCodec.encodeMatrix("DM-DRILL-1234", BarcodeFormat.DATA_MATRIX, 240, 240), 2),
            Case("AZTEC", "AZTEC-DRILL-1234", QrCodec.encodeMatrix("AZTEC-DRILL-1234", BarcodeFormat.AZTEC, 200, 200), 2),
            Case("PDF_417", "PDF417-DRILL-1234", QrCodec.encodeMatrix("PDF417-DRILL-1234", BarcodeFormat.PDF_417, 600, 200), 1),
            Case("EAN_13", "6901234567892", QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13), 1),
            Case("EAN_8", "12345670", QrCodec.encodeBarcodeMatrix("12345670", BarcodeFormat.EAN_8), 1),
            Case("UPC_A", "036000291452", QrCodec.encodeBarcodeMatrix("036000291452", BarcodeFormat.UPC_A), 1),
            Case("UPC_E", "04210007", QrCodec.encodeBarcodeMatrix("04210007", BarcodeFormat.UPC_E), 1),
            Case("CODE_128", "ABC-1234", QrCodec.encodeBarcodeMatrix("ABC-1234", BarcodeFormat.CODE_128), 1),
            Case("CODE_39", "CODE-39", QrCodec.encodeBarcodeMatrix("CODE-39", BarcodeFormat.CODE_39), 1),
            Case("CODE_93", "CODE93", QrCodec.encodeBarcodeMatrix("CODE93", BarcodeFormat.CODE_93), 1),
            Case("ITF", "12345678", QrCodec.encodeBarcodeMatrix("12345678", BarcodeFormat.ITF), 1),
            // ZXing's Codabar reader strips the start/stop
            // guards: the payload of "A12345A" decodes as "12345".
            Case("CODABAR", "12345", QrCodec.encodeBarcodeMatrix("A12345A", BarcodeFormat.CODABAR), 1)
        )
        val rnd = Random(5)
        for (c in cases) {
            val hit = QrCodec.decodeFromPixels(yToPixels(frameWith(c.matrix, c.scale, rnd)), fw, fh)
            assertNotNull("${c.format} no longer decodes from a still", hit)
            assertEquals("${c.format} format", c.format, hit!!.format)
            assertEquals("${c.format} text", c.text, hit.text)
        }
    }

    @Test
    fun smallItfImageSurvivesVerification() {
        // A 480x270 still: the ITF occupies the middle band,
        // sampled from the native matrix at half size.
        val matrix = QrCodec.encodeBarcodeMatrix("12345678", BarcodeFormat.ITF)
        val w = 480
        val h = 270
        val bytes = ByteArray(w * h) { 235.toByte() }
        val codeH = 120
        val oy = (h - codeH) / 2
        for (py in 0 until codeH) {
            val my = (py.toDouble() / codeH * matrix.height).toInt().coerceAtMost(matrix.height - 1)
            for (px in 0 until w) {
                val mx = (px.toDouble() / w * matrix.width).toInt().coerceAtMost(matrix.width - 1)
                if (matrix[mx, my]) bytes[(oy + py) * w + px] = 25
            }
        }
        val hit = QrCodec.decodeFromPixels(yToPixels(bytes), w, h)
        assertNotNull("small ITF still was rejected", hit)
        assertEquals("ITF", hit!!.format)
        assertEquals("12345678", hit.text)
    }

    @Test
    fun lowContrastEanSurvivesVerification() {
        val matrix = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        val rnd = Random(21)
        val bytes = ByteArray(fw * fh) { 170.toByte() }
        val ox = (fw - matrix.width) / 2
        val oy = (fh - matrix.height) / 2
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) bytes[(oy + y) * fw + ox + x] = 90
        }
        for (i in bytes.indices step 5) {
            val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-10, 11)
            bytes[i] = v.coerceIn(0, 255).toByte()
        }
        val hit = QrCodec.decodeFromPixels(yToPixels(bytes), fw, fh)
        assertNotNull("low-contrast EAN still was rejected", hit)
        assertEquals("6901234567892", hit!!.text)
    }

    // ---------- the rescale helper itself ----------

    @Test
    fun downscaleLuminanceSamplingIsPinned() {
        val src = byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7) // 4x2
        val half = QrCodec.downscaleLuminance(src, 4, 2, 0.5)
        assertEquals(2, half.width)
        assertEquals(1, half.height)
        // (0,0) samples src(0,0)=0; (1,0) samples src(2,0)=2.
        assertEquals(listOf(0.toByte(), 2.toByte()), half.bytes.toList())
        val scaled = QrCodec.downscaleLuminance(ByteArray(1280 * 720), 1280, 720, 0.85)
        assertEquals(1088, scaled.width)
        assertEquals(612, scaled.height)
    }
}
