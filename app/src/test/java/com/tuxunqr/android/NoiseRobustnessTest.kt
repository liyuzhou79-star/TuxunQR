package com.tuxunqr.android

import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Noise-code robustness, measured. The passing rows pin what
 * the sampler survives; the failing rows pin its documented
 * limits — a future improvement that lifts one must update the
 * test and the format doc together, so the limit is never
 * silently promised away.
 *
 * v1.0.120 added the location stage (sync-row location +
 * affine sampling) behind the centred-box search. Before it,
 * the documented limits were occupancy 70% and shear 6%; the
 * gradients below are the same drills re-measured.
 */
class NoiseRobustnessTest {

    private val payload = "robust test 123456".toByteArray(Charsets.UTF_8)

    private fun rendered(modulePx: Int = 12): Pair<IntArray, Int> {
        val grid = NoiseCode.encode(payload, false)!!
        return NoiseCode.renderToPixels(grid, modulePx)
    }

    private fun assertDecodes(px: IntArray, side: Int) {
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertTrue(payload.contentEquals(decoded!!.payload))
    }

    private fun occupancy(
        px: IntArray, side: Int, frac: Double
    ): Pair<IntArray, Int> {
        val big = (side / frac).toInt()
        val canvas = IntArray(big * big) { 255 }
        val off = (big - side) / 2
        for (y in 0 until side) {
            for (x in 0 until side) {
                canvas[(y + off) * big + x + off] = px[y * side + x]
            }
        }
        return canvas to big
    }

    private fun shear(px: IntArray, side: Int, k: Double): IntArray {
        val out = IntArray(px.size) { 255 }
        for (y in 0 until side) {
            val shift = (y * k).toInt()
            for (x in 0 until side) {
                val sx = x - shift
                if (sx in 0 until side) out[y * side + x] = px[y * side + sx]
            }
        }
        return out
    }

    /** Trapezoid: each row scaled by (1 - k*y/side) about the
     *  horizontal centre — the far edge ends up narrower, as
     *  when a screen is photographed at a vertical tilt. */
    private fun keystone(px: IntArray, side: Int, k: Double): IntArray {
        val out = IntArray(px.size) { 255 }
        val cx = side / 2.0
        for (y in 0 until side) {
            val s = 1.0 - k * (y.toDouble() / side)
            for (x in 0 until side) {
                val sx = cx + (x - cx) / s
                val sxi = sx.toInt()
                if (sxi in 0 until side) out[y * side + x] = px[y * side + sxi]
            }
        }
        return out
    }

    @Test
    fun survivesBlurContrastDimmingAndNoise() {
        val (px, side) = rendered()
        // Box blur radius 1 (soft focus).
        val blurred = IntArray(px.size)
        for (y in 0 until side) {
            for (x in 0 until side) {
                var sum = 0
                var cnt = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val xx = x + dx
                        val yy = y + dy
                        if (xx in 0 until side && yy in 0 until side) {
                            sum += px[yy * side + xx]
                            cnt++
                        }
                    }
                }
                blurred[y * side + x] = sum / cnt
            }
        }
        assertDecodes(blurred, side)
        // Compressed contrast and a brightness lift.
        assertDecodes(
            IntArray(px.size) { (px[it] * 0.7 + 30).toInt() }, side
        )
        // Half brightness.
        assertDecodes(IntArray(px.size) { px[it] / 2 }, side)
        // Additive sensor noise ±18.
        val rnd = Random(3)
        assertDecodes(
            IntArray(px.size) {
                (px[it] + rnd.nextInt(-18, 19)).coerceIn(0, 255)
            },
            side
        )
    }

    @Test
    fun survivesFilling88PercentOfFrame() {
        val (px, side) = rendered()
        val (canvas, big) = occupancy(px, side, 0.88)
        assertDecodes(canvas, big)
    }

    @Test
    fun locationStageLiftsTheOccupancyFloor() {
        val (px, side) = rendered()
        // 70% was the v1.0.109 documented limit (outside the
        // centred-box range); the location stage finds the sync
        // row wherever the code sits, so the floor is now set by
        // module size, not by frame share — a quarter of the
        // frame still decodes, and even 4 px modules at half
        // frame share do.
        for (frac in listOf(0.70, 0.50, 0.25)) {
            val (canvas, big) = occupancy(px, side, frac)
            assertDecodes(canvas, big)
        }
        val (px4, side4) = rendered(4)
        val (canvas4, big4) = occupancy(px4, side4, 0.5)
        assertDecodes(canvas4, big4)
        // The biggest grid, located at two-thirds frame share.
        val big57 = NoiseCode.encode(
            ByteArray(200) { it.toByte() }, false
        )!!
        val (px57, side57) = NoiseCode.renderToPixels(big57, 9)
        val (canvas57, big57Side) = occupancy(px57, side57, 0.65)
        val decoded = NoiseCode.decodeFromPixels(
            canvas57, big57Side, big57Side
        )
        assertNotNull(decoded)
        assertEquals(200, decoded!!.payload.size)
    }

    @Test
    fun locationStageLiftsShearAndKeystoneTolerance() {
        val (px, side) = rendered()
        // 6% shear was the v1.0.109 documented limit; the affine
        // grid follows the slant to 22% in both directions.
        for (k in listOf(0.06, 0.15, 0.22, -0.08)) {
            assertDecodes(shear(px, side, k), side)
        }
        // Keystone (trapezoid) had no support at all before the
        // squeeze parameter; a 45% far-edge narrowing decodes.
        for (k in listOf(0.20, 0.45)) {
            assertDecodes(keystone(px, side, k), side)
        }
    }

    @Test
    fun documentedLimits() {
        val (px, side) = rendered()
        // Shear beyond the searched tilt range: 25% is outside
        // what the affine search covers.
        assertNull(
            NoiseCode.decodeFromPixels(shear(px, side, 0.25), side, side)
        )
        // Inverted (white on black): our codes are black on
        // white only; the sync row's signature assumes it.
        assertNull(
            NoiseCode.decodeFromPixels(
                IntArray(px.size) { 255 - px[it] }, side, side
            )
        )
        // A large random-noise photo is rejected (and the
        // location stage's time budget keeps the rejection
        // bounded — measured ~1.4 s on the JVM at 2000×2000).
        val rnd = Random(7)
        val big = IntArray(800 * 800) { rnd.nextInt(0, 256) }
        assertNull(NoiseCode.decodeFromPixels(big, 800, 800))
    }

    @Test
    fun cameraCadenceConfirmsThroughTheTracker() {
        // The camera sampler runs every 32 frames (v1.0.109);
        // NOISE sits in the 2-hit tier, and a 32-frame gap is on
        // the decode cadence, so two sampler hits confirm.
        assertEquals(2, ScanConfirmTracker.requiredStreak("NOISE"))
        val tracker = ScanConfirmTracker()
        val code = com.tuxunqr.android.qr.DecodedCode("x", "NOISE")
        var confirmedAt = -1L
        for (frame in 0L..96L) {
            val hit = if (frame % 32L == 16L) code else null
            if (tracker.onFrame(hit) != null) {
                confirmedAt = frame
                break
            }
        }
        assertEquals(48L, confirmedAt)
    }
}
