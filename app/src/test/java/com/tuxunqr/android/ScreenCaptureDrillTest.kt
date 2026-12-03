package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Test

/**
 * The degradation lab for the forty-fourth batch (v1.0.134
 * screen-capture drill, v1.0.135 print drill, v1.0.136 gate):
 * hand-written pixel-level degradation operators plus the
 * shared measurement protocol. One implementation, used by all
 * three drill tests — no hand-copied forks.
 *
 * Base frames follow the standing drill口径: 1280x720 gray,
 * background 235, ink 25, the code centred with ±3 px jitter,
 * every 7th pixel ±7 of speckle. Camera cells run 14 frames
 * through the production [QrCodec.decodeFromYPlane] plus the
 * production [ScanConfirmTracker]; pixel cells run 4 of those
 * frames as stills through the production
 * [QrCodec.decodeFromPixels]. The local loop has no zxing-cpp
 * (inert stub), so every number here is the Java fallback
 * chain — the floor of what production does, as with every
 * drill since v1.0.87.
 */
internal object DegradationLab {

    const val FW = 1280
    const val FH = 720
    const val BG = 235
    const val INK = 25

    const val QR_TEXT = "https://example.com/drill/screen?tx=SCR134&amt=123.45"
    const val EAN_TEXT = "6901234567892"
    const val C128_TEXT = "SCR-DRILL-134"
    const val DM_TEXT = "DataMatrix drill 134"

    /** One sample code: its format name and its raster. */
    class Sample(val format: String, val text: String, val matrix: BitMatrix, val scale: Int)

    fun samples(): List<Sample> = listOf(
        Sample("QR_CODE", QR_TEXT, QrCodec.encodeQrMatrix(QR_TEXT, size = 99), 5),
        Sample("EAN_13", EAN_TEXT, QrCodec.encodeBarcodeMatrix(EAN_TEXT, BarcodeFormat.EAN_13), 1),
        Sample("CODE_128", C128_TEXT, QrCodec.encodeBarcodeMatrix(C128_TEXT, BarcodeFormat.CODE_128), 1),
        Sample("DATA_MATRIX", DM_TEXT, QrCodec.encodeMatrix(DM_TEXT, BarcodeFormat.DATA_MATRIX, 480, 480), 1)
    )

    /** A clean gray frame (IntArray 0..255) with [matrix] blitted centred. */
    fun cleanFrame(matrix: BitMatrix, scale: Int, rnd: Random): IntArray {
        val g = IntArray(FW * FH) { BG }
        val cw = matrix.width * scale
        val ch = matrix.height * scale
        val ox = (FW - cw) / 2 + rnd.nextInt(-3, 4)
        val oy = (FH - ch) / 2 + rnd.nextInt(-3, 4)
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (!matrix[x, y]) continue
            for (dy in 0 until scale) for (dx in 0 until scale) {
                val px = ox + x * scale + dx
                val py = oy + y * scale + dy
                if (px in 0 until FW && py in 0 until FH) g[py * FW + px] = INK
            }
        }
        speckle(g, rnd)
        return g
    }

    /**
     * A clean frame whose code is keystone-warped: the top edge
     * is compressed to [topScale] of the bottom width (shooting
     * a screen or page from below/above). The code is rendered
     * into a 3x supersampled plane first, then inverse-mapped
     * with bilinear sampling, so edges stay smooth like a real
     * photograph instead of blocky like a nearest resample.
     */
    fun warpedFrame(matrix: BitMatrix, scale: Int, topScale: Double, rnd: Random): IntArray {
        val ss = 3
        val pw = matrix.width * ss
        val ph = matrix.height * ss
        val plane = IntArray(pw * ph) { BG }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (!matrix[x, y]) continue
            for (dy in 0 until ss) for (dx in 0 until ss) {
                plane[(y * ss + dy) * pw + (x * ss + dx)] = INK
            }
        }
        val g = IntArray(FW * FH) { BG }
        val w = matrix.width * scale
        val h = matrix.height * scale
        val cx = FW / 2.0 + rnd.nextInt(-3, 4)
        val top = (FH - h) / 2.0 + rnd.nextInt(-3, 4)
        for (yy in 0 until h) {
            val v = yy.toDouble() / h
            val halfW = (w / 2.0) * (topScale + (1.0 - topScale) * v)
            val rowY = top + yy
            if (rowY < 0 || rowY >= FH) continue
            for (xx in 0 until (halfW * 2).toInt()) {
                val u = xx.toDouble() / (halfW * 2)
                val px = (cx - halfW + xx).toInt()
                if (px < 0 || px >= FW) continue
                g[rowY.toInt() * FW + px] = bilinear(plane, pw, ph, u * pw, v * ph)
            }
        }
        speckle(g, rnd)
        return g
    }

    private fun bilinear(plane: IntArray, pw: Int, ph: Int, sx: Double, sy: Double): Int {
        val x0 = sx.toInt().coerceIn(0, pw - 2)
        val y0 = sy.toInt().coerceIn(0, ph - 2)
        val fx = (sx - x0).coerceIn(0.0, 1.0)
        val fy = (sy - y0).coerceIn(0.0, 1.0)
        val a = plane[y0 * pw + x0]
        val b = plane[y0 * pw + x0 + 1]
        val c = plane[(y0 + 1) * pw + x0]
        val d = plane[(y0 + 1) * pw + x0 + 1]
        val top = a + (b - a) * fx
        val bot = c + (d - c) * fx
        return (top + (bot - top) * fy).toInt().coerceIn(0, 255)
    }

    private fun speckle(g: IntArray, rnd: Random) {
        var i = 0
        while (i < g.size) {
            g[i] = (g[i] + rnd.nextInt(-7, 8)).coerceIn(0, 255)
            i += 7
        }
    }

    fun toBytes(g: IntArray): ByteArray = ByteArray(g.size) { g[it].toByte() }

    fun toArgb(g: IntArray): IntArray = IntArray(g.size) {
        val v = g[it]
        (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }

    // ---------- screen-capture degradations ----------

    /** Refresh banding: horizontal multiplicative sine bands. */
    fun banding(src: IntArray, w: Int, h: Int, amp: Double, period: Double, phase: Double): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until h) {
            val f = 1.0 + amp * sin(2.0 * Math.PI * y / period + phase)
            for (x in 0 until w) {
                out[y * w + x] = (src[y * w + x] * f).toInt().coerceIn(0, 255)
            }
        }
        return out
    }

    /** Moiré: a fine diagonal grating beating against the modules. */
    fun moire(src: IntArray, w: Int, h: Int, amp: Double, period: Double): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            val f = 1.0 + amp * sin(2.0 * Math.PI * (x + y) / period)
            out[y * w + x] = (src[y * w + x] * f).toInt().coerceIn(0, 255)
        }
        return out
    }

    /** Glare: light added from the top-left corner, lifting blacks most. */
    fun glare(src: IntArray, w: Int, h: Int, g: Double): IntArray {
        val out = IntArray(src.size)
        val maxD = sqrt((w * w + h * h).toDouble())
        for (y in 0 until h) for (x in 0 until w) {
            val d = sqrt((x * x + y * y).toDouble()) / maxD
            val add = g * 255.0 * (1.0 - d) * (1.0 - d)
            val v = src[y * w + x]
            out[y * w + x] = (v + add * (1.0 - v / 255.0)).toInt().coerceIn(0, 255)
        }
        return out
    }

    /**
     * Low light (v1.0.152): multiplicative dimming by [f] plus
     * fresh per-pixel sensor noise of amplitude [noise] — the
     * caller passes a per-frame Random so every frame's noise
     * differs, like a real sensor's.
     */
    fun darken(src: IntArray, f: Double, noise: Int, rnd: Random): IntArray {
        val out = IntArray(src.size)
        for (i in src.indices) {
            var v = (src[i] * f).toInt()
            if (noise > 0) v += rnd.nextInt(-noise, noise + 1)
            out[i] = v.coerceIn(0, 255)
        }
        return out
    }

    /** Contrast crush: black point raised, white point lowered. */
    fun crush(src: IntArray, lo: Int, hi: Int): IntArray {
        val out = IntArray(src.size)
        for (i in src.indices) {
            out[i] = lo + (hi - lo) * src[i] / 255
        }
        return out
    }

    // ---------- print degradations ----------

    /** Ink bleed: a 3x3 blur, then everything pushed darker. */
    fun bleed(src: IntArray, w: Int, h: Int, sub: Int): IntArray {
        val blurred = boxBlur3(src, w, h)
        val out = IntArray(src.size)
        for (i in src.indices) out[i] = (blurred[i] - sub).coerceIn(0, 255)
        return out
    }

    /** Low-resolution print: box-downsample by [d], nearest back up. */
    fun lowDpi(src: IntArray, w: Int, h: Int, d: Int): IntArray {
        val sw = w / d
        val sh = h / d
        val small = IntArray(sw * sh)
        for (y in 0 until sh) for (x in 0 until sw) {
            var sum = 0
            for (dy in 0 until d) for (dx in 0 until d) {
                sum += src[(y * d + dy) * w + (x * d + dx)]
            }
            small[y * sw + x] = sum / (d * d)
        }
        val out = IntArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            val sy = (y / d).coerceAtMost(sh - 1)
            val sx = (x / d).coerceAtMost(sw - 1)
            out[y * w + x] = small[sy * sw + sx]
        }
        return out
    }

    /** Paper shadow: a smooth multiplicative falloff left to right. */
    fun paperShadow(src: IntArray, w: Int, h: Int, s: Double): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            val t = x.toDouble() / w
            val smooth = t * t * (3.0 - 2.0 * t)
            val f = 1.0 - s * smooth
            out[y * w + x] = (src[y * w + x] * f).toInt().coerceIn(0, 255)
        }
        return out
    }

    /** A crease: a bright slanted band whose blacks are lifted. */
    fun crease(src: IntArray, w: Int, h: Int, c: Double, widthPx: Double): IntArray {
        val out = IntArray(src.size)
        val cx = w / 2.0
        val cy = h / 2.0
        // Band direction ~70 degrees; the normal is (cos, sin) of 20.
        val nx = 0.94
        val ny = 0.34
        for (y in 0 until h) for (x in 0 until w) {
            val dist = (x - cx) * nx + (y - cy) * ny
            val prof = exp(-(dist * dist) / (widthPx * widthPx))
            val v = src[y * w + x]
            out[y * w + x] = (v + c * 255.0 * prof * (1.0 - v / 255.0)).toInt().coerceIn(0, 255)
        }
        return out
    }

    fun boxBlur3(src: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            var sum = 0
            var n = 0
            for (dy in -1..1) for (dx in -1..1) {
                val xx = x + dx
                val yy = y + dy
                if (xx in 0 until w && yy in 0 until h) {
                    sum += src[yy * w + xx]
                    n++
                }
            }
            out[y * w + x] = sum / n
        }
        return out
    }

    // ---------- measurement protocol ----------

    class CellResult(val confirmedAt: Int, val rawHits: Int, val pixelHits: Int)

    /**
     * Run one degradation cell: [frames] builds the 14 camera
     * frames (index given for phase-animated degradations);
     * stills are frames 0..3. Returns confirmation frame (-1 =
     * never), raw decode hits out of 14, pixel hits out of 4.
     */
    fun measure(frames: (Int) -> IntArray): CellResult {
        val tracker = ScanConfirmTracker()
        var confirmedAt = -1
        var rawHits = 0
        var pixelHits = 0
        for (i in 0 until 14) {
            val frame = frames(i)
            val hit = QrCodec.decodeFromYPlane(toBytes(frame), FW, FH, true, i.toLong())
            if (hit != null) rawHits++
            if (confirmedAt < 0 && tracker.onFrame(hit) != null) confirmedAt = i
            if (i < 4) {
                if (QrCodec.decodeFromPixels(toArgb(frame), FW, FH) != null) pixelHits++
            }
        }
        return CellResult(confirmedAt, rawHits, pixelHits)
    }

    /** The same cell for a noise code still (pixel route only). */
    fun measureNoiseStill(still: IntArray, side: Int): Boolean =
        NoiseCode.decodeFromPixels(still, side, side) != null

    /**
     * The noise camera route, geometrically what
     * QrAndroid.noiseFromYPlane does: centre square of the
     * frame, stepped down to at most 720 px, into the production
     * sampler.
     */
    fun noiseCameraRoute(frame: IntArray): Boolean {
        val side = minOf(FW, FH)
        val xOff = (FW - side) / 2
        val yOff = (FH - side) / 2
        var step = 1
        while (side / step > 720) step++
        val outSide = side / step
        val gray = IntArray(outSide * outSide)
        for (y in 0 until outSide) for (x in 0 until outSide) {
            gray[y * outSide + x] = frame[(yOff + y * step) * FW + (xOff + x * step)]
        }
        return NoiseCode.decodeFromPixels(gray, outSide, outSide) != null
    }

    /** A rendered noise-code still (gray, square) for [payload]. */
    fun noiseStill(payload: ByteArray, modulePx: Int = 12): Pair<IntArray, Int> {
        val grid = NoiseCode.encode(payload, false)
            ?: error("payload does not fit any noise grid")
        val (px, side) = NoiseCode.renderToPixels(grid, modulePx)
        return px to side
    }

    /** Embed a square gray still centred in a clean camera frame. */
    fun embedInFrame(still: IntArray, side: Int, rnd: Random): IntArray {
        val g = IntArray(FW * FH) { BG }
        val ox = (FW - side) / 2 + rnd.nextInt(-3, 4)
        val oy = (FH - side) / 2 + rnd.nextInt(-3, 4)
        for (y in 0 until side) for (x in 0 until side) {
            val px = ox + x
            val py = oy + y
            if (px in 0 until FW && py in 0 until FH) g[py * FW + px] = still[y * side + x]
        }
        return g
    }

    /** Degrade a square still with a frame operator, centred-square aware. */
    fun degradeStill(
        still: IntArray, side: Int, op: (IntArray, Int, Int) -> IntArray
    ): IntArray = op(still, side, side)
}

/**
 * v1.0.134: the screen-capture degradation drill. Synthetic
 * photographs of screens — refresh banding, moire, glare,
 * contrast crush, keystone perspective — run end to end
 * through the production decode chains (see [DegradationLab]
 * for the protocol). Every cell's expectation below is a
 * measured number from the batch-44 bench, pinned exactly
 * (fixed seeds make the grid deterministic); a cell that
 * improves or regresses must be re-measured and re-pinned
 * consciously, never silently.
 *
 * What the measurements say (Java fallback chain; production
 * also runs zxing-cpp first, which is stronger — these are
 * floors, not ceilings):
 * - Banding, glare and crush are non-events at all three
 *   strengths for all four codes.
 * - Moire is the screen killer: L3 (amp 0.45) defeats both
 *   1D codes outright, L2/L3 defeat Data Matrix. The v1.0.134
 *   reinforcement (GlobalHistogram + half-size + blurred
 *   half-size looks on full-plan frames) rescues DM at L1
 *   (was: never) and QR at L3 (was: never; now confirmed on
 *   the blurred half-size look's sparse cadence hits).
 * - Keystone perspective has a cliff for QR between top
 *   scale 0.88 and 0.85 in this geometry; the levels are
 *   calibrated around it (0.92 / 0.86 / 0.78). At 0.78 the
 *   Java QR detector gives up entirely — a known shortcoming
 *   of the fallback chain, recorded, not hidden. 1D codes
 *   read all three levels. Data Matrix read all three until
 *   v1.0.197, when its render went from the writer's
 *   rectangular symbol to a square symbol with a quiet zone
 *   (the saved-image round trip needed it — the old render
 *   was unreadable by this same chain at any save size);
 *   since then DM reads L1/L2 and gives up at 0.78 too, on
 *   this chain only (production runs zxing-cpp first).
 * - The noise code (last test) shrugs off banding, moire and
 *   crush at every strength and only falls to the heaviest
 *   glare, which lifts its blacks past the sampler's reach.
 */
class ScreenCaptureDrillTest {

    private val failures = mutableListOf<String>()

    private fun expect(label: String, actual: Any, expected: Any) {
        if (actual != expected) failures.add("$label: expected $expected, got $actual")
    }

    private fun expectAtLeast(label: String, actual: Int, floor: Int) {
        if (actual < floor) failures.add("$label: expected >= $floor, got $actual")
    }

    private fun finish() {
        if (failures.isNotEmpty()) {
            throw AssertionError(failures.joinToString("\n"))
        }
    }

    /** One cell, built exactly as the bench builds it. */
    private fun cell(
        sample: DegradationLab.Sample,
        levelIdx: Int,
        frameFn: (DegradationLab.Sample, Int, Random) -> IntArray
    ): DegradationLab.CellResult {
        val rnd = Random(1000 + levelIdx * 77 + sample.format.hashCode())
        return DegradationLab.measure { i -> frameFn(sample, i, rnd) }
    }

    @Test
    fun bandingConfirmsEverywhere() {
        val amps = listOf(0.10, 0.20, 0.32)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(2, 2, 2),
            "CODE_128" to listOf(2, 2, 2),
            "DATA_MATRIX" to listOf(1, 1, 1)
        )
        for (s in DegradationLab.samples()) {
            amps.forEachIndexed { li, amp ->
                val r = cell(s, li) { smp, i, rnd ->
                    DegradationLab.banding(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, amp, 110.0, i * 0.7
                    )
                }
                expect("banding ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("banding ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun moireIsTheScreenKiller() {
        val amps = listOf(0.15, 0.30, 0.45)
        // -1 = never confirmed within 14 frames (known shortcoming
        // cells included); DM L1 = 4 is the v1.0.134 rescue pin
        // (GlobalHistogram look lands on full-plan frames only).
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 5, 12),
            "EAN_13" to listOf(2, 2, -1),
            "CODE_128" to listOf(2, 2, -1),
            "DATA_MATRIX" to listOf(4, -1, -1)
        )
        val pixel = mapOf(
            "QR_CODE" to listOf(4, 4, 0),
            "EAN_13" to listOf(4, 4, 0),
            "CODE_128" to listOf(4, 4, 0),
            // v1.0.197: one still now reads at L2 (was 0) after
            // the DM render went square with a quiet zone; the
            // confirm column is unchanged (still never).
            "DATA_MATRIX" to listOf(4, 1, 0)
        )
        for (s in DegradationLab.samples()) {
            amps.forEachIndexed { li, amp ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.moire(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, amp, 22.0
                    )
                }
                expect("moire ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("moire ${s.format} L${li + 1} pixel", r.pixelHits, pixel.getValue(s.format)[li])
            }
        }
        finish()
    }

    @Test
    fun glareConfirmsEverywhere() {
        val gs = listOf(0.30, 0.55, 0.80)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(2, 2, 2),
            "CODE_128" to listOf(2, 2, 2),
            "DATA_MATRIX" to listOf(1, 1, 1)
        )
        for (s in DegradationLab.samples()) {
            gs.forEachIndexed { li, g ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.glare(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, g
                    )
                }
                expect("glare ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("glare ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun crushConfirmsEverywhere() {
        val levels = listOf(35 to 220, 60 to 200, 85 to 180)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(2, 2, 2),
            "CODE_128" to listOf(2, 2, 2),
            // v1.0.197: DM L3 confirms on frame 4 now (was 1)
            // after the render went square with a quiet zone.
            "DATA_MATRIX" to listOf(1, 1, 4)
        )
        for (s in DegradationLab.samples()) {
            levels.forEachIndexed { li, (lo, hi) ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.crush(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd), lo, hi
                    )
                }
                expect("crush ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("crush ${s.format} L${li + 1} pixel", r.pixelHits, 4)
                if (s.format == "DATA_MATRIX" && li == 2) {
                    // The one cell the plain Hybrid look only
                    // half-reads (measured raw 9/14 before the
                    // reinforcement, 10/14 after; 5/14 since
                    // v1.0.197, when the render went square with
                    // a quiet zone — still confirms, on frame 4).
                    expectAtLeast("crush DM L3 raw", r.rawHits, 5)
                }
            }
        }
        finish()
    }

    @Test
    fun perspectiveHasAQrCliff() {
        val ks = listOf(0.92, 0.86, 0.78)
        // QR L2 confirmed at 12 under the v1.0.134 look set; the
        // v1.0.135 flat-field/blur looks read the keystoned code
        // earlier (frame 4) — an improvement, re-measured on the
        // bench and re-pinned consciously, per drill discipline.
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 4, -1),
            "EAN_13" to listOf(2, 2, 2),
            "CODE_128" to listOf(2, 2, 2),
            // v1.0.197: DM gives up at L3 (0.78) since the render
            // went square with a quiet zone (the saved-image
            // round trip needed it); L1/L2 unchanged.
            "DATA_MATRIX" to listOf(1, 1, -1)
        )
        val pixel = mapOf(
            "QR_CODE" to listOf(4, 3, 0),
            "EAN_13" to listOf(4, 4, 4),
            "CODE_128" to listOf(4, 4, 4),
            "DATA_MATRIX" to listOf(4, 4, 0)
        )
        for (s in DegradationLab.samples()) {
            ks.forEachIndexed { li, k ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.warpedFrame(smp.matrix, smp.scale, k, rnd)
                }
                expect("persp ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("persp ${s.format} L${li + 1} pixel", r.pixelHits, pixel.getValue(s.format)[li])
            }
        }
        finish()
    }

    @Test
    fun noiseCodeUnderScreenDegradations() {
        val payload = ("NOISE-DEG-134:" + "x".repeat(46)).toByteArray(Charsets.UTF_8)
        val (still, side) = DegradationLab.noiseStill(payload)
        expect("noise clean still", DegradationLab.measureNoiseStill(still, side), true)
        val families: List<Pair<String, List<(IntArray, Int, Int) -> IntArray>>> = listOf(
            "banding" to listOf(0.10, 0.20, 0.32).map { amp ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.banding(a, w, h, amp, 110.0, 0.0) }
            },
            "moire" to listOf(0.15, 0.30, 0.45).map { amp ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.moire(a, w, h, amp, 22.0) }
            },
            "crush" to listOf(35 to 220, 60 to 200, 85 to 180).map { (lo, hi) ->
                { a: IntArray, _: Int, _: Int -> DegradationLab.crush(a, lo, hi) }
            },
            "glare" to listOf(0.30, 0.55, 0.80).map { g ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.glare(a, w, h, g) }
            }
        )
        for ((name, levels) in families) {
            levels.forEachIndexed { li, op ->
                val degraded = DegradationLab.degradeStill(still, side, op)
                val pix = DegradationLab.measureNoiseStill(degraded, side)
                var camHits = 0
                val rnd = Random(42 + li)
                repeat(6) {
                    val frame = DegradationLab.embedInFrame(degraded, side, rnd)
                    if (DegradationLab.noiseCameraRoute(frame)) camHits++
                }
                if (name == "glare" && li == 2) {
                    // The one measured noise failure on screens:
                    // the heaviest glare lifts the blacks past
                    // the sampler. Pinned as a known shortcoming.
                    expect("noise glare L3 pixel", pix, false)
                    expect("noise glare L3 camera", camHits, 0)
                } else {
                    expect("noise $name L${li + 1} pixel", pix, true)
                    expect("noise $name L${li + 1} camera", camHits, 6)
                }
            }
        }
        finish()
    }
}
