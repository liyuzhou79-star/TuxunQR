package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanHintLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.127: the rotating no-hit hints. The decision is pure —
 * these tests pin the timing (nothing before 8 s) and the
 * rotation order and wrap, so the display layer can never drift
 * into nagging.
 *
 * v1.0.215: the ninth, DARK, hint is gone — its call-site
 * condition could never hold (the low-light card shows under
 * exactly the dark conditions the hint required, so the
 * conjunction was always false), and the card is the dark
 * signal now. The rotation covers only what the card does not
 * say, in every light.
 */
class ScanHintLogicTest {

    @Test
    fun nothingBeforeTheFirstThreshold() {
        assertNull(ScanHintLogic.hintAt(0L))
        assertNull(ScanHintLogic.hintAt(7_999L))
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
            assertEquals(hint, ScanHintLogic.hintAt(f + slot * r))
            assertEquals(hint, ScanHintLogic.hintAt(f + (slot + 1) * r - 1))
        }
        // Wraps back to the start after one full round.
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(f + 8 * r))
        assertEquals(ScanHintLogic.Hint.SCREEN, ScanHintLogic.hintAt(f + 9 * r))
    }

    @Test
    fun rotationHasEightHintsNoDarkBranch() {
        // v1.0.215: Hint.DARK was removed — the low-light card
        // owns the dark scene, so the rotation must be exactly
        // these eight, with no dark short-circuit anywhere.
        assertEquals(8, ScanHintLogic.Hint.entries.size)
        assertTrue(ScanHintLogic.Hint.entries.none { it.name == "DARK" })
        assertEquals(8, ScanHintLogic.ROTATION.size)
        // The rotation is clock-driven and stateless: the same
        // wait always lands on the same slot, dark or not.
        val f = ScanHintLogic.FIRST_AFTER_MS
        val r = ScanHintLogic.ROTATE_MS
        assertEquals(ScanHintLogic.Hint.GLARE, ScanHintLogic.hintAt(f + 2 * r))
    }

    @Test
    fun everyHintHasOnePlainSentence() {
        for (hint in ScanHintLogic.Hint.entries) {
            val text = ScanHintLogic.text(hint)
            assertTrue(text.isNotBlank())
            assertTrue(!text.contains("\n"))
        }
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
