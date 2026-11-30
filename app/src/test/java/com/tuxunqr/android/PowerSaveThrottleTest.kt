package com.tuxunqr.android

import com.tuxunqr.android.qr.PowerSaveThrottle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.38: the power-save throttle state machine, fake clock. */
class PowerSaveThrottleTest {

    @Test
    fun theFirstTenSecondsRunAtFullSpeed() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(1))
        assertTrue(throttle.shouldDecode(5_000))
        assertTrue(throttle.shouldDecode(9_999))
        assertEquals(0L, throttle.intervalMs(9_999))
    }

    @Test
    fun afterTenIdleSecondsAttemptsSpaceTo150ms() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(9_999)) // last attempt
        assertEquals(150L, throttle.intervalMs(10_000))
        assertFalse(throttle.shouldDecode(10_100)) // 101 ms since attempt
        assertTrue(throttle.shouldDecode(10_149)) // exactly 150 ms
        assertFalse(throttle.shouldDecode(10_200))
        assertTrue(throttle.shouldDecode(10_299))
    }

    @Test
    fun afterThirtyIdleSecondsAttemptsSpaceTo400ms() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(30_000))
        assertEquals(400L, throttle.intervalMs(30_100))
        assertFalse(throttle.shouldDecode(30_399))
        assertTrue(throttle.shouldDecode(30_400))
    }

    @Test
    fun afterSixtyIdleSecondsAttemptsCapAtOneSecond() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(60_000))
        assertEquals(1_000L, throttle.intervalMs(60_500))
        assertFalse(throttle.shouldDecode(60_999))
        assertTrue(throttle.shouldDecode(61_000))
        // The cap holds however long the idle stretch gets.
        assertEquals(1_000L, throttle.intervalMs(600_000))
        assertTrue(throttle.shouldDecode(600_000))
        assertFalse(throttle.shouldDecode(600_999))
        assertTrue(throttle.shouldDecode(601_000))
    }

    @Test
    fun aDecodeRestoresFullSpeedAtOnce() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(120_000)) // deep in tier 3
        throttle.onDecoded(120_000)
        assertEquals(0L, throttle.intervalMs(120_001))
        assertTrue(throttle.shouldDecode(120_001))
        assertTrue(throttle.shouldDecode(120_002))
        // And the idle clock runs from the decode, not from before.
        assertEquals(0L, throttle.intervalMs(129_999))
        assertEquals(150L, throttle.intervalMs(130_000))
    }

    @Test
    fun resetStartsFromACleanSlate() {
        val throttle = PowerSaveThrottle()
        assertTrue(throttle.shouldDecode(0))
        assertTrue(throttle.shouldDecode(120_000))
        throttle.reset()
        assertTrue(throttle.shouldDecode(120_001))
        assertTrue(throttle.shouldDecode(120_002))
        assertEquals(0L, throttle.intervalMs(120_003))
    }
}
