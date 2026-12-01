package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.FrameFlip
import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.100: the anti-regression drill for the floor-tile
 * false-positive fix. Two directions, both end to end through
 * the production decoder (QrCodec.decodeFromYPlane) plus the
 * production confirmation gate (ScanConfirmTracker):
 *
 *  - Texture families that mimic floor tiles / blinds must
 *    never confirm a code. (The perspective-stripe family is
 *    the one that produces raw hits — pre-fix, any raw hit
 *    WAS a report; its 160-frame run is pinned in
 *    ScanConfirmLogicTest. The families here are the static
 *    and grid-shaped ones.)
 *  - Every supported format, plus the awkward placements
 *    (sideways, mirrored, distant, off-centre), must still
 *    confirm, at exactly the frame the design card budgets:
 *    normal codes at their tier frame (1D index 2, 2D index
 *    1); sparse-cadence codes at their K-th cadence hit
 *    (sideways 1D index 8, mirrored 2D index 16).
 *
 * The sideways / mirrored pins are what the v1.0.99
 * strictly-consecutive gate failed: those codes decode only
 * on every 4th / 16th frame by DecodePlan design.
 */
class TextureFalsePositiveDrillTest {

    private val fw = 1280
    private val fh = 720

    /** Render [matrix] centred in a 1280x720 frame, micro-jittered. */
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

    /** First frame index at which the tracker confirms, or -1. */
    private fun firstConfirmation(frames: List<ByteArray>, w: Int, h: Int): Int {
        val t = ScanConfirmTracker()
        frames.forEachIndexed { i, bytes ->
            val raw = QrCodec.decodeFromYPlane(bytes, w, h, true, i.toLong())
            if (t.onFrame(raw) != null) return i
        }
        return -1
    }

    private fun jitteredFrames(matrix: BitMatrix, scale: Int, count: Int): List<ByteArray> {
        val rnd = Random(5)
        return (0 until count).map { frameWith(matrix, scale, rnd) }
    }

    // ---------- texture families: zero confirmations ----------

    private fun emissionsFor(frames: List<ByteArray>): Int {
        val t = ScanConfirmTracker()
        var emissions = 0
        frames.forEachIndexed { i, bytes ->
            val raw = QrCodec.decodeFromYPlane(bytes, fw, fh, true, i.toLong())
            if (t.onFrame(raw) != null) emissions++
        }
        return emissions
    }

    @Test
    fun staticPerspectiveStripeSetsNeverConfirm() {
        // Fixed texture parameters per set (a real floor does
        // not re-roll its geometry every frame), micro-jitter
        // only. Six sets across the parameter range that the
        // re-rolled family draws from.
        val rnd = Random(3)
        var rawHits = 0
        for ((base, growth) in listOf(
            5.5 to 0.005, 7.0 to 0.008, 8.5 to 0.004,
            10.0 to 0.011, 6.0 to 0.010, 9.0 to 0.006
        )) {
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
            val frames = (0 until 24).map {
                val shift = rnd.nextInt(-3, 4)
                ByteArray(fw * fh) { i ->
                    val col = ((i % fw) - shift + fw) % fw
                    val v = if (black[col]) 60 else 210
                    (v + ((i / fw) % 5) - 2).coerceIn(0, 255).toByte()
                }
            }
            val t = ScanConfirmTracker()
            frames.forEachIndexed { i, bytes ->
                val raw = QrCodec.decodeFromYPlane(bytes, fw, fh, true, i.toLong())
                if (raw != null) rawHits++
                assertEquals("static set base=$base confirmed a fake", null, t.onFrame(raw))
            }
        }
        // Informational only: this family is near-clean when
        // static (measured 1 raw hit in 1,440 frames); the
        // re-rolled variant in ScanConfirmLogicTest is the one
        // that must produce raw hits.
        println("static perspective sets raw hits: $rawHits")
    }

    @Test
    fun brickGridTextureNeverConfirms() {
        // Running-bond brick pattern: dark mortar lines both
        // ways, the closest synthetic cousin of floor tiles.
        val rnd = Random(9)
        for ((brickW, brickH) in listOf(160 to 80, 120 to 60, 200 to 100)) {
            val frames = (0 until 24).map {
                val shiftX = rnd.nextInt(-3, 4)
                val shiftY = rnd.nextInt(-3, 4)
                ByteArray(fw * fh) { i ->
                    val px = (i % fw) - shiftX
                    val py = (i / fw) - shiftY
                    val row = Math.floorDiv(py, brickH)
                    val mortarY = Math.floorMod(py, brickH) < 7
                    val offset = if (row % 2 == 0) 0 else brickW / 2
                    val mortarX = Math.floorMod(px + offset, brickW) < 7
                    (if (mortarX || mortarY) 90 else 205).toByte()
                }
            }
            assertEquals("brick ${brickW}x$brickH confirmed", 0, emissionsFor(frames))
        }
    }

    @Test
    fun equalWidthStripesNeverConfirm() {
        val rnd = Random(13)
        for (stripe in listOf(6, 10, 14)) {
            val frames = (0 until 24).map {
                val shift = rnd.nextInt(-3, 4)
                ByteArray(fw * fh) { i ->
                    val col = Math.floorMod((i % fw) - shift, stripe * 2)
                    (if (col < stripe) 50 else 220).toByte()
                }
            }
            assertEquals("stripes ${stripe}px confirmed", 0, emissionsFor(frames))
        }
    }

    // ---------- real codes: confirm at the budgeted frame ----------

    @Test
    fun allThirteenFormatsConfirmAtTheirTierFrame() {
        data class Case(val name: String, val matrix: BitMatrix, val scale: Int, val expected: Int)
        val cases = listOf(
            Case("QR_CODE", QrCodec.encodeQrMatrix("https://example.com/drill", size = 200), 2, 1),
            Case("DATA_MATRIX", QrCodec.encodeMatrix("DM-DRILL-1234", BarcodeFormat.DATA_MATRIX, 240, 240), 2, 1),
            Case("AZTEC", QrCodec.encodeMatrix("AZTEC-DRILL-1234", BarcodeFormat.AZTEC, 200, 200), 2, 1),
            Case("PDF_417", QrCodec.encodeMatrix("PDF417-DRILL-1234", BarcodeFormat.PDF_417, 600, 200), 1, 1),
            Case("EAN_13", QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13), 1, 2),
            Case("EAN_8", QrCodec.encodeBarcodeMatrix("12345670", BarcodeFormat.EAN_8), 1, 2),
            Case("UPC_A", QrCodec.encodeBarcodeMatrix("036000291452", BarcodeFormat.UPC_A), 1, 2),
            Case("UPC_E", QrCodec.encodeBarcodeMatrix("04210007", BarcodeFormat.UPC_E), 1, 2),
            Case("CODE_128", QrCodec.encodeBarcodeMatrix("ABC-1234", BarcodeFormat.CODE_128), 1, 2),
            Case("CODE_39", QrCodec.encodeBarcodeMatrix("CODE-39", BarcodeFormat.CODE_39), 1, 2),
            Case("CODE_93", QrCodec.encodeBarcodeMatrix("CODE93", BarcodeFormat.CODE_93), 1, 2),
            Case("ITF", QrCodec.encodeBarcodeMatrix("12345678", BarcodeFormat.ITF), 1, 2),
            Case("CODABAR", QrCodec.encodeBarcodeMatrix("A12345A", BarcodeFormat.CODABAR), 1, 2)
        )
        for (c in cases) {
            val got = firstConfirmation(jitteredFrames(c.matrix, c.scale, 6), fw, fh)
            assertEquals("${c.name} confirmation frame", c.expected, got)
        }
    }

    @Test
    fun sidewaysBarcodeConfirmsAtTheEighthFrame() {
        // Tight render, whole frame rotated: only the ROTATED
        // attempt (every 4th frame) can read it, so the three
        // hits land at 0, 4, 8 and confirmation is frame 8.
        val matrix = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        val rnd = Random(5)
        // Tight render at native size, then rotate each frame.
        val tightFrames = (0 until 12).map {
            val w = matrix.width
            val h = matrix.height
            val bytes = ByteArray(w * h) { 235.toByte() }
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) bytes[y * w + x] = 25
            }
            for (i in bytes.indices step 7) {
                val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-7, 8)
                bytes[i] = v.coerceIn(0, 255).toByte()
            }
            FrameRotation.rotateCounterClockwise(bytes, w, h)
        }
        val t = ScanConfirmTracker()
        var confirmedAt = -1
        tightFrames.forEachIndexed { i, rot ->
            val raw = QrCodec.decodeFromYPlane(rot.bytes, rot.width, rot.height, true, i.toLong())
            if (t.onFrame(raw) != null && confirmedAt < 0) confirmedAt = i
        }
        assertEquals(8, confirmedAt)
    }

    @Test
    fun mirroredDataMatrixConfirmsAtTheSixteenthFrame() {
        // The code sits centred in a full frame with a proper
        // quiet zone, and the whole frame is mirrored — a tight
        // crop without quiet zone does not decode even unmirrored,
        // which is a fixture problem, not a gate problem.
        val matrix = QrCodec.encodeMatrix("MIRROR-DM-1234", BarcodeFormat.DATA_MATRIX, 240, 240)
        val rnd = Random(5)
        val frames = (0 until 20).map {
            FrameFlip.flipHorizontal(frameWith(matrix, 2, rnd), fw, fh)
        }
        val t = ScanConfirmTracker()
        var confirmedAt = -1
        frames.forEachIndexed { i, flip ->
            val raw = QrCodec.decodeFromYPlane(flip.bytes, flip.width, flip.height, true, i.toLong())
            if (t.onFrame(raw) != null && confirmedAt < 0) confirmedAt = i
        }
        assertEquals(16, confirmedAt)
    }

    @Test
    fun distantSmallQrConfirmsAtTheSecondFrame() {
        val matrix = QrCodec.encodeQrMatrix("https://example.com/far", size = 90)
        assertEquals(1, firstConfirmation(jitteredFrames(matrix, 2, 6), fw, fh))
    }

    @Test
    fun offCentreCode128ConfirmsAtTheThirdFrame() {
        val matrix = QrCodec.encodeBarcodeMatrix("OFFCENTER-1", BarcodeFormat.CODE_128)
        val rnd = Random(5)
        val frames = (0 until 6).map {
            val bytes = ByteArray(fw * fh) { 235.toByte() }
            val ox = 80 + rnd.nextInt(-3, 4)
            val oy = 50 + rnd.nextInt(-3, 4)
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    val px = ox + x
                    val py = oy + y
                    if (px in 0 until fw && py in 0 until fh) bytes[py * fw + px] = 25
                }
            }
            for (i in bytes.indices step 7) {
                val v = (bytes[i].toInt() and 0xFF) + rnd.nextInt(-7, 8)
                bytes[i] = v.coerceIn(0, 255).toByte()
            }
            bytes
        }
        assertEquals(2, firstConfirmation(frames, fw, fh))
    }
}
