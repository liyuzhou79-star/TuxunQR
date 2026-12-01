package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.FrameFlip
import com.tuxunqr.android.qr.PowerSaveThrottle
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.89 closing audit of the batch-29 decode health check.
 * Pins the cross-cutting numbers and orderings the drill
 * (v1.0.87) and the mirrored pass (v1.0.88) settled, so a
 * future edit cannot quietly change them: the full attempt
 * truth table, the cost constants, the power-save tiers, the
 * camera/pixel path agreement on the same samples, and the
 * FAQ mirror wording that describes this behaviour.
 */
class DecodeHealthAuditTest {

    private val n = DecodePlan.Attempt.NORMAL
    private val r = DecodePlan.Attempt.ROTATED
    private val c = DecodePlan.Attempt.CENTER_CROP
    private val m = DecodePlan.Attempt.MIRRORED
    private val i = DecodePlan.Attempt.INVERTED

    @Test
    fun attemptTruthTableAcrossRepresentativeFrames() {
        // Switch off: NORMAL is the only unconditional attempt.
        assertEquals(listOf(n, r, c, m), DecodePlan.attemptsFor(0, false))
        assertEquals(listOf(n), DecodePlan.attemptsFor(1, false))
        assertEquals(listOf(n, r, c), DecodePlan.attemptsFor(4, false))
        assertEquals(listOf(n, r, c), DecodePlan.attemptsFor(8, false))
        assertEquals(listOf(n, r, c, m), DecodePlan.attemptsFor(16, false))
        assertEquals(listOf(n, r, c, m), DecodePlan.attemptsFor(32, false))
        // Switch on: INVERTED is always last, nothing moves.
        assertEquals(listOf(n, r, c, m, i), DecodePlan.attemptsFor(0, true))
        assertEquals(listOf(n, i), DecodePlan.attemptsFor(1, true))
        assertEquals(listOf(n, r, c, i), DecodePlan.attemptsFor(4, true))
        assertEquals(listOf(n, r, c, i), DecodePlan.attemptsFor(8, true))
        assertEquals(listOf(n, r, c, m, i), DecodePlan.attemptsFor(16, true))
        assertEquals(listOf(n, r, c, m, i), DecodePlan.attemptsFor(32, true))
    }

    @Test
    fun costConstantsStayAsDesigned() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        // Power-save tiers (v1.0.31 design): the numbers the
        // changelog and the settings copy describe.
        assertEquals(10_000L, PowerSaveThrottle.TIER1_AFTER_MS)
        assertEquals(150L, PowerSaveThrottle.TIER1_INTERVAL_MS)
        assertEquals(30_000L, PowerSaveThrottle.TIER2_AFTER_MS)
        assertEquals(400L, PowerSaveThrottle.TIER2_INTERVAL_MS)
        assertEquals(60_000L, PowerSaveThrottle.TIER3_AFTER_MS)
        assertEquals(1_000L, PowerSaveThrottle.TIER3_INTERVAL_MS)
    }

    // ---------- cross-path agreement ----------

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

    private fun bytesToPixels(bytes: ByteArray): IntArray =
        IntArray(bytes.size) {
            val v = bytes[it].toInt() and 0xFF
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }

    @Test
    fun cameraAndPixelPathsAgreeOnUprightSidewaysAndMirrored() {
        // Upright QR: both paths, first attempts.
        val (qr, qw, qh) = renderY(
            QrCodec.encodeQrMatrix("https://example.com/audit", size = 240), 2
        )
        val camQr = QrCodec.decodeFromYPlane(qr, qw, qh, tryInverted = true, frameIndex = 1)
        val pixQr = QrCodec.decodeFromPixels(bytesToPixels(qr), qw, qh)
        assertNotNull(camQr); assertNotNull(pixQr)
        assertEquals(camQr!!.text, pixQr!!.text)
        assertEquals(camQr.format, pixQr.format)

        // Sideways EAN-13: camera needs a full-plan frame, the
        // pixel path its ROTATED stage; same text either way.
        val (ean, ew, eh) = renderY(
            QrCodec.encodeBarcodeMatrix("5901234123457", BarcodeFormat.EAN_13, 480, 160), 2
        )
        val side = com.tuxunqr.android.qr.FrameRotation
            .rotateCounterClockwise(ean, ew, eh)
        val camSide = QrCodec.decodeFromYPlane(
            side.bytes, side.width, side.height, tryInverted = true, frameIndex = 0
        )
        val pixSide = QrCodec.decodeFromPixels(
            bytesToPixels(side.bytes), side.width, side.height
        )
        assertNotNull(camSide); assertNotNull(pixSide)
        assertEquals("5901234123457", camSide!!.text)
        assertEquals(camSide.text, pixSide!!.text)

        // Mirrored Data Matrix: camera needs a mirrored frame,
        // the pixel path its MIRRORED stage; same text.
        val (dm, dw, dh) = renderY(
            QrCodec.encodeMatrix("AUDIT-DM", BarcodeFormat.DATA_MATRIX, 240, 240), 3
        )
        val mirrored = FrameFlip.flipHorizontal(dm, dw, dh).bytes
        val camMir = QrCodec.decodeFromYPlane(
            mirrored, dw, dh, tryInverted = true, frameIndex = 16
        )
        val pixMir = QrCodec.decodeFromPixels(bytesToPixels(mirrored), dw, dh)
        assertNotNull(camMir); assertNotNull(pixMir)
        assertEquals("AUDIT-DM", camMir!!.text)
        assertEquals(camMir.text, pixMir!!.text)
    }

    // ---------- copy <-> behaviour ----------

    @Test
    fun faqMirrorWordingMatchesTheMeasuredBehaviour() {
        val answer = Faq.ENTRIES.first { it.question == "掃不到怎麼辦？" }.answer
        // The pixel path runs its mirrored stage on every
        // import; the camera path on one decoded frame in
        // sixteen ("every dozen-plus frames" in plain words).
        assertTrue(answer.contains("鏡像碼"))
        assertTrue(answer.contains("相冊導入會直接試"))
        assertTrue(answer.contains("每隔十幾幀試一次"))
    }
}
