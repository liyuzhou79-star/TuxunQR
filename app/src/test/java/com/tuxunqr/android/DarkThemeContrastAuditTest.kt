package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanOverlayLogic
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.139: the four-theme contrast audit, round three — the
 * first two rounds (.44 scan page, .68 appearance) predate the
 * batch-34 surfaces, so this pass covers every colour pair
 * those surfaces actually exercise, in dark AND light mode,
 * plus the camera-imagery worst cases for the freeze layer.
 * Hex values are copied from ui/theme/Theme.kt; roles the
 * schemes do not override carry the M3 baseline defaults (the
 * AuditTest convention: change both places together).
 *
 * Findings, all measured with the WCAG formula below:
 * - Every themed pair passes in all eight schemes (payment
 *   banner, login explain page, encrypted/noise forms, today
 *   card, permission page, action tiles — all standard pairs).
 * - The old success green 0xFF4CAF50 measured 2.78:1 against
 *   white: under the 3:1 graphical threshold for the freeze
 *   marker's disc boundary on a bright frame, the selected
 *   marker's white centre dot, and the confirm check on its
 *   white disc. Fixed in one place: SUCCESS_GREEN_ARGB is now
 *   0xFF388E3C (4.12:1 on white, 5.10:1 on black).
 * - The freeze layer's two small labels sat at 85% white with
 *   no backing directly on the frozen frame — 1.0:1 on a white
 *   frame. They now carry the same 55%-black chip as the code
 *   text above them, at full white (4.74:1 worst case; the 85%
 *   alpha on the same chip would still be 3.94:1, which is why
 *   the alpha went too).
 */
class DarkThemeContrastAuditTest {

    private data class Scheme(
        val name: String,
        val background: Long,
        val onSurface: Long,
        val onSurfaceVariant: Long,
        val surfaceContainerLow: Long,
        val onSecondaryContainer: Long,
        val secondaryContainer: Long,
        val primary: Long,
        val error: Long,
        val onErrorContainer: Long,
        val errorContainer: Long,
        val outline: Long
    )

    // M3 baseline defaults for non-overridden roles:
    // light — surface FFFBFE, onSurface 1C1B1F, onSurfaceVariant
    // 49454F, surfaceContainerLow F7F2FA, onSecondaryContainer
    // 1D192B, error B3261E, errorContainer F9DEDC,
    // onErrorContainer 410E0B, outline 79747E.
    // dark — surface 141218, onSurface E6E1E5, onSurfaceVariant
    // CAC4D0, surfaceContainerLow 1D1B20, onSecondaryContainer
    // E8DEF8, error F2B8B5, errorContainer 8C1D18,
    // onErrorContainer F9DEDC, outline 938F99.
    private val schemes = listOf(
        Scheme(
            "purple light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFE8DEF8, 0xFF6C4CE0,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme(
            "purple dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF4A4458, 0xFFD0BCFF,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme(
            "mono light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFEEEEEE, 0xFF1B1B1B,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme(
            "mono dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF2C2C2C, 0xFFE6E6E6,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme(
            "pink light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFF9DEE7, 0xFFC2185B,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme(
            "pink dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF5D3F47, 0xFFFFB1C8,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        ),
        Scheme(
            "blue light", 0xFFFFFBFE, 0xFF1C1B1F, 0xFF49454F,
            0xFFF7F2FA, 0xFF1D192B, 0xFFDCE9F7, 0xFF1565C0,
            0xFFB3261E, 0xFF410E0B, 0xFFF9DEDC, 0xFF79747E
        ),
        Scheme(
            "blue dark", 0xFF141218, 0xFFE6E1E5, 0xFFCAC4D0,
            0xFF1D1B20, 0xFFE8DEF8, 0xFF38485D, 0xFFA8C7FF,
            0xFFF2B8B5, 0xFFF9DEDC, 0xFF8C1D18, 0xFF938F99
        )
    )

    @Test
    fun batch34SurfacePairsPassInAllEightSchemes() {
        for (s in schemes) {
            // Action tiles (result page): onSecondaryContainer text
            // and icons on secondaryContainer.
            assertTrue(
                "${s.name} secondaryContainer pair " +
                    ContrastLogic.ratio(s.onSecondaryContainer, s.secondaryContainer),
                ContrastLogic.meetsAA(s.onSecondaryContainer, s.secondaryContainer)
            )
            // Secondary text (login page, today card, hints) on the
            // page background and on low cards.
            assertTrue(
                "${s.name} onSurfaceVariant on background " +
                    ContrastLogic.ratio(s.onSurfaceVariant, s.background),
                ContrastLogic.meetsAA(s.onSurfaceVariant, s.background)
            )
            assertTrue(
                "${s.name} onSurfaceVariant on card " +
                    ContrastLogic.ratio(s.onSurfaceVariant, s.surfaceContainerLow),
                ContrastLogic.meetsAA(s.onSurfaceVariant, s.surfaceContainerLow)
            )
            // Body text on cards; primary as text on both grounds
            // (login page icon/actions, links).
            assertTrue(
                "${s.name} onSurface on card " +
                    ContrastLogic.ratio(s.onSurface, s.surfaceContainerLow),
                ContrastLogic.meetsAA(s.onSurface, s.surfaceContainerLow)
            )
            assertTrue(
                "${s.name} primary on background " +
                    ContrastLogic.ratio(s.primary, s.background),
                ContrastLogic.meetsAA(s.primary, s.background)
            )
            assertTrue(
                "${s.name} primary on card " +
                    ContrastLogic.ratio(s.primary, s.surfaceContainerLow),
                ContrastLogic.meetsAA(s.primary, s.surfaceContainerLow)
            )
            // Error text (encrypted-form failures) and error
            // container pairs.
            assertTrue(
                "${s.name} error on background " +
                    ContrastLogic.ratio(s.error, s.background),
                ContrastLogic.meetsAA(s.error, s.background)
            )
            assertTrue(
                "${s.name} errorContainer pair " +
                    ContrastLogic.ratio(s.onErrorContainer, s.errorContainer),
                ContrastLogic.meetsAA(s.onErrorContainer, s.errorContainer)
            )
            // Dividers / icon outlines only need the 3:1
            // graphical threshold.
            assertTrue(
                "${s.name} outline on background " +
                    ContrastLogic.ratio(s.outline, s.background),
                ContrastLogic.ratio(s.outline, s.background) >= 3.0
            )
        }
    }

    @Test
    fun successGreenNowReadsAtBothCameraExtremes() {
        assertEquals(0xFF388E3CL, ScanOverlayLogic.SUCCESS_GREEN_ARGB)
        val green = ScanOverlayLogic.SUCCESS_GREEN_ARGB
        // On the white confirm disc (and as the marker boundary
        // on a bright frame): graphical threshold 3:1.
        assertTrue(
            "green on white " + ContrastLogic.ratio(green, 0xFFFFFFFF),
            ContrastLogic.ratio(green, 0xFFFFFFFF) >= 3.0
        )
        // The selected marker's white centre dot on the green.
        assertTrue(
            "white dot on green " + ContrastLogic.ratio(0xFFFFFFFF, green),
            ContrastLogic.ratio(0xFFFFFFFF, green) >= 3.0
        )
        // On black (frame flash, success icon over a dark frame):
        // full AA, as before.
        assertTrue(
            "green on black " + ContrastLogic.ratio(green, 0xFF000000),
            ContrastLogic.ratio(green, 0xFF000000) >= 4.5
        )
        // The defect this replaces, kept measured: the old green
        // was under the graphical threshold against white.
        assertTrue(
            "old green on white " + ContrastLogic.ratio(0xFF4CAF50, 0xFFFFFFFF),
            ContrastLogic.ratio(0xFF4CAF50, 0xFFFFFFFF) < 3.0
        )
    }

    @Test
    fun freezeLayerLabelsSurviveAWhiteFrame() {
        // Worst case: a pure-white frozen frame under the 55%
        // black chip composites to sRGB 0x73 grey. Full-white
        // text on it (the code text, the two small labels after
        // this fix, and the rotating-tips capsule, which uses
        // the same chip) clears AA.
        val chipOverWhite = 0xFF737373L
        assertTrue(
            "white on chip over white frame " +
                ContrastLogic.ratio(0xFFFFFFFF, chipOverWhite),
            ContrastLogic.meetsAA(0xFFFFFFFF, chipOverWhite)
        )
        // Why the fix also dropped the 85% alpha: 85% white
        // composited over that chip is 0xEA grey — 3.94:1,
        // still short of AA for label text.
        assertTrue(
            "85% white on chip " + ContrastLogic.ratio(0xFFEAEAEA, chipOverWhite),
            ContrastLogic.ratio(0xFFEAEAEA, chipOverWhite) < 4.5
        )
        // And the pre-fix state, kept measured: 85% white with
        // no chip at all on a white frame is 1.0:1 — invisible.
        assertEquals(
            1.0,
            ContrastLogic.ratio(0xFFFFFFFF, 0xFFFFFFFF),
            0.01
        )
    }
}
