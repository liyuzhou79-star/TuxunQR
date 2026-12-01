package com.tuxunqr.android

import com.tuxunqr.android.qr.BatchDeduper
import com.tuxunqr.android.qr.DecodePlan
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Batch-50 audit pins (v1.0.154): the two production changes
 * of the batch were scheduling/bookkeeping only, and this
 * test pins the shape they must not have disturbed.
 *
 *  - The attempt PLAN itself is untouched by the low-light
 *    work: the dark-frame widening lives inside the NORMAL
 *    attempt's enhancement-look gate in QrCodec, not in
 *    [DecodePlan.attemptsFor]. The attempt lists at the
 *    representative frame indices are pinned verbatim.
 *  - The cost constants stand where the drills measured
 *    them (FULL_PLAN_EVERY / MIRRORED_EVERY / power-save
 *    tiers are also pinned in DecodeHealthAuditTest; the
 *    dark threshold in LowLightDrillTest).
 *  - The window deduper's prune threshold is the audited 64:
 *    below it no pruning ever runs, above it only expired
 *    entries go (LongScanStabilityDrillTest pins the
 *    behaviour).
 */
class Batch50AuditTest {

    @Test
    fun attemptPlanShapeIsUnchanged() {
        val n = DecodePlan.Attempt.NORMAL
        val r = DecodePlan.Attempt.ROTATED
        val c = DecodePlan.Attempt.CENTER_CROP
        val m = DecodePlan.Attempt.MIRRORED
        val i = DecodePlan.Attempt.INVERTED
        assertEquals(listOf(n, i), DecodePlan.attemptsFor(1L, true))
        assertEquals(listOf(n), DecodePlan.attemptsFor(1L, false))
        assertEquals(listOf(n, r, c, i), DecodePlan.attemptsFor(4L, true))
        assertEquals(listOf(n, r, c, m, i), DecodePlan.attemptsFor(16L, true))
        assertEquals(listOf(n, r, c, m, i), DecodePlan.attemptsFor(0L, true))
    }

    @Test
    fun batchFiftyConstantsStand() {
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(64, BatchDeduper.PRUNE_WHEN_OVER)
    }
}
