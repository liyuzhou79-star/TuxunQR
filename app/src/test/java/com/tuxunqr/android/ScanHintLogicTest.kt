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
        // v1.0.136: the rotation leads with the measured top
        // failure causes from the batch-44 degradation drills —
        // moire on screens, glare, keystone angle, paper shadow
        // and creases — right after the framing hint.
        val f = ScanHintLogic.FIRST_AFTER_MS
        val r = ScanHintLogic.ROTATE_MS
        val order = listOf(
            ScanHintLogic.Hint.CLOSER,
            ScanHintLogic.Hint.SCREEN,
            ScanHintLogic.Hint.GLARE,
            ScanHintLogic.Hint.ANGLE,
            ScanHintLogic.Hint.PAPER,
            ScanHintLogic.Hint.NOISE,
            ScanHintLogic.Hint.STEADY,
            ScanHintLogic.Hint.GALLERY
        )
        assertEquals(order, ScanHintLogic.ROTATION)
        order.forEachIndexed { slot, hint ->
            assertEquals(hint, ScanHintLogic.hintAt(f + slot * r, false))
            assertEquals(hint, ScanHintLogic.hintAt(f + (slot + 1) * r - 1, false))
        }
        // Wraps back to the start after one full round.
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(f + 8 * r, false))
        assertEquals(ScanHintLogic.Hint.SCREEN, ScanHintLogic.hintAt(f + 9 * r, false))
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
            ScanHintLogic.Hint.GLARE,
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
        // The batch-44-aligned hints keep their measured-cause
        // wording (v1.0.136).
        assertEquals(
            "拍屏幕上的碼有波紋時，稍微傾斜手機或離遠一點",
            ScanHintLogic.text(ScanHintLogic.Hint.SCREEN)
        )
        assertEquals(
            "有反光亮斑時，傾斜一下手機避開它",
            ScanHintLogic.text(ScanHintLogic.Hint.GLARE)
        )
        assertEquals(
            "盡量正對著碼，拍得太斜會認不出",
            ScanHintLogic.text(ScanHintLogic.Hint.ANGLE)
        )
        assertEquals(
            "紙上的碼有陰影或折痕時，把紙展平、避開陰影",
            ScanHintLogic.text(ScanHintLogic.Hint.PAPER)
        )
    }
}
