package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanOverlayLogic
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.44 scan-page visual consistency audit, pinned: every accent
 * the scan page draws straight onto the camera image (viewfinder
 * frame, scan line, slider, switch) goes through ScanOverlayLogic's
 * 3:1-against-black gate, and the white on-preview labels rely on
 * the dim + gradient scrim stack whose worst case this file models.
 */
class ScanVisualAuditTest {

    // The eight schemes' primaries, copied from Theme.kt (same
    // convention as AuditTest: change both places together).
    private val primaries = linkedMapOf(
        "purple light" to 0xFF6C4CE0L,
        "purple dark" to 0xFFD0BCFFL,
        "mono light" to 0xFF1B1B1BL,
        "mono dark" to 0xFFE6E6E6L,
        "pink light" to 0xFFC2185BL,
        "pink dark" to 0xFFFFB1C8L,
        "blue light" to 0xFF1565C0L,
        "blue dark" to 0xFFA8C7FFL
    )

    @Test
    fun everySchemeAccentPassesTheBlackGateAfterTreatment() {
        for ((name, primary) in primaries) {
            val treated = ScanOverlayLogic.frameColorArgb(primary)
            assertTrue(
                "$name accent vs black",
                ContrastLogic.ratio(treated, ScanOverlayLogic.BLACK_ARGB) >=
                    ScanOverlayLogic.MIN_FRAME_CONTRAST
            )
        }
    }

    @Test
    fun onlyMonoLightFallsBackToWhite() {
        for ((name, primary) in primaries) {
            val treated = ScanOverlayLogic.frameColorArgb(primary)
            if (name == "mono light") {
                assertEquals(ScanOverlayLogic.FALLBACK_FRAME_ARGB, treated)
            } else {
                assertEquals("$name keeps its primary", primary, treated)
            }
        }
    }

    @Test
    fun successGreenReadsOnBlack() {
        // The one hard-coded colour on the page: a semantic success
        // green, identical in every theme by design, owned by
        // ScanOverlayLogic.SUCCESS_GREEN_ARGB since v1.0.139.
        assertTrue(ContrastLogic.ratio(0xFF388E3C, 0xFF000000) >= 4.5)
    }

    @Test
    fun whiteLabelsNeedTheScrimStack() {
        // Worst case model: a pure-white scene seen through black
        // layers. One 45% dim layer transmits 0.55 of the light
        // (sRGB grey 0x8C) — white text on it is ~3.4:1, short of
        // AA for body text. The dim plus the 50% gradient scrim
        // transmits 0.55 × 0.50 = 0.275 (grey 0x46) — ~9.4:1.
        val singleLayer = ContrastLogic.ratio(0xFFFFFFFF, 0xFF8C8C8C)
        assertTrue("single dim layer stays under AA", singleLayer < 4.5)
        val stacked = ContrastLogic.ratio(0xFFFFFFFF, 0xFF464646)
        assertTrue("dim + scrim clears AA", stacked >= 4.5)
    }
}
