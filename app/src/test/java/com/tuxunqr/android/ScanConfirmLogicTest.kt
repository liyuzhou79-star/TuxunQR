package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.99: cross-frame confirmation. A camera hit is believed
 * only after the same (text + format) decodes repeatedly —
 * the fix for the floor-tile false-positive report (periodic
 * textures slip one-frame 1D hits past ZXing; two of the
 * three reported UPC-E numbers even pass the check digit, so
 * the decoder alone cannot keep them out).
 *
 * v1.0.100: the repeats must land on a decode cadence (gap 1,
 * or a multiple of the full-plan period, at most 64 frames).
 * Strictly consecutive frames could never confirm codes only
 * a sparse DecodePlan attempt can read (sideways barcodes hit
 * every 4th frame, mirrored Data Matrix every 16th), while a
 * plain gap tolerance confirms the texture's repeating ITF
 * fakes — the measured 1,200-frame hit log replayed below is
 * the pin. Measurements are in the v1.0.99 / v1.0.100 design
 * cards.
 */
class ScanConfirmLogicTest {

    private fun hit(text: String, format: String) = DecodedCode(text, format)

    // ---------- tier table ----------

    @Test
    fun tiersArePinnedPerFormatFamily() {
        for (f in listOf(
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
        )) {
            assertEquals("1D tier for $f", 3, ScanConfirmTracker.requiredStreak(f))
        }
        for (f in listOf("QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417")) {
            assertEquals("2D tier for $f", 2, ScanConfirmTracker.requiredStreak(f))
        }
        // Unknown / missing format takes the stricter tier.
        assertEquals(3, ScanConfirmTracker.requiredStreak("SOMETHING_ELSE"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
    }

    // ---------- frame-sequence behaviour ----------

    @Test
    fun oneDimensionalNeedsThreeConsecutiveIdenticalHits() {
        val t = ScanConfirmTracker()
        val a = hit("08913661", "UPC_E")
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(a))
        assertEquals(a, t.onFrame(a))
    }

    @Test
    fun twoDimensionalNeedsTwoConsecutiveIdenticalHits() {
        val t = ScanConfirmTracker()
        val a = hit("https://example.com", "QR_CODE")
        assertNull(t.onFrame(a))
        assertEquals(a, t.onFrame(a))
    }

    @Test
    fun aDifferentCodeRestartsTheCount() {
        val t = ScanConfirmTracker()
        val a = hit("111", "ITF")
        val b = hit("222", "ITF")
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(b)) // different code: its own count starts
        assertNull(t.onFrame(b))
        assertEquals(b, t.onFrame(b))
        // The earlier candidate does not resume where it left off.
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(a))
        assertEquals(a, t.onFrame(a))
    }

    @Test
    fun missesBetweenCadenceHitsDoNotResetTheCount() {
        // A sideways barcode only decodes on full-plan frames
        // (every 4th): hits land at 0, 4, 8 with misses between.
        // The misses must not reset the count — the gap itself
        // is what has to sit on a cadence (v1.0.100).
        val t = ScanConfirmTracker()
        val a = hit("6901234567892", "EAN_13")
        assertNull(t.onFrame(a)) // frame 0
        repeat(3) { assertNull(t.onFrame(null)) }
        assertNull(t.onFrame(a)) // frame 4: gap 4, streak 2
        repeat(3) { assertNull(t.onFrame(null)) }
        assertEquals(a, t.onFrame(a)) // frame 8: gap 4, streak 3
    }

    @Test
    fun mirroredCadenceConfirmsTwoDimensionalAtTheSecondHit() {
        // A mirrored Data Matrix only decodes on mirrored frames
        // (every 16th): hits at 0 and 16, gap 16 is a cadence gap.
        val t = ScanConfirmTracker()
        val a = hit("MIRROR-DM-1234", "DATA_MATRIX")
        assertNull(t.onFrame(a)) // frame 0
        repeat(15) { assertNull(t.onFrame(null)) }
        assertEquals(a, t.onFrame(a)) // frame 16
    }

    @Test
    fun anOffCadenceGapRestartsTheCount() {
        val t = ScanConfirmTracker()
        val a = hit("111", "ITF")
        assertNull(t.onFrame(a)) // 0: streak 1
        assertNull(t.onFrame(a)) // 1: streak 2
        assertNull(t.onFrame(null)) // 2
        assertNull(t.onFrame(a)) // 3: gap 2 — off cadence, restart at 1
        assertNull(t.onFrame(a)) // 4: gap 1, streak 2
        assertEquals(a, t.onFrame(a)) // 5: streak 3
    }

    @Test
    fun aGapBeyondTheMaxRestartsTheCount() {
        val t = ScanConfirmTracker()
        val a = hit("111", "ITF")
        assertNull(t.onFrame(a)) // 0: streak 1
        repeat(67) { assertNull(t.onFrame(null)) }
        assertNull(t.onFrame(a)) // 68: gap 68 > 64 — expired, restart at 1
        repeat(3) { assertNull(t.onFrame(null)) }
        assertNull(t.onFrame(a)) // 72: gap 4, streak 2
        repeat(3) { assertNull(t.onFrame(null)) }
        assertEquals(a, t.onFrame(a)) // 76: gap 4, streak 3
    }

    @Test
    fun cadenceGapTableIsPinned() {
        assertTrue(ScanConfirmTracker.isCadenceGap(1))
        assertTrue(ScanConfirmTracker.isCadenceGap(4))
        assertTrue(ScanConfirmTracker.isCadenceGap(8))
        assertTrue(ScanConfirmTracker.isCadenceGap(16))
        assertTrue(ScanConfirmTracker.isCadenceGap(64))
        for (bad in listOf(2L, 3L, 5L, 6L, 7L, 18L, 68L)) {
            assertTrue("gap $bad must not count", !ScanConfirmTracker.isCadenceGap(bad))
        }
    }

    @Test
    fun measuredTextureHitLogNeverConfirms() {
        // The actual raw-hit log measured in the v1.0.100
        // investigation: a perspective-stripe texture fed
        // through the production decoder for 1,200 frames
        // produced these 22 hits (frame:format:text). The
        // fakes repeat the same ITF content at irregular gaps —
        // a plain miss tolerance would confirm them (four
        // "33333333" sightings land inside 33 frames); the
        // cadence rule must not.
        val log = mapOf(
            16 to "33333333", 44 to "33333333", 136 to "3333333333",
            259 to "33333333", 331 to "33333333", 450 to "33333333",
            456 to "33333333", 477 to "3333333333", 560 to "33333333",
            563 to "3333333333", 570 to "3333333333", 603 to "3333333333",
            634 to "3333333333", 636 to "3333333333", 697 to "3333333333",
            711 to "33333333", 758 to "3333333333", 959 to "33333333",
            1001 to "33333333", 1007 to "33333333", 1025 to "33333333",
            1033 to "33333333"
        )
        val t = ScanConfirmTracker()
        var emissions = 0
        for (f in 0 until 1200) {
            val frame = log[f]?.let { hit(it, "ITF") }
            if (t.onFrame(frame) != null) emissions++
        }
        assertEquals(0, emissions)
    }

    @Test
    fun sameTextInAnotherFormatIsAnotherCandidate() {
        val t = ScanConfirmTracker()
        val asItf = hit("123456", "ITF")
        val asC128 = hit("123456", "CODE_128")
        assertNull(t.onFrame(asItf))
        assertNull(t.onFrame(asItf))
        assertNull(t.onFrame(asC128)) // format differs: restart
        assertNull(t.onFrame(asC128))
        assertEquals(asC128, t.onFrame(asC128))
    }

    @Test
    fun confirmedCodeKeepsPassingWhileItKeepsHitting() {
        val t = ScanConfirmTracker()
        val a = hit("6901234567892", "EAN_13")
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(a))
        assertEquals(a, t.onFrame(a))
        // Held in view: every further identical frame passes,
        // exactly like the pre-gate behaviour the dedup gate
        // downstream was built for.
        assertEquals(a, t.onFrame(a))
        assertEquals(a, t.onFrame(a))
        // A blink out and back at an off-cadence gap restarts
        // the count like any other off-cadence hit (v1.0.100):
        // one null, then the hit lands 2 frames after the last.
        assertNull(t.onFrame(null))
        assertNull(t.onFrame(a)) // gap 2: restart at 1
        assertNull(t.onFrame(a)) // gap 1: streak 2
        assertEquals(a, t.onFrame(a)) // streak 3 again
    }

    @Test
    fun resetForgetsTheCandidate() {
        val t = ScanConfirmTracker()
        val a = hit("123456", "CODE_39")
        assertNull(t.onFrame(a))
        assertNull(t.onFrame(a))
        t.reset()
        assertEquals(0, t.currentStreak)
        assertNull(t.onFrame(a))
    }

    @Test
    fun sporadicFakesNeverConfirm() {
        // The report's shape: fake hits with ever-changing
        // content sprinkled into miss frames. None may pass.
        val t = ScanConfirmTracker()
        val fakes = listOf(
            hit("08913661", "UPC_E"), hit("18781182", "UPC_E"),
            hit("33333333", "ITF"), hit("08787222", "UPC_E"),
            hit("55555555", "ITF")
        )
        var emissions = 0
        repeat(40) { i ->
            val frame = if (i % 3 == 0) fakes[i / 3 % fakes.size] else null
            if (t.onFrame(frame) != null) emissions++
        }
        assertEquals(0, emissions)
    }

    // ---------- production chain, end to end ----------

    private fun frameWith(matrix: BitMatrix, scale: Int, rnd: Random): ByteArray {
        val w = 1280
        val h = 720
        val cw = matrix.width * scale
        val ch = matrix.height * scale
        val ox = (w - cw) / 2 + rnd.nextInt(-3, 4)
        val oy = (h - ch) / 2 + rnd.nextInt(-3, 4)
        val bytes = ByteArray(w * h) { 235.toByte() }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) for (dx in 0 until scale) {
                val px = ox + x * scale + dx
                val py = oy + y * scale + dy
                if (px in 0 until w && py in 0 until h) bytes[py * w + px] = 25
            }
        }
        for (i in bytes.indices step 7) {
            val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-7, 8)
            bytes[i] = v.coerceIn(0, 255).toByte()
        }
        return bytes
    }

    /** First frame index at which the tracker emits, or -1. */
    private fun firstEmissionFrame(matrix: BitMatrix, scale: Int, frames: Int): Int {
        val t = ScanConfirmTracker()
        val rnd = Random(5)
        repeat(frames) { f ->
            val bytes = frameWith(matrix, scale, rnd)
            val raw = QrCodec.decodeFromYPlane(bytes, 1280, 720, true, f.toLong())
            if (t.onFrame(raw) != null) return f
        }
        return -1
    }

    @Test
    fun realBarcodeConfirmsOnTheThirdFrame() {
        val matrix = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        assertEquals(2, firstEmissionFrame(matrix, scale = 1, frames = 8))
    }

    @Test
    fun realQrConfirmsOnTheSecondFrame() {
        val matrix = QrCodec.encodeQrMatrix("https://example.com/confirm", size = 200)
        assertEquals(1, firstEmissionFrame(matrix, scale = 2, frames = 8))
    }

    @Test
    fun perspectiveStripeTextureNeverConfirms() {
        // The texture family that produced raw hits in the
        // v1.0.99 investigation (bars widening slowly, like
        // tiles receding), parameters re-rolled per frame. The
        // raw stream must contain hits for this to mean
        // anything — and the tracker must still emit nothing.
        val rnd = Random(7)
        val t = ScanConfirmTracker()
        var rawHits = 0
        var emissions = 0
        repeat(160) { f ->
            val dark = rnd.nextInt(35, 116)
            val light = rnd.nextInt(165, 256)
            val base = rnd.nextDouble(5.0, 11.0)
            val growth = rnd.nextDouble(0.004, 0.012)
            rnd.nextDouble(0.0, 20.0) // phase draw, kept for seed parity with the drill
            val black = BooleanArray(1280)
            var x = 0
            var state = false
            while (x < 1280) {
                val p = base * (1.0 + growth * x)
                val len = maxOf(1, (p / 2).toInt())
                for (k in 0 until len) {
                    if (x < 1280) black[x] = state
                    x++
                }
                state = !state
            }
            val bytes = ByteArray(1280 * 720) { i ->
                val v = if (black[i % 1280]) dark else light
                (v + ((i / 1280) % 5) - 2).coerceIn(0, 255).toByte()
            }
            val raw = QrCodec.decodeFromYPlane(bytes, 1280, 720, true, f.toLong())
            if (raw != null) rawHits++
            if (t.onFrame(raw) != null) emissions++
        }
        assertTrue("texture produced no raw hits; drill is vacuous", rawHits > 0)
        assertEquals(0, emissions)
    }
}
