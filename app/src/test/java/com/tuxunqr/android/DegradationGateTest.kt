package com.tuxunqr.android

import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.136 — the standing degradation gate. The two drill
 * classes (ScreenCaptureDrillTest, PrintPhotoDrillTest) pin
 * every cell of the screen/print corpora exactly; this gate is
 * the compact, human-auditable floor table across BOTH corpora
 * (alongside the hard-code, texture and save-round-trip
 * corpora): the lines below which no future version may fall,
 * whatever else changes. Exact drift is the drills' job; a
 * collapse through a floor is this gate's job.
 *
 * Floors, from the batch-44 measurements (Java fallback chain;
 * production's zxing-cpp primary is stronger — floors, not
 * ceilings):
 * - At the hardest level (L3) of every operator, every sample
 *   must still confirm within the 14-frame window — except
 *   the five documented shortcomings: moire L3 defeats both
 *   1D codes and Data Matrix, and the keystone cliff defeats
 *   QR at top-scale 0.78 — plus, since v1.0.197, Data Matrix
 *   at the same keystone level (its render went square with
 *   a quiet zone so the saved-image round trip reads on this
 *   chain; the photographed-at-a-steep-angle case is the
 *   price, and production runs zxing-cpp first anyway).
 *   Those cells carry no confirm floor here; their exact pins
 *   (and any future improvement) live in the drill classes.
 * - Stills: at L3 every cell must read at least 3 of 4 stills,
 *   except the same moire cells and keystone QR — and, since
 *   v1.0.197, keystone Data Matrix — which read 0 today and
 *   carry no floor.
 * - At the lightest level (L1) QR must confirm by frame 2 and
 *   read 4/4 stills under every operator — the "ordinary bad
 *   photo" line.
 * - Noise codes at L3: the five families they pass today
 *   (banding, moire, crush, bleed, lowDpi) must keep passing
 *   fully (still reads, 6/6 camera). Their three standing
 *   failures — heaviest glare (screen), heaviest shadow and
 *   heaviest crease (print) — are pinned exactly in the drill
 *   classes and listed here so the gate table tells the whole
 *   truth in one place.
 */
class DegradationGateTest {

    private val failures = mutableListOf<String>()

    private fun expectAtLeast(label: String, actual: Int, floor: Int) {
        if (actual < floor) failures.add("$label: expected >= $floor, got $actual")
    }

    private fun expect(label: String, actual: Any, expected: Any) {
        if (actual != expected) failures.add("$label: expected $expected, got $actual")
    }

    private fun finish() {
        if (failures.isNotEmpty()) {
            throw AssertionError(failures.joinToString("\n"))
        }
    }

    private fun cell(
        sample: DegradationLab.Sample,
        levelIdx: Int,
        frameFn: (DegradationLab.Sample, Int, Random) -> IntArray
    ): DegradationLab.CellResult {
        val rnd = Random(1000 + levelIdx * 77 + sample.format.hashCode())
        return DegradationLab.measure { i -> frameFn(sample, i, rnd) }
    }

    /** Operator frame builders at (L1, L3), exactly as the bench builds them. */
    private data class Op(
        val name: String,
        val l1: (DegradationLab.Sample, Int, Random) -> IntArray,
        val l3: (DegradationLab.Sample, Int, Random) -> IntArray
    )

    private fun ops(): List<Op> = listOf(
        Op("banding",
            { s, i, rnd -> DegradationLab.banding(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.10, 110.0, i * 0.7) },
            { s, i, rnd -> DegradationLab.banding(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.32, 110.0, i * 0.7) }),
        Op("moire",
            { s, _, rnd -> DegradationLab.moire(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.15, 22.0) },
            { s, _, rnd -> DegradationLab.moire(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.45, 22.0) }),
        Op("glare",
            { s, _, rnd -> DegradationLab.glare(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.30) },
            { s, _, rnd -> DegradationLab.glare(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.80) }),
        Op("crush",
            { s, _, rnd -> DegradationLab.crush(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), 35, 220) },
            { s, _, rnd -> DegradationLab.crush(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), 85, 180) }),
        Op("persp",
            { s, _, rnd -> DegradationLab.warpedFrame(s.matrix, s.scale, 0.92, rnd) },
            { s, _, rnd -> DegradationLab.warpedFrame(s.matrix, s.scale, 0.78, rnd) }),
        Op("bleed",
            { s, _, rnd -> DegradationLab.bleed(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 18) },
            { s, _, rnd -> DegradationLab.bleed(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 50) }),
        Op("lowdpi",
            { s, _, rnd -> DegradationLab.lowDpi(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 2) },
            { s, _, rnd -> DegradationLab.lowDpi(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 4) }),
        Op("shadow",
            { s, _, rnd -> DegradationLab.paperShadow(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.30) },
            { s, _, rnd -> DegradationLab.paperShadow(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.65) }),
        Op("crease",
            { s, _, rnd -> DegradationLab.crease(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.35, 22.0) },
            { s, _, rnd -> DegradationLab.crease(DegradationLab.cleanFrame(s.matrix, s.scale, rnd), DegradationLab.FW, DegradationLab.FH, 0.75, 22.0) })
    )

    /** L3 cells with no confirm floor: the documented shortcomings. */
    private val noConfirmFloor = setOf(
        "moire/EAN_13", "moire/CODE_128", "moire/DATA_MATRIX", "persp/QR_CODE",
        // v1.0.197: the square-with-quiet-zone DM render trades
        // the steep-keystone case for the saved-image round trip.
        "persp/DATA_MATRIX"
    )

    /** L3 cells with no still floor (they read 0/4 today). */
    private val noPixelFloor = setOf(
        "moire/QR_CODE", "moire/EAN_13", "moire/CODE_128", "moire/DATA_MATRIX",
        "persp/QR_CODE", "persp/DATA_MATRIX"
    )

    @Test
    fun hardestLevelFloorsHold() {
        for (op in ops()) {
            for (s in DegradationLab.samples()) {
                val r = cell(s, 2, op.l3)
                val key = "${op.name}/${s.format}"
                if (key !in noConfirmFloor) {
                    expectAtLeast("$key L3 confirm (floor: confirms)", if (r.confirmedAt >= 0) 1 else 0, 1)
                }
                if (key !in noPixelFloor) {
                    expectAtLeast("$key L3 pixel", r.pixelHits, 3)
                }
            }
        }
        finish()
    }

    @Test
    fun lightestLevelQrIsOrdinary() {
        val qr = DegradationLab.samples().first { it.format == "QR_CODE" }
        for (op in ops()) {
            val r = cell(qr, 0, op.l1)
            expectAtLeast("${op.name}/QR_CODE L1 confirm by frame 2", if (r.confirmedAt in 0..2) 1 else 0, 1)
            expect("${op.name}/QR_CODE L1 pixel", r.pixelHits, 4)
        }
        finish()
    }

    @Test
    fun noiseCodeFloorsHold() {
        val payload = ("NOISE-DEG-134:" + "x".repeat(46)).toByteArray(Charsets.UTF_8)
        val (still, side) = DegradationLab.noiseStill(payload)
        val passingL3: List<Pair<String, (IntArray, Int, Int) -> IntArray>> = listOf(
            "banding" to { a: IntArray, w: Int, h: Int -> DegradationLab.banding(a, w, h, 0.32, 110.0, 0.0) },
            "moire" to { a: IntArray, w: Int, h: Int -> DegradationLab.moire(a, w, h, 0.45, 22.0) },
            "crush" to { a: IntArray, _: Int, _: Int -> DegradationLab.crush(a, 85, 180) },
            "bleed" to { a: IntArray, w: Int, h: Int -> DegradationLab.bleed(a, w, h, 50) },
            "lowdpi" to { a: IntArray, w: Int, h: Int -> DegradationLab.lowDpi(a, w, h, 4) }
        )
        for ((name, op) in passingL3) {
            val degraded = DegradationLab.degradeStill(still, side, op)
            expect("noise $name L3 pixel", DegradationLab.measureNoiseStill(degraded, side), true)
            var camHits = 0
            val rnd = Random(42 + 2)
            repeat(6) {
                val frame = DegradationLab.embedInFrame(degraded, side, rnd)
                if (DegradationLab.noiseCameraRoute(frame)) camHits++
            }
            expect("noise $name L3 camera", camHits, 6)
        }
        finish()
    }
}
