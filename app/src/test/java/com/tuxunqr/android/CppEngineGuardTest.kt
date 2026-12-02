package com.tuxunqr.android

import com.tuxunqr.android.qr.CppEngineGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.174: the cpp engine's fault policy, pinned in full.
 * Before this version any single failure — including one
 * native read throwing on one bad hit — latched the primary
 * engine off for the whole session (the failure shape that
 * kept GS1 DataBar banned until the JNI name table was
 * patched in v1.0.173). The policy now separates the kinds:
 * construction failures latch, single read failures only
 * void that read, and the latch is reserved for a .so that
 * has never once worked.
 */
class CppEngineGuardTest {

    @Test
    fun constructionFailureLatchesImmediately() {
        val guard = CppEngineGuard()
        assertFalse(guard.latched)
        guard.onConstructionFailure()
        assertTrue(guard.latched)
    }

    @Test
    fun singleReadFailureAfterSuccessNeverLatches() {
        // The DataBar-variant shape, defused: the engine has
        // worked, then reads start throwing (a hypothetical
        // unmapped return). However many throw, the engine
        // stays live — each voided read just falls back to
        // the Java chain for that frame.
        val guard = CppEngineGuard()
        guard.onReadSuccess()
        repeat(50) { guard.onReadFailure() }
        assertFalse(guard.latched)
        assertEquals(50, guard.readFailures)
        assertEquals(50, guard.consecutiveReadFailures)
    }

    @Test
    fun neverSucceededEngineLatchesAtTheThreshold() {
        val guard = CppEngineGuard()
        repeat(CppEngineGuard.LATCH_AFTER_CONSECUTIVE_FAILURES - 1) {
            guard.onReadFailure()
        }
        assertFalse(
            "below the threshold the engine still gets its chance",
            guard.latched
        )
        guard.onReadFailure()
        assertTrue(
            "a .so that has never once worked is broken, not unlucky",
            guard.latched
        )
    }

    @Test
    fun successResetsTheConsecutiveCount() {
        val guard = CppEngineGuard()
        repeat(3) { guard.onReadFailure() }
        assertEquals(3, guard.consecutiveReadFailures)
        guard.onReadSuccess()
        assertEquals(0, guard.consecutiveReadFailures)
        assertEquals(3, guard.readFailures)
        assertFalse(guard.latched)
    }

    @Test
    fun emptyReadsAreSuccesses() {
        // A read that returns nothing still proves the native
        // call works; a streak of empty frames must never be
        // mistaken for a broken engine.
        val guard = CppEngineGuard()
        repeat(20) { guard.onReadSuccess() }
        assertFalse(guard.latched)
        assertEquals(0, guard.readFailures)
    }

    @Test
    fun droppedResultsAreCountedAndHarmless() {
        val guard = CppEngineGuard()
        guard.onReadSuccess()
        repeat(3) { guard.onResultDropped() }
        assertEquals(3, guard.droppedResults)
        assertFalse(guard.latched)
        assertEquals(0, guard.readFailures)
    }

    @Test
    fun latchIsSticky() {
        val guard = CppEngineGuard()
        guard.onConstructionFailure()
        guard.onReadSuccess()
        guard.onReadFailure()
        assertTrue(guard.latched)
    }
}
