package com.tuxunqr.android

import com.tuxunqr.android.qr.AutoTorchLogic
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.PowerSaveThrottle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 62, v1.0.189 — power-save and background audit.
 *
 * PowerSaveThrottleTest (v1.0.38) already pins the three tiers
 * in the large, but two boundary spots were only ever checked
 * one step inside the tier (30_100 for the 400 ms tier,
 * 60_500 for the 1 s tier) and the tier-2/3 edge frames were
 * never exercised; this class closes those gaps and pins the
 * dark-frame / throttle interplay: the enhancement looks run
 * inside a decode, the throttle sits in front of it, and the
 * two luminance thresholds are deliberately different numbers
 * (70 spends decoder time, 55 decides a user-visible hint).
 * No production change rides with this version — the re-read
 * found the wiring sound; see CHECKPOINT.md for the audit.
 */
class Batch62PowerSaveTest {

    @Test
    fun tierBoundariesAreExactAtTenThirtyAndSixtySeconds() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        // Exactly on the boundary the next tier already applies:
        // idle == 10_000 -> 150 ms, == 30_000 -> 400 ms,
        // == 60_000 -> 1_000 ms (strict < in intervalMs).
        assertEquals(150L, throttle.intervalMs(10_000))
        assertEquals(400L, throttle.intervalMs(30_000))
        assertEquals(1_000L, throttle.intervalMs(60_000))
        // And one millisecond inside each tier still holds.
        assertEquals(0L, throttle.intervalMs(9_999))
        assertEquals(150L, throttle.intervalMs(29_999))
        assertEquals(400L, throttle.intervalMs(59_999))
    }

    @Test
    fun tierTwoEdgeFramesPassExactlyAt400ms() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(30_400)) // last attempt
        assertFalse(throttle.shouldDecode(30_799)) // 399 ms later
        assertTrue(throttle.shouldDecode(30_800)) // exactly 400 ms
        assertFalse(throttle.shouldDecode(31_199))
        assertTrue(throttle.shouldDecode(31_200))
    }

    @Test
    fun tierThreeEdgeFramesPassExactlyAtOneSecond() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(61_000)) // last attempt
        assertFalse(throttle.shouldDecode(61_999)) // 999 ms later
        assertTrue(throttle.shouldDecode(62_000)) // exactly 1_000 ms
        assertFalse(throttle.shouldDecode(62_999))
        assertTrue(throttle.shouldDecode(63_000))
    }

    @Test
    fun decodeDeepInTierThreeRestoresFullSpeedFromThatMoment() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(120_000))
        throttle.onDecoded(120_000)
        assertEquals(0L, throttle.intervalMs(120_001))
        assertTrue(throttle.shouldDecode(120_001))
        // The idle clock restarts at the decode: 10 s later the
        // 150 ms tier begins, not a moment sooner.
        assertEquals(0L, throttle.intervalMs(129_999))
        assertEquals(150L, throttle.intervalMs(130_000))
        // And the 400 ms tier begins 30 s after the decode.
        assertEquals(150L, throttle.intervalMs(149_999))
        assertEquals(400L, throttle.intervalMs(150_000))
    }

    @Test
    fun darkLooksThresholdSitsAboveTheHintThreshold() {
        // The two numbers are deliberately different: 70 is the
        // DecodePlan line for spending decoder time on the
        // enhancement looks, 55 is the LowLightTracker line for
        // showing the user a dark-scene hint. A sample of 69 is
        // dark enough for the looks but sits in the tracker's
        // dead band (55..79), so it must never switch the hint
        // on — it only resets the dark streak.
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        val tracker = LowLightTracker()
        repeat(3) { assertFalse(tracker.record(69)) }
        assertFalse(tracker.isLowLight)
        // Three genuinely dark samples switch the hint on.
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertTrue(tracker.record(54))
        // One clearly bright sample switches it straight off.
        assertFalse(tracker.record(80))
    }

    @Test
    fun lowLightStreakNeedsThreeConsecutiveDarkSamples() {
        val tracker = LowLightTracker()
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        // A mid-band sample (55..79) resets the streak without
        // touching the verdict.
        assertFalse(tracker.record(70))
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertFalse(tracker.isLowLight)
        assertTrue(tracker.record(54))
        tracker.reset()
        assertFalse(tracker.isLowLight)
        assertFalse(tracker.record(54))
    }

    @Test
    fun rebindResetCoversThrottleTrackerAndAutoTorch() {
        // The rebind path (ScanScreen LaunchedEffect) resets all
        // three state machines together; each must come back as
        // if the page had just opened.
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(120_000))
        val tracker = LowLightTracker()
        repeat(3) { tracker.record(54) }
        assertTrue(tracker.isLowLight)
        val autoTorch = AutoTorchLogic()
        assertEquals(AutoTorchLogic.Action.TURN_ON, autoTorch.onSample(true))

        throttle.reset()
        tracker.reset()
        autoTorch.reset()

        assertTrue(throttle.shouldDecode(120_001))
        assertTrue(throttle.shouldDecode(120_002))
        assertEquals(0L, throttle.intervalMs(120_003))
        assertFalse(tracker.isLowLight)
        assertEquals(AutoTorchLogic.Action.TURN_ON, autoTorch.onSample(true))
    }
}
