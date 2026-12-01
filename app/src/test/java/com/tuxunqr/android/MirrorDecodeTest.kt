package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.FrameFlip
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.88: mirrored codes, measured before any copy was written.
 * Twelve formats were swept with mirrored synthetic images:
 * QR, Aztec, EAN-13, EAN-8, UPC-A, Code 128, Code 39, Code 93,
 * ITF and Codabar decode mirrored natively in ZXing; Data
 * Matrix and PDF417 return null mirrored and only read after a
 * horizontal flip; a mirrored white-on-black Data Matrix needs
 * flip + invert together. These tests pin the MIRRORED attempt
 * that closes the gap (camera: one frame in sixteen; pixels:
 * every import) and the native cases that never needed it.
 */
class MirrorDecodeTest {

    // ---------- fixtures ----------

    /** Render a matrix as a Y plane with a printed-style quiet zone. */
    private fun renderY(matrix: BitMatrix, scale: Int): Triple<ByteArray, Int, Int> {
        val pad = 4 * scale
        val w = matrix.width * scale + pad * 2
        val h = matrix.height * scale + pad * 2
        val bytes = ByteArray(w * h) { -1 }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                bytes[(y * scale + dy + pad) * w + x * scale + dx + pad] = 0
            }
        }
        return Triple(bytes, w, h)
    }

    private fun mirror(bytes: ByteArray, w: Int, h: Int): ByteArray =
        FrameFlip.flipHorizontal(bytes, w, h).bytes

    private fun invert(bytes: ByteArray): ByteArray =
        ByteArray(bytes.size) { (255 - (bytes[it].toInt() and 0xFF)).toByte() }

    private fun bytesToPixels(bytes: ByteArray): IntArray =
        IntArray(bytes.size) {
            val v = bytes[it].toInt() and 0xFF
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }

    private fun dataMatrixY(text: String): Triple<ByteArray, Int, Int> =
        renderY(QrCodec.encodeMatrix(text, BarcodeFormat.DATA_MATRIX, 240, 240), 3)

    private fun pdf417Y(text: String): Triple<ByteArray, Int, Int> =
        renderY(QrCodec.encodeMatrix(text, BarcodeFormat.PDF_417, 800, 320), 1)

    // ---------- FrameFlip ----------

    @Test
    fun flipMirrorsEachRow() {
        // 3x2 plane, rows: 0 1 2 / 3 4 5 -> 2 1 0 / 5 4 3
        val src = byteArrayOf(0, 1, 2, 3, 4, 5)
        val out = FrameFlip.flipHorizontal(src, 3, 2)
        assertEquals(3, out.width)
        assertEquals(2, out.height)
        assertArrayEquals(byteArrayOf(2, 1, 0, 5, 4, 3), out.bytes)
    }

    @Test
    fun flipTwiceComesBackToTheOriginal() {
        val src = ByteArray(5 * 3) { it.toByte() }
        val once = FrameFlip.flipHorizontal(src, 5, 3)
        val twice = FrameFlip.flipHorizontal(once.bytes, once.width, once.height)
        assertArrayEquals(src, twice.bytes)
    }

    @Test
    fun flipMalformedBufferComesBackUnchanged() {
        val src = byteArrayOf(1, 2, 3)
        val out = FrameFlip.flipHorizontal(src, 3, 2)
        assertArrayEquals(src, out.bytes)
    }

    // ---------- DecodePlan gating ----------

    @Test
    fun mirroredAttemptRunsOneFrameInSixteenAfterCenterCrop() {
        val at16 = DecodePlan.attemptsFor(16, tryInverted = false)
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED
            ),
            at16
        )
        assertFalse(
            DecodePlan.Attempt.MIRRORED in
                DecodePlan.attemptsFor(8, tryInverted = true)
        )
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL,
                DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP,
                DecodePlan.Attempt.MIRRORED,
                DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(0, tryInverted = true)
        )
        assertTrue(DecodePlan.MIRRORED_EVERY == 16L)
    }

    // ---------- camera byte path ----------

    @Test
    fun mirroredDataMatrixDecodesOnlyOnMirroredFrames() {
        val (upright, w, h) = dataMatrixY("HELLO-DM-MIRROR")
        val mirrored = mirror(upright, w, h)
        assertNull(QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 1))
        assertNull(QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 4))
        val hit = QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 16)
        assertNotNull(hit)
        assertEquals("HELLO-DM-MIRROR", hit!!.text)
        assertEquals("DATA_MATRIX", hit.format)
    }

    @Test
    fun mirroredPdf417DecodesOnMirroredFrames() {
        val (upright, w, h) = pdf417Y("HELLO-PDF-MIRROR")
        val mirrored = mirror(upright, w, h)
        assertNull(QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 4))
        val hit = QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 16)
        assertNotNull(hit)
        assertEquals("HELLO-PDF-MIRROR", hit!!.text)
        assertEquals("PDF_417", hit.format)
    }

    @Test
    fun mirroredQrDecodesNativelyWithoutWaitingForTheFlip() {
        val (upright, w, h) = renderY(
            QrCodec.encodeQrMatrix("https://example.com/mirror", size = 240), 2
        )
        val mirrored = mirror(upright, w, h)
        val hit = QrCodec.decodeFromYPlane(mirrored, w, h, tryInverted = true, frameIndex = 1)
        assertNotNull(hit)
        assertEquals("https://example.com/mirror", hit!!.text)
    }

    @Test
    fun mirroredInvertedDataMatrixNeedsFlipPlusInvertTogether() {
        val (upright, w, h) = dataMatrixY("HELLO-DM-MIRROR")
        val mirroredInverted = invert(mirror(upright, w, h))
        // A full-plan frame has INVERTED but no MIRRORED: the
        // full-frame inverted read of a mirrored code still
        // faces a mirrored Data Matrix, which does not read.
        assertNull(
            QrCodec.decodeFromYPlane(mirroredInverted, w, h, tryInverted = true, frameIndex = 4)
        )
        // Flip without the inverted sub-pass is not enough.
        assertNull(
            QrCodec.decodeFromYPlane(mirroredInverted, w, h, tryInverted = false, frameIndex = 16)
        )
        val hit = QrCodec.decodeFromYPlane(
            mirroredInverted, w, h, tryInverted = true, frameIndex = 16
        )
        assertNotNull(hit)
        assertEquals("HELLO-DM-MIRROR", hit!!.text)
    }

    // ---------- pixel path ----------

    @Test
    fun pixelPathDecodesMirroredDataMatrixAndPdf417() {
        val (dm, dw, dh) = dataMatrixY("HELLO-DM-MIRROR")
        val dmHit = QrCodec.decodeFromPixels(bytesToPixels(mirror(dm, dw, dh)), dw, dh)
        assertNotNull(dmHit)
        assertEquals("HELLO-DM-MIRROR", dmHit!!.text)

        val (pdf, pw, ph) = pdf417Y("HELLO-PDF-MIRROR")
        val pdfHit = QrCodec.decodeFromPixels(bytesToPixels(mirror(pdf, pw, ph)), pw, ph)
        assertNotNull(pdfHit)
        assertEquals("HELLO-PDF-MIRROR", pdfHit!!.text)
    }

    @Test
    fun pixelPathDecodesMirroredInvertedDataMatrix() {
        val (upright, w, h) = dataMatrixY("HELLO-DM-MIRROR")
        val mirroredInverted = invert(mirror(upright, w, h))
        val hit = QrCodec.decodeFromPixels(bytesToPixels(mirroredInverted), w, h)
        assertNotNull(hit)
        assertEquals("HELLO-DM-MIRROR", hit!!.text)
    }
}
