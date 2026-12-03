package com.tuxunqr.android

import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.135: the print-photo degradation drill. Same lab, same
 * protocol as the screen drill (ScreenCaptureDrillTest):
 * printed codes photographed under ink bleed, low-resolution
 * staircase edges, a paper shadow gradient and a crease
 * highlight band, run through the production decode chains.
 * Every expectation is a measured number from the batch-44
 * bench, pinned exactly.
 *
 * What the measurements say (Java fallback chain):
 * - Bleed passed everywhere even before this batch.
 * - Paper shadow was the print killer: at L2/L3 both 1D codes
 *   were dead (raw 0/14, pixel 0/4) — a multiplicative tonal
 *   gradient defeats every threshold. The v1.0.135 flat-field
 *   look (FrameEnhance.flatField: divide by a heavily
 *   averaged copy of the frame) rescues them: direct-reader
 *   probes 0/6 -> 6/6; through the chain they confirm on the
 *   full-plan cadence (frame 8, raw exactly the 4 cadence
 *   frames) and read 4/4 as stills.
 * - Low-resolution staircases: CODE_128 L3 was dead (0/14,
 *   0/4); the plain full-frame blur look is the rescue
 *   (probes 0/6 -> 6/6) — C128 now confirms at frame 8 at
 *   every level and reads 4/4 as stills. EAN-13 L1/L3 stay
 *   cadence-sparse; L2 reads plainly.
 * - Crease was nearly harmless already; only C128 L3 is
 *   cadence-sparse.
 * - Noise codes on print (last test): bleed and lowDpi fully
 *   pass (the sampler is edge-based and scale-tolerant), but
 *   the heaviest shadow fails outright and a mid crease fails
 *   on the camera route while the still still reads — with no
 *   finder pattern to lean on, strong tonal features are the
 *   noise code's honest weak side. Pinned, not hidden.
 */
class PrintPhotoDrillTest {

    private val failures = mutableListOf<String>()

    private fun expect(label: String, actual: Any, expected: Any) {
        if (actual != expected) failures.add("$label: expected $expected, got $actual")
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
    fun bleedPassesEverywhere() {
        val subs = listOf(18, 34, 50)
        val confirmAt = mapOf(
            "QR_CODE" to 1, "EAN_13" to 2, "CODE_128" to 2, "DATA_MATRIX" to 1
        )
        for (s in DegradationLab.samples()) {
            subs.forEachIndexed { li, sub ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.bleed(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, sub
                    )
                }
                expect("bleed ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format))
                expect("bleed ${s.format} L${li + 1} raw", r.rawHits, 14)
                expect("bleed ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun lowDpiStaircase() {
        val ds = listOf(2, 3, 4)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(8, 2, 8),
            "CODE_128" to listOf(8, 8, 8),
            "DATA_MATRIX" to listOf(1, 1, 1)
        )
        val raw = mapOf(
            "QR_CODE" to listOf(14, 13, 14),
            "EAN_13" to listOf(4, 10, 4),
            "CODE_128" to listOf(4, 4, 4),
            // v1.0.197: L3 raw 13 -> 14 after the DM render went
            // square with a quiet zone.
            "DATA_MATRIX" to listOf(14, 14, 14)
        )
        for (s in DegradationLab.samples()) {
            ds.forEachIndexed { li, d ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.lowDpi(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, d
                    )
                }
                expect("lowdpi ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("lowdpi ${s.format} L${li + 1} raw", r.rawHits, raw.getValue(s.format)[li])
                expect("lowdpi ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun paperShadowRescuedByFlatField() {
        val ss = listOf(0.30, 0.50, 0.65)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(2, 8, 8),
            "CODE_128" to listOf(2, 8, 8),
            "DATA_MATRIX" to listOf(1, 1, 1)
        )
        val raw = mapOf(
            "QR_CODE" to listOf(14, 14, 14),
            "EAN_13" to listOf(14, 4, 4),
            "CODE_128" to listOf(14, 4, 4),
            "DATA_MATRIX" to listOf(14, 14, 14)
        )
        for (s in DegradationLab.samples()) {
            ss.forEachIndexed { li, sv ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.paperShadow(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, sv
                    )
                }
                expect("shadow ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("shadow ${s.format} L${li + 1} raw", r.rawHits, raw.getValue(s.format)[li])
                expect("shadow ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun creaseMostlyHarmless() {
        val cs = listOf(0.35, 0.55, 0.75)
        val confirmAt = mapOf(
            "QR_CODE" to listOf(1, 1, 1),
            "EAN_13" to listOf(2, 2, 2),
            "CODE_128" to listOf(2, 2, 8),
            // v1.0.197: DM L2 confirms on frame 5 now (was 1)
            // after the render went square with a quiet zone.
            "DATA_MATRIX" to listOf(1, 5, 1)
        )
        val raw = mapOf(
            "QR_CODE" to listOf(14, 14, 14),
            "EAN_13" to listOf(14, 14, 14),
            "CODE_128" to listOf(14, 14, 4),
            // v1.0.197: L2 raw 11 -> 12, same render change.
            "DATA_MATRIX" to listOf(14, 12, 14)
        )
        for (s in DegradationLab.samples()) {
            cs.forEachIndexed { li, c ->
                val r = cell(s, li) { smp, _, rnd ->
                    DegradationLab.crease(
                        DegradationLab.cleanFrame(smp.matrix, smp.scale, rnd),
                        DegradationLab.FW, DegradationLab.FH, c, 22.0
                    )
                }
                expect("crease ${s.format} L${li + 1} confirm", r.confirmedAt, confirmAt.getValue(s.format)[li])
                expect("crease ${s.format} L${li + 1} raw", r.rawHits, raw.getValue(s.format)[li])
                expect("crease ${s.format} L${li + 1} pixel", r.pixelHits, 4)
            }
        }
        finish()
    }

    @Test
    fun noiseCodeUnderPrintDegradations() {
        val payload = ("NOISE-DEG-134:" + "x".repeat(46)).toByteArray(Charsets.UTF_8)
        val (still, side) = DegradationLab.noiseStill(payload)
        expect("noise clean still", DegradationLab.measureNoiseStill(still, side), true)
        val families: List<Pair<String, List<(IntArray, Int, Int) -> IntArray>>> = listOf(
            "bleed" to listOf(18, 34, 50).map { sub ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.bleed(a, w, h, sub) }
            },
            "lowdpi" to listOf(2, 3, 4).map { d ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.lowDpi(a, w, h, d) }
            },
            "shadow" to listOf(0.30, 0.50, 0.65).map { sv ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.paperShadow(a, w, h, sv) }
            },
            "crease" to listOf(0.35, 0.55, 0.75).map { c ->
                { a: IntArray, w: Int, h: Int -> DegradationLab.crease(a, w, h, c, 22.0) }
            }
        )
        // Measured table: (pixel, camera hits of 6) per level.
        val table = mapOf(
            "bleed" to listOf(true to 6, true to 6, true to 6),
            "lowdpi" to listOf(true to 6, true to 6, true to 6),
            "shadow" to listOf(true to 6, true to 6, false to 0),
            "crease" to listOf(true to 6, true to 0, false to 0)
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
                val (wantPix, wantCam) = table.getValue(name)[li]
                expect("noise $name L${li + 1} pixel", pix, wantPix)
                expect("noise $name L${li + 1} camera", camHits, wantCam)
            }
        }
        finish()
    }
}
