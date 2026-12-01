package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.tuxunqr.android.qr.CenterCropLogic
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.PowerSaveThrottle
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.87: the decode-plan drill. Every DecodePlan attempt gets a
 * synthetic frame that only that attempt can decode, on both the
 * camera byte path (QrCodec.decodeFromYPlane — the production
 * sequence itself since this version, not a replica) and the
 * pixel path (QrCodec.decodeFromPixels).
 *
 * Findings this drill pins:
 * - NORMAL / ROTATED / INVERTED on the byte path: true runs,
 *   with only-that-attempt constructions.
 * - The pixel path's GlobalHistogram attempt: true run (a
 *   low-contrast code Hybrid cannot read).
 * - The pixel path had NO rotated and NO centre-crop attempt
 *   before this version — a sideways barcode photo returned
 *   null. Fixed in decodeFromPixels; pinned below.
 * - CENTER_CROP attribution: on clean synthetic frames ZXing's
 *   TRY_HARDER full-frame decode is too strong to construct a
 *   "full frame misses, only the crop hits" case (six
 *   constructions tried, all decoded full-frame first — see the
 *   v1.0.87 design card). The crop is therefore pinned at source
 *   level (the cropped source decodes the centred small code)
 *   and at sequence level (a full-plan frame returns it).
 */
class DecodePlanDrillTest {

    // ---------- fixtures ----------

    /** Render a matrix as a tightly packed Y plane at [scale]. */
    private fun matrixToY(
        matrix: com.google.zxing.common.BitMatrix, scale: Int
    ): Triple<ByteArray, Int, Int> {
        val w = matrix.width * scale
        val h = matrix.height * scale
        val bytes = ByteArray(w * h) { -1 }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                bytes[(y * scale + dy) * w + x * scale + dx] = 0
            }
        }
        return Triple(bytes, w, h)
    }

    private fun invert(bytes: ByteArray): ByteArray =
        ByteArray(bytes.size) { (255 - (bytes[it].toInt() and 0xFF)).toByte() }

    private fun bytesToPixels(bytes: ByteArray): IntArray =
        IntArray(bytes.size) {
            val v = bytes[it].toInt() and 0xFF
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }

    private fun eanY(scale: Int = 3): Triple<ByteArray, Int, Int> =
        matrixToY(QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13), scale)

    private fun qrY(text: String, size: Int = 240, scale: Int = 2): Triple<ByteArray, Int, Int> =
        matrixToY(QrCodec.encodeQrMatrix(text, size = size), scale)

    /** A small QR centred in a 1280x720 white frame (Y bytes). */
    private fun centeredSmallCodeFrame(text: String): ByteArray {
        val matrix = QrCodec.encodeQrMatrix(text, size = 90)
        val scale = 2
        val fw = 1280
        val fh = 720
        val frame = ByteArray(fw * fh) { -1 }
        val cw = matrix.width * scale
        val ch = matrix.height * scale
        val ox = (fw - cw) / 2
        val oy = (fh - ch) / 2
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                frame[(oy + y * scale + dy) * fw + ox + x * scale + dx] = 0
            }
        }
        return frame
    }

    // ---------- camera byte path ----------

    @Test
    fun normalAttemptDecodesUprightBarcodeOnAnOrdinaryFrame() {
        val (bytes, w, h) = eanY()
        // frameIndex 1 is an ordinary frame: NORMAL + INVERTED only.
        val hit = QrCodec.decodeFromYPlane(bytes, w, h, tryInverted = true, frameIndex = 1)
        assertNotNull(hit)
        assertEquals("6901234567892", hit!!.text)
        assertEquals("EAN_13", hit.format)
    }

    @Test
    fun rotatedAttemptDecodesSidewaysBarcodeOnlyOnFullPlanFrames() {
        val (upright, w, h) = eanY()
        val sideways = FrameRotation.rotateCounterClockwise(upright, w, h)
        // Ordinary frame: NORMAL and INVERTED both face a sideways
        // 1D barcode and cannot read it — the gate is real.
        assertNull(
            QrCodec.decodeFromYPlane(
                sideways.bytes, sideways.width, sideways.height,
                tryInverted = true, frameIndex = 1
            )
        )
        // Full-plan frames run ROTATED and read it.
        for (idx in listOf(0L, 4L, 8L)) {
            val hit = QrCodec.decodeFromYPlane(
                sideways.bytes, sideways.width, sideways.height,
                tryInverted = true, frameIndex = idx
            )
            assertNotNull("full-plan frame $idx must decode the sideways barcode", hit)
            assertEquals("6901234567892", hit!!.text)
        }
    }

    @Test
    fun invertedAttemptDecodesWhiteOnBlackQrAndNothingElseRescuesIt() {
        val (upright, w, h) = qrY("https://example.com/inv")
        val inverted = invert(upright)
        val hit = QrCodec.decodeFromYPlane(inverted, w, h, tryInverted = true, frameIndex = 1)
        assertNotNull(hit)
        assertEquals("https://example.com/inv", hit!!.text)
        // With inverted recognition off, no other attempt may
        // rescue a white-on-black code — not even on a full-plan
        // frame (ROTATED spins it, CENTER_CROP's inverted
        // sub-pass follows the same switch).
        assertNull(QrCodec.decodeFromYPlane(inverted, w, h, tryInverted = false, frameIndex = 1))
        assertNull(QrCodec.decodeFromYPlane(inverted, w, h, tryInverted = false, frameIndex = 4))
    }

    @Test
    fun centerCropPassDecodesTheCenteredSmallCode() {
        val text = "https://example.com/far"
        val frame = centeredSmallCodeFrame(text)
        // Source level: the cropped source on its own decodes the
        // centred small code (the v1.0.31 pin, smaller fixture).
        val rect = CenterCropLogic.centerRect(1280, 720)
        val cropSource = PlanarYUVLuminanceSource(
            frame, 1280, 720, rect.left, rect.top, rect.width, rect.height, false
        )
        val reader = MultiFormatReader().apply {
            setHints(mapOf(DecodeHintType.TRY_HARDER to true))
        }
        val fromCrop = try {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(cropSource))).text
        } finally {
            reader.reset()
        }
        assertEquals(text, fromCrop)
        // Sequence level: a full-plan frame returns the code
        // through the production attempt sequence.
        val hit = QrCodec.decodeFromYPlane(frame, 1280, 720, tryInverted = true, frameIndex = 4)
        assertNotNull(hit)
        assertEquals(text, hit!!.text)
        // The crop's inverted sub-pass: an inverted centred small
        // code also comes back on a full-plan frame.
        val invHit = QrCodec.decodeFromYPlane(
            invert(frame), 1280, 720, tryInverted = true, frameIndex = 4
        )
        assertNotNull(invHit)
        assertEquals(text, invHit!!.text)
    }

    // ---------- pixel path ----------

    @Test
    fun pixelHybridAttemptDecodesUprightQr() {
        val (bytes, w, h) = qrY("https://example.com/plain")
        val hit = QrCodec.decodeFromPixels(bytesToPixels(bytes), w, h)
        assertNotNull(hit)
        assertEquals("https://example.com/plain", hit!!.text)
    }

    @Test
    fun pixelGlobalHistogramAttemptDecodesLowContrastQr() {
        // Modules at luminance 110 on a 150 background: Hybrid's
        // local thresholds give up, the global histogram reads it.
        val matrix = QrCodec.encodeQrMatrix("https://example.com/contrast", size = 240)
        val pixels = IntArray(matrix.width * matrix.height) { i ->
            val v = if (matrix[i % matrix.width, i / matrix.width]) 110 else 150
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        // Attribution: a Hybrid-only read of the same image fails.
        val hybridOnly = try {
            val reader = MultiFormatReader().apply {
                setHints(mapOf(DecodeHintType.TRY_HARDER to true))
            }
            try {
                reader.decodeWithState(
                    BinaryBitmap(HybridBinarizer(RGBLuminanceSource(matrix.width, matrix.height, pixels)))
                ).text
            } finally {
                reader.reset()
            }
        } catch (e: Exception) {
            null
        }
        assertNull("the low-contrast fixture must defeat Hybrid alone", hybridOnly)
        val hit = QrCodec.decodeFromPixels(pixels, matrix.width, matrix.height)
        assertNotNull(hit)
        assertEquals("https://example.com/contrast", hit!!.text)
    }

    @Test
    fun pixelInvertedAttemptDecodesWhiteOnBlackQr() {
        val (upright, w, h) = qrY("https://example.com/inv")
        val hit = QrCodec.decodeFromPixels(bytesToPixels(invert(upright)), w, h)
        assertNotNull(hit)
        assertEquals("https://example.com/inv", hit!!.text)
    }

    @Test
    fun pixelRotatedAttemptDecodesSidewaysBarcodePhoto() {
        // The v1.0.87 fix: before it, this returned null — the
        // pixel path had no rotated attempt at all.
        val (upright, w, h) = eanY()
        val sideways = FrameRotation.rotateCounterClockwise(upright, w, h)
        val hit = QrCodec.decodeFromPixels(
            bytesToPixels(sideways.bytes), sideways.width, sideways.height
        )
        assertNotNull(hit)
        assertEquals("6901234567892", hit!!.text)
        assertEquals("EAN_13", hit.format)
    }

    @Test
    fun pixelCenterCropPassDecodesCenteredSmallCode() {
        val text = "https://example.com/far"
        val frame = centeredSmallCodeFrame(text)
        val hit = QrCodec.decodeFromPixels(bytesToPixels(frame), 1280, 720)
        assertNotNull(hit)
        assertEquals(text, hit!!.text)
    }

    // ---------- power-save composition ----------

    /**
     * ScanScreen's wiring composed with a fake clock: frames only
     * earn a frameIndex after passing the throttle, so DecodePlan's
     * full-plan cadence counts real decode attempts, not wall
     * frames; and once idle tiers kick in, attempts space out to
     * the tier intervals.
     */
    @Test
    fun throttleGatesFramesAndFullPlanCountsAttemptsNotWallFrames() {
        val throttle = PowerSaveThrottle()
        var frameCounter = 0L
        val attemptTimes = mutableListOf<Long>()
        val fullPlanAttemptIndices = mutableListOf<Long>()
        var t = 0L
        while (t <= 70_000L) {
            if (throttle.shouldDecode(t)) {
                val idx = frameCounter++
                attemptTimes.add(t)
                if (DecodePlan.Attempt.ROTATED in DecodePlan.attemptsFor(idx, tryInverted = true)) {
                    fullPlanAttemptIndices.add(idx)
                }
            }
            t += 33L // ~30 fps wall frames
        }
        // The throttle really gated: far fewer attempts than frames.
        assertTrue(attemptTimes.size < 70_000L / 33L)
        // Full plan lands exactly on attempt indices 0, 4, 8, ...
        assertTrue(fullPlanAttemptIndices.isNotEmpty())
        assertTrue(fullPlanAttemptIndices.all { it % DecodePlan.FULL_PLAN_EVERY == 0L })
        assertEquals(
            (attemptTimes.size + DecodePlan.FULL_PLAN_EVERY - 1) / DecodePlan.FULL_PLAN_EVERY,
            fullPlanAttemptIndices.size.toLong()
        )
        // Deep in tier 3 (idle > 60 s) attempts are >= 1000 ms apart.
        val lateGaps = attemptTimes.filter { it >= 60_000L }.zipWithNext { a, b -> b - a }
        assertTrue(lateGaps.isNotEmpty())
        assertTrue("tier-3 gaps must be >= 1000 ms: $lateGaps", lateGaps.all { it >= 1_000L })
    }
}
