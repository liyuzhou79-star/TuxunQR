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
 * Noise-code robustness, measured (v1.0.109). The passing rows
 * pin what the sampler survives; the failing rows pin its
 * documented limits — a future improvement that lifts one must
 * update the test and the format doc together, so the limit is
 * never silently promised away.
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
        val big = (side / 0.88).toInt()
        val canvas = IntArray(big * big) { 255 }
        val off = (big - side) / 2
        for (y in 0 until side) {
            for (x in 0 until side) {
                canvas[(y + off) * big + x + off] = px[y * side + x]
            }
        }
        val decoded = NoiseCode.decodeFromPixels(canvas, big, big)
        assertNotNull(decoded)
        assertTrue(payload.contentEquals(decoded!!.payload))
    }

    @Test
    fun documentedLimits() {
        val (px, side) = rendered()
        // Too small in frame (70%): outside the sampler's box
        // range — imports and the camera both ask the code to
        // fill most of the frame.
        val big = (side / 0.70).toInt()
        val canvas = IntArray(big * big) { 255 }
        val off = (big - side) / 2
        for (y in 0 until side) {
            for (x in 0 until side) {
                canvas[(y + off) * big + x + off] = px[y * side + x]
            }
        }
        assertNull(NoiseCode.decodeFromPixels(canvas, big, big))
        // Perspective/shear: the sampler has no perspective
        // correction; a 6% shear is beyond it.
        val sheared = IntArray(px.size) { 255 }
        for (y in 0 until side) {
            val shift = (y * 0.06).toInt()
            for (x in 0 until side) {
                val sx = x - shift
                if (sx in 0 until side) sheared[y * side + x] = px[y * side + sx]
            }
        }
        assertNull(NoiseCode.decodeFromPixels(sheared, side, side))
        // Inverted (white on black): our codes are black on
        // white only; the sync row's signature assumes it.
        assertNull(
            NoiseCode.decodeFromPixels(
                IntArray(px.size) { 255 - px[it] }, side, side
            )
        )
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
