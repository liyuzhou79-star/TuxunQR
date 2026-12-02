package com.tuxunqr.android

import com.tuxunqr.android.qr.WeChatCadenceGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The WeChat cadence gate (v1.0.168): at most one native call
 * in flight, and results that land after a scan reset are
 * stale and must be dropped.
 */
class WeChatCadenceGateTest {

    @Test
    fun firstDispatchSucceedsAndBlocksTheNext() {
        val gate = WeChatCadenceGate()
        val token = gate.tryDispatch()
        assertNotNull(token)
        assertTrue(gate.isInFlight())
        assertNull(gate.tryDispatch())
    }

    @Test
    fun completeFreesTheGateAndAcceptsCurrentResults() {
        val gate = WeChatCadenceGate()
        val token = gate.tryDispatch()!!
        assertTrue(gate.complete(token))
        assertFalse(gate.isInFlight())
        assertNotNull(gate.tryDispatch())
    }

    @Test
    fun invalidateMakesAnInFlightResultStale() {
        val gate = WeChatCadenceGate()
        val token = gate.tryDispatch()!!
        gate.invalidate()
        assertFalse(gate.complete(token))
        // The gate is still freed for the next generation.
        assertFalse(gate.isInFlight())
        val next = gate.tryDispatch()
        assertNotNull(next)
        assertTrue(gate.complete(next!!))
    }

    @Test
    fun invalidateWithoutFlightKeepsGateUsable() {
        val gate = WeChatCadenceGate()
        gate.invalidate()
        gate.invalidate()
        val token = gate.tryDispatch()
        assertNotNull(token)
        assertTrue(gate.complete(token!!))
    }

    @Test
    fun generationsAdvanceMonotonically() {
        val gate = WeChatCadenceGate()
        val t1 = gate.tryDispatch()!!
        assertTrue(gate.complete(t1))
        gate.invalidate()
        val t2 = gate.tryDispatch()!!
        assertEquals(t1 + 1, t2)
        assertTrue(gate.complete(t2))
    }
}
