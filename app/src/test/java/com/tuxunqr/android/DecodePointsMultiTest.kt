package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.FrameFlip
import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/**
 * v1.0.102: decode result points (mapped back into the
 * original frame's coordinates by every attempt) and the
 * multi-code decode the freeze flow runs on its frame.
 */
class DecodePointsMultiTest {

    private val fw = 1280
    private val fh = 720

    private fun blitFrame(
        placements: List<Triple<BitMatrix, Int, Pair<Int, Int>>>,
        rnd: Random? = null
    ): ByteArray {
        val bytes = ByteArray(fw * fh) { 235.toByte() }
        for ((matrix, scale, origin) in placements) {
            val (ox, oy) = origin
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                    val px = ox + x * scale + dx
                    val py = oy + y * scale + dy
                    if (px in 0 until fw && py in 0 until fh) bytes[py * fw + px] = 25
                }
            }
        }
        if (rnd != null) for (i in bytes.indices step 7) {
            val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-5, 6)
            bytes[i] = v.coerceIn(0, 255).toByte()
        }
        return bytes
    }

    private fun assertNear(expected: Float, actual: Float, tol: Float, what: String) {
        assertTrue("$what: expected ~$expected, got $actual", abs(expected - actual) <= tol)
    }

    // ---------- points, one mapping per attempt family ----------

    @Test
    fun uprightQrPointsSitOnTheCode() {
        val matrix = QrCodec.encodeQrMatrix("https://example.com/points", size = 200)
        // Scale 2 at (440, 160): the code spans 400x400, centre (640, 360).
        val frame = blitFrame(listOf(Triple(matrix, 2, 440 to 160)), Random(5))
        val hit = QrCodec.decodeFromYPlane(frame, fw, fh, true, 1L)
        assertNotNull(hit)
        assertTrue("no points reported", hit!!.points.isNotEmpty())
        val (cx, cy) = FreezeGeometry.centerOf(hit.points, fw, fh)
        assertNear(640f, cx, 40f, "centre x")
        assertNear(360f, cy, 40f, "centre y")
    }

    @Test
    fun sidewaysBarcodePointsUnrotateIntoTheFedFrame() {
        // Upright EAN in a tight 960x360 plane, centre (480, 180).
        val matrix = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        val tight = ByteArray(matrix.width * matrix.height) { 235.toByte() }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) tight[y * matrix.width + x] = 25
        }
        val sideways = FrameRotation.rotateCounterClockwise(tight, matrix.width, matrix.height)
        // Only the ROTATED attempt can read this (full-plan frame).
        val hit = QrCodec.decodeFromYPlane(
            sideways.bytes, sideways.width, sideways.height, true, 0L
        )
        assertNotNull(hit)
        assertEquals("6901234567892", hit!!.text)
        // The centre in the FED (sideways) frame's coordinates:
        // rotateCcwPoint of the upright centre by one turn.
        val expected = FreezeGeometry.rotateCcwPoint(480f, 180f, 960, 360, 1)
        val (cx, cy) = FreezeGeometry.centerOf(hit.points, sideways.width, sideways.height)
        assertNear(expected.first, cx, 40f, "centre x")
        // 1D points sit on the decoded row, not the visual
        // centre: allow the full half-height in y.
        assertNear(expected.second, cy, 200f, "centre y")
    }

    @Test
    fun mirroredDataMatrixPointsFlipBackIntoTheFedFrame() {
        // Square-symbol content: ZXing's DataMatrix detector
        // searches outward from the frame centre, so the symbol
        // must cover the centre (measured: a wide rectangular
        // symbol parked left of centre decodes on NO attempt —
        // the detector's centre bias, not a mapping bug).
        val matrix = QrCodec.encodeMatrix("POINTS-DM-1234", BarcodeFormat.DATA_MATRIX, 240, 240)
        // Symbol centre at (560, 360) in the upright frame...
        val upright = blitFrame(listOf(Triple(matrix, 2, 320 to 120)), Random(5))
        // ...so in the mirrored (fed) frame it sits at (720, 360).
        val mirrored = FrameFlip.flipHorizontal(upright, fw, fh)
        val hit = QrCodec.decodeFromYPlane(mirrored.bytes, fw, fh, true, 0L)
        assertNotNull(hit)
        assertEquals("POINTS-DM-1234", hit!!.text)
        val (cx, cy) = FreezeGeometry.centerOf(hit.points, fw, fh)
        assertNear(720f, cx, 40f, "centre x")
        assertNear(360f, cy, 40f, "centre y")
    }

    // ---------- multi-code decode ----------

    private fun threeCodeFrame(): ByteArray {
        val qr1 = QrCodec.encodeQrMatrix("https://example.com/left", size = 160)
        val qr2 = QrCodec.encodeQrMatrix("https://example.com/right", size = 160)
        val ean = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        return blitFrame(
            listOf(
                Triple(qr1, 2, 120 to 100), // centre (280, 260)
                Triple(qr2, 2, 840 to 100), // centre (1000, 260)
                Triple(ean, 1, 160 to 430) // centre x 640, bars from y 430
            ),
            Random(4)
        )
    }

    @Test
    fun multiDecodeFindsEveryCodeInTheFrame() {
        val codes = QrCodec.decodeMultipleFromYPlane(threeCodeFrame(), fw, fh, true)
        assertEquals(3, codes.size)
        val byText = codes.associateBy { it.text }
        val left = byText["https://example.com/left"]
        val right = byText["https://example.com/right"]
        val ean = byText["6901234567892"]
        assertNotNull(left)
        assertNotNull(right)
        assertNotNull(ean)
        val (lx, ly) = FreezeGeometry.centerOf(left!!.points, fw, fh)
        assertNear(280f, lx, 40f, "left x")
        assertNear(260f, ly, 40f, "left y")
        val (rx, ry) = FreezeGeometry.centerOf(right!!.points, fw, fh)
        assertNear(1000f, rx, 40f, "right x")
        assertNear(260f, ry, 40f, "right y")
        val (ex, ey) = FreezeGeometry.centerOf(ean!!.points, fw, fh)
        assertNear(640f, ex, 40f, "ean x")
        // 1D points ride the decoded row inside the bar band.
        assertTrue("ean y $ey outside the bar band", ey in 430f..790f)
    }

    @Test
    fun multiDecodeReturnsTheSingleCodeAndNothingForEmptyFrames() {
        val matrix = QrCodec.encodeQrMatrix("https://example.com/only", size = 200)
        val frame = blitFrame(listOf(Triple(matrix, 2, 440 to 160)), Random(5))
        val codes = QrCodec.decodeMultipleFromYPlane(frame, fw, fh, true)
        assertEquals(1, codes.size)
        assertEquals("https://example.com/only", codes[0].text)

        val blank = ByteArray(fw * fh) { 235.toByte() }
        assertTrue(QrCodec.decodeMultipleFromYPlane(blank, fw, fh, true).isEmpty())
    }
}
