package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Small-code renderer for the batch-51 distance drill: the
 * sample BitMatrix is treated as the ideal plane and resampled
 * (bilinear) to the target pixel size at the target anchor, so
 * a far-away code gets gray edges like a photograph instead of
 * staying blocky. Same construction (and seeds) as the
 * batch-51 bench in hidden/local_tests/bench/SmallCodeBench.kt.
 */
internal object SmallCodeLab {

    const val FW = 1280
    const val FH = 720
    const val BG = 235
    const val INK = 25

    class Sample(val format: String, val text: String, val matrix: BitMatrix)

    fun samples(): List<Sample> = listOf(
        Sample("QR_CODE", DegradationLab.QR_TEXT,
            QrCodec.encodeQrMatrix(DegradationLab.QR_TEXT, size = 99)),
        Sample("EAN_13", DegradationLab.EAN_TEXT,
            QrCodec.encodeBarcodeMatrix(DegradationLab.EAN_TEXT, BarcodeFormat.EAN_13)),
        Sample("CODE_128", DegradationLab.C128_TEXT,
            QrCodec.encodeBarcodeMatrix(DegradationLab.C128_TEXT, BarcodeFormat.CODE_128)),
        Sample("DATA_MATRIX", DegradationLab.DM_TEXT,
            QrCodec.encodeMatrix(DegradationLab.DM_TEXT, BarcodeFormat.DATA_MATRIX, 480, 480))
    )

    private fun bilinear(plane: BitMatrix, sx: Double, sy: Double): Int {
        val x0 = sx.toInt().coerceIn(0, plane.width - 2)
        val y0 = sy.toInt().coerceIn(0, plane.height - 2)
        val fx = (sx - x0).coerceIn(0.0, 1.0)
        val fy = (sy - y0).coerceIn(0.0, 1.0)
        fun v(x: Int, y: Int) = if (plane[x, y]) INK else BG
        val top = v(x0, y0) + (v(x0 + 1, y0) - v(x0, y0)) * fx
        val bot = v(x0, y0 + 1) + (v(x0 + 1, y0 + 1) - v(x0, y0 + 1)) * fx
        return (top + (bot - top) * fy).toInt().coerceIn(0, 255)
    }

    /** One frame: [matrix] resampled to [targetW] px wide, centred at ([cx], [cy]). */
    fun frame(matrix: BitMatrix, targetW: Int, cx: Int, cy: Int, rnd: Random): IntArray {
        val g = IntArray(FW * FH) { BG }
        val targetH = (targetW.toDouble() * matrix.height / matrix.width).toInt().coerceAtLeast(1)
        val jx = rnd.nextInt(-3, 4)
        val jy = rnd.nextInt(-3, 4)
        val left = cx - targetW / 2 + jx
        val top = cy - targetH / 2 + jy
        for (dy in 0 until targetH) {
            val py = top + dy
            if (py !in 0 until FH) continue
            val sy = (dy + 0.5) * matrix.height / targetH
            for (dx in 0 until targetW) {
                val px = left + dx
                if (px !in 0 until FW) continue
                val sx = (dx + 0.5) * matrix.width / targetW
                g[py * FW + px] = bilinear(matrix, sx, sy)
            }
        }
        var i = 0
        while (i < g.size) {
            g[i] = (g[i] + rnd.nextInt(-7, 8)).coerceIn(0, 255)
            i += 7
        }
        return g
    }

    fun toBytes(g: IntArray): ByteArray = ByteArray(g.size) { g[it].toByte() }
}

/**
 * Distant small-code drill (v1.0.155, batch 51): synthetic
 * frames with one code rendered small, through the production
 * Java chain ([QrCodec.decodeFromYPlane] + [ScanConfirmTracker]),
 * 14 frames at the production cadence. Local JVM numbers are
 * the Java fallback chain only — the floor of what production
 * does (the zxing-cpp primary engine is not present locally).
 *
 * Measured table (bench, same seeds; the every-frame-full-plan
 * control run matched the production cadence in all 40 cells,
 * so the centre crop's 1-in-4 cadence is not a bottleneck
 * anywhere here):
 *  - Centred QR / Data Matrix read at every size down to 90 px
 *    (7% of frame width), confirming on frame 1.
 *  - Centred 1D codes (EAN-13 / Code 128) read from 192 px
 *    (15%) up, confirming on frame 2. At 128 px (~1.3 px per
 *    module) and below they are a hard reader-resolution
 *    floor: full-plan every frame, centre crop, quadrant
 *    crops and 2x bilinear upscale all measured zero, so the
 *    boundary is pinned as a known limit, not a schedule gap.
 *  - Code 128 at 256 px is aliasing-sensitive on this
 *    renderer (192 reads, 256 / 224 / 160 miss): the bilinear
 *    resample phase eats narrow bars at those factors. Pinned
 *    as measured, not as a monotone boundary.
 *  - Off-centre Data Matrix never reads at any size on the
 *    Java chain: ZXing's WhiteRectangleDetector grows its
 *    search rectangle from the image centre, so a code that
 *    does not cover the centre is invisible to it. Crop
 *    rescues were measured and rejected (a 0.5 quadrant crop
 *    rescued only the 192 cell, a 0.75 quadrant crop only the
 *    384 cell — a lottery, not a fix). Pinned as a known
 *    fallback-chain limit; production's primary engine is
 *    zxing-cpp with its own detector (not measurable here).
 */
class SmallCodeDrillTest {

    private val sizes = listOf(384, 256, 192, 128, 90)
    private val center = SmallCodeLab.FW / 2 to SmallCodeLab.FH / 2
    private val off = (SmallCodeLab.FW * 0.28).toInt() to (SmallCodeLab.FH * 0.30).toInt()

    /** confirmedAt (-1 = never) and raw hit count over 14 frames. */
    private fun measure(sample: SmallCodeLab.Sample, w: Int, pos: Pair<Int, Int>): Pair<Int, Int> {
        val tracker = ScanConfirmTracker()
        var confirmedAt = -1
        var rawHits = 0
        for (i in 0 until 14) {
            val rnd = Random(20_000 + i)
            val frame = SmallCodeLab.frame(sample.matrix, w, pos.first, pos.second, rnd)
            val hit = QrCodec.decodeFromYPlane(
                SmallCodeLab.toBytes(frame),
                SmallCodeLab.FW, SmallCodeLab.FH, true, i.toLong()
            )
            if (hit != null) {
                assertEquals(sample.text, hit.text)
                rawHits++
            }
            if (confirmedAt < 0 && tracker.onFrame(hit) != null) confirmedAt = i
        }
        return confirmedAt to rawHits
    }

    private fun assertCell(
        sample: SmallCodeLab.Sample, w: Int, pos: Pair<Int, Int>,
        posName: String, wantConfirm: Int, wantHits: Int
    ) {
        val (confirmedAt, hits) = measure(sample, w, pos)
        assertEquals("${sample.format} $posName w=$w confirmedAt", wantConfirm, confirmedAt)
        assertEquals("${sample.format} $posName w=$w hits", wantHits, hits)
    }

    @Test
    fun centredTwoDimensionalCodesReadDownToSevenPercent() {
        val byFormat = SmallCodeLab.samples().associateBy { it.format }
        for (format in listOf("QR_CODE", "DATA_MATRIX")) {
            val sample = byFormat.getValue(format)
            for (w in sizes) assertCell(sample, w, center, "CENTER", 1, 14)
        }
    }

    @Test
    fun centredOneDimensionalCodesStopAtTheResolutionFloor() {
        val byFormat = SmallCodeLab.samples().associateBy { it.format }
        val ean = byFormat.getValue("EAN_13")
        for (w in listOf(384, 256, 192)) assertCell(ean, w, center, "CENTER", 2, 14)
        for (w in listOf(128, 90)) assertCell(ean, w, center, "CENTER", -1, 0)
        val c128 = byFormat.getValue("CODE_128")
        assertCell(c128, 384, center, "CENTER", 2, 14)
        // Aliasing cell (see class doc): 256 misses on this
        // renderer while 192 reads — pinned as measured.
        assertCell(c128, 256, center, "CENTER", -1, 0)
        assertCell(c128, 192, center, "CENTER", 2, 14)
        for (w in listOf(128, 90)) assertCell(c128, w, center, "CENTER", -1, 0)
    }

    @Test
    fun offCentreCodesReadExceptDataMatrix() {
        val byFormat = SmallCodeLab.samples().associateBy { it.format }
        val qr = byFormat.getValue("QR_CODE")
        for (w in sizes) assertCell(qr, w, off, "OFF", 1, 14)
        val ean = byFormat.getValue("EAN_13")
        for (w in listOf(384, 256, 192)) assertCell(ean, w, off, "OFF", 2, 14)
        for (w in listOf(128, 90)) assertCell(ean, w, off, "OFF", -1, 0)
        val c128 = byFormat.getValue("CODE_128")
        assertCell(c128, 384, off, "OFF", 2, 14)
        // One stray hit in 14 frames at the aliasing size; the
        // 3-frame 1D confirmation rule correctly never fires.
        assertCell(c128, 256, off, "OFF", -1, 1)
        assertCell(c128, 192, off, "OFF", 2, 14)
        for (w in listOf(128, 90)) assertCell(c128, w, off, "OFF", -1, 0)
        // Known fallback-chain limit (see class doc): the Java
        // Data Matrix detector starts from the image centre.
        val dm = byFormat.getValue("DATA_MATRIX")
        for (w in sizes) assertCell(dm, w, off, "OFF", -1, 0)
    }
}
