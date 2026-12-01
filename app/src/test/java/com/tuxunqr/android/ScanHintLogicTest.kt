package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanHintLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.127: the rotating no-hit hints. The decision is pure —
 * these tests pin the timing (nothing before 8 s), the rotation
 * order and wrap, and the dark hint's priority, so the display
 * layer can never drift into nagging or into fighting the
 * dedicated low-light card.
 */
class ScanHintLogicTest {

    @Test
    fun nothingBeforeTheFirstThreshold() {
        assertNull(ScanHintLogic.hintAt(0L, darkApplicable = false))
        assertNull(ScanHintLogic.hintAt(7_999L, darkApplicable = false))
        // Even a dark scene stays quiet before the threshold:
        // the dedicated low-light card owns the early seconds.
        assertNull(ScanHintLogic.hintAt(7_999L, darkApplicable = true))
    }

    @Test
    fun rotationOrderAndWrap() {
        val f = ScanHintLogic.FIRST_AFTER_MS
        val r = ScanHintLogic.ROTATE_MS
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(f, false))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(f + r - 1, false))
        assertEquals(ScanHintLogic.Hint.NOISE, ScanHintLogic.hintAt(f + r, false))
        assertEquals(ScanHintLogic.Hint.STEADY, ScanHintLogic.hintAt(f + 2 * r, false))
        assertEquals(ScanHintLogic.Hint.GALLERY, ScanHintLogic.hintAt(f + 3 * r, false))
        // Wraps back to the start after one full round.
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(f + 4 * r, false))
        assertEquals(ScanHintLogic.Hint.NOISE, ScanHintLogic.hintAt(f + 5 * r, false))
    }

    @Test
    fun darkOutranksRotationAtAnySlot() {
        val f = ScanHintLogic.FIRST_AFTER_MS
        val r = ScanHintLogic.ROTATE_MS
        for (slot in 0..7) {
            assertEquals(
                ScanHintLogic.Hint.DARK,
                ScanHintLogic.hintAt(f + slot * r, darkApplicable = true)
            )
        }
        // The moment the dark condition clears, the rotation
        // resumes at the slot the clock says — no state is kept.
        assertEquals(
            ScanHintLogic.Hint.STEADY,
            ScanHintLogic.hintAt(f + 2 * r, darkApplicable = false)
        )
    }

    @Test
    fun everyHintHasOnePlainSentence() {
        for (hint in ScanHintLogic.Hint.entries) {
            val text = ScanHintLogic.text(hint)
            assertTrue(text.isNotBlank())
            assertTrue(!text.contains("\n"))
        }
        // The dark hint and the low-light card say the same
        // sentence, so the two surfaces never contradict.
        assertEquals(
            "太暗了，開手電筒看得更清",
            ScanHintLogic.text(ScanHintLogic.Hint.DARK)
        )
    }
}
