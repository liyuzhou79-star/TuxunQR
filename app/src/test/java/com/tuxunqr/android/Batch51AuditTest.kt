package com.tuxunqr.android

import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.PowerSaveThrottle
import com.tuxunqr.android.qr.ScanConfirmTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch-51 audit pins (v1.0.157): neither the small-code
 * version (.155) nor the motion-blur version (.156) changed
 * any production code — the release-level diff against
 * v1.0.154 shows app/src/main blob-identical except
 * data/Changelog.kt — so the decode cadence constants could
 * not have moved. These pins hold the constants and the
 * confirmation cadence rule (the rule the blur drill found
 * binding) to their audited values anyway, so a future edit
 * that moves one must do it on purpose and update this test.
 */
class Batch51AuditTest {

    @Test
    fun decodeCadenceConstantsUnchanged() {
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
    }

    @Test
    fun powerSaveTiersUnchanged() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0L))
        assertEquals(0L, throttle.intervalMs(9_999L))
        assertEquals(150L, throttle.intervalMs(10_000L))
        assertEquals(150L, throttle.intervalMs(29_999L))
        assertEquals(400L, throttle.intervalMs(30_000L))
        assertEquals(400L, throttle.intervalMs(59_999L))
        assertEquals(1_000L, throttle.intervalMs(60_000L))
        assertEquals(1_000L, throttle.intervalMs(600_000L))
    }

    @Test
    fun cadenceGapTruthTable() {
        // The rule the motion-blur drill found binding: a hit
        // gap counts toward a streak only when it is 1 frame
        // or a multiple of the full-plan cadence up to 64.
        assertTrue(ScanConfirmTracker.isCadenceGap(1L))
        assertFalse(ScanConfirmTracker.isCadenceGap(2L))
        assertFalse(ScanConfirmTracker.isCadenceGap(3L))
        assertTrue(ScanConfirmTracker.isCadenceGap(4L))
        assertFalse(ScanConfirmTracker.isCadenceGap(5L))
        assertTrue(ScanConfirmTracker.isCadenceGap(8L))
        assertTrue(ScanConfirmTracker.isCadenceGap(16L))
        assertTrue(ScanConfirmTracker.isCadenceGap(64L))
        assertFalse(ScanConfirmTracker.isCadenceGap(68L))
    }

    @Test
    fun requiredStreaksUnchanged() {
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(2, ScanConfirmTracker.requiredStreak("DATA_MATRIX"))
        assertEquals(2, ScanConfirmTracker.requiredStreak("NOISE"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("CODE_128"))
        assertEquals(3, ScanConfirmTracker.requiredStreak(null))
    }

    @Test
    fun periodThreeHitsNeverConfirmButCadenceHitsDo() {
        // The blur bench's signature pattern: the same QR hit
        // every 3rd frame (the sharpest wobble phase) must
        // never confirm — each gap of 3 restarts the streak.
        val qr = DecodedCode("https://example.com/drill", "QR_CODE")
        val sparse = ScanConfirmTracker()
        var emitted = 0
        for (i in 0 until 14) {
            if (sparse.onFrame(if (i % 3 == 0) qr else null) != null) emitted++
        }
        assertEquals(0, emitted)
        // The same code on the full-plan cadence (gap 4) does
        // confirm: hits at frames 0 and 4 make the 2D streak.
        val cadenced = ScanConfirmTracker()
        assertNull(cadenced.onFrame(qr))
        repeat(3) { assertNull(cadenced.onFrame(null)) }
        assertEquals(qr, cadenced.onFrame(qr))
    }
}
