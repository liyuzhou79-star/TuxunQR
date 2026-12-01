package com.tuxunqr.android

import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.averageLuminance
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Low-light drill (v1.0.152, batch 50): synthetic dark camera
 * frames through the production Java chain
 * ([QrCodec.decodeFromYPlane] + [ScanConfirmTracker]), frames
 * built exactly like the batch-50 bench (DegradationLab base
 * frame, then [DegradationLab.darken] with a per-frame seed —
 * multiplicative dim + fresh sensor noise). The local loop has
 * no zxing-cpp, so every number is the Java fallback chain,
 * the floor of what production does.
 *
 * Pre-fix baseline (bench, same seeds): L0-L2 (mean >= 80)
 * all four formats hit on the plain look and confirmed at
 * frame 1 (2D) / 2 (1D). At L3 (f=.28, noise 13, mean 56-61)
 * QR still hit 12/14, but EAN-13 / Code 128 / Data Matrix
 * missed the plain look outright — their hits landed only on
 * full-plan frames [0,4,8,12], so 1D codes confirmed at
 * frame 8 and Data Matrix at frame 4. At L4 (f=.18, noise 18,
 * mean 36-39) all four formats were down to 4-5 hits in 14
 * frames on the same cadence. The every-frame-full-plan
 * control run hit 14/14 at every tier: the enhancement looks
 * could read the dark frames, they were only scheduled one
 * frame in four.
 *
 * The fix is scheduling only: the looks now also run on every
 * dark frame (mean luminance below
 * [DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE]). This test pins
 * the post-fix table and the bright tiers' invariance.
 */
class LowLightDrillTest {

    private class Tier(val name: String, val f: Double, val noise: Int)

    private val tiers = listOf(
        Tier("L0", 1.00, 0),
        Tier("L1", 0.55, 6),
        Tier("L2", 0.40, 9),
        Tier("L3", 0.28, 13),
        Tier("L4", 0.18, 18)
    )

    /** confirmedAt (-1 = never) and raw hit count over 14 frames. */
    private fun measure(sample: DegradationLab.Sample, tier: Tier): Pair<Int, Int> {
        val tracker = ScanConfirmTracker()
        var confirmedAt = -1
        var rawHits = 0
        for (i in 0 until 14) {
            val rnd = Random(10_000 + i)
            val frame = DegradationLab.darken(
                DegradationLab.cleanFrame(sample.matrix, sample.scale, rnd),
                tier.f, tier.noise, rnd
            )
            val hit = QrCodec.decodeFromYPlane(
                DegradationLab.toBytes(frame),
                DegradationLab.FW, DegradationLab.FH, true, i.toLong()
            )
            if (hit != null) {
                assertEquals(sample.text, hit.text)
                rawHits++
            }
            if (confirmedAt < 0 && tracker.onFrame(hit) != null) confirmedAt = i
        }
        return confirmedAt to rawHits
    }

    @Test
    fun darkTiersConfirmFastAfterSchedulingFix() {
        // Post-fix expectations, measured on this bench after
        // the gate change (see CHECKPOINT v1.0.152): the dark
        // tiers now confirm at the same frames as the bright
        // ones — frame 1 for 2D (2 hits), frame 2 for 1D
        // (3 hits) — with every frame hitting.
        val expected = mapOf(
            // format -> (L3 confirmedAt, L3 hits, L4 confirmedAt, L4 hits)
            "QR_CODE" to intArrayOf(1, 14, 1, 14),
            "DATA_MATRIX" to intArrayOf(1, 14, 1, 14),
            "EAN_13" to intArrayOf(2, 14, 2, 14),
            "CODE_128" to intArrayOf(2, 14, 2, 14)
        )
        for (sample in DegradationLab.samples()) {
            val exp = expected.getValue(sample.format)
            val l3 = measure(sample, tiers[3])
            val l4 = measure(sample, tiers[4])
            assertEquals("${sample.format} L3 confirmedAt", exp[0], l3.first)
            assertEquals("${sample.format} L3 hits", exp[1], l3.second)
            assertEquals("${sample.format} L4 confirmedAt", exp[2], l4.first)
            assertEquals("${sample.format} L4 hits", exp[3], l4.second)
        }
    }

    @Test
    fun brightTiersUnchangedFromPreFixBaseline() {
        // L0-L2 hit the plain look on every frame before the
        // fix and confirmed at 1 (2D) / 2 (1D); the widened
        // gate must not move any of these numbers.
        for (sample in DegradationLab.samples()) {
            val wantConfirm = if (sample.format in setOf("QR_CODE", "DATA_MATRIX")) 1 else 2
            for (tier in tiers.subList(0, 3)) {
                val (confirmedAt, hits) = measure(sample, tier)
                assertEquals("${sample.format} ${tier.name} hits", 14, hits)
                assertEquals("${sample.format} ${tier.name} confirmedAt", wantConfirm, confirmedAt)
            }
        }
    }

    @Test
    fun darkGateBoundaryIsTheMeasuredConstant() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        // A uniform plane's mean is its value: 69 is a dark
        // frame for the gate, 70 is not. (The gate itself is
        // exercised end-to-end by the tier table above — L3/L4
        // means land at 36-61, L2 at 80+.)
        val dark = ByteArray(1280 * 720) { 69 }
        val edge = ByteArray(1280 * 720) { 70 }
        assertEquals(69, averageLuminance(dark))
        assertEquals(70, averageLuminance(edge))
        assertTrue(averageLuminance(dark) < DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertTrue(averageLuminance(edge) !in 0 until DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
    }
}
