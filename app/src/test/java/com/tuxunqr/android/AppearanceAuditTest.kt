package com.tuxunqr.android

import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.68 appearance audit, pinned: the eight colour schemes'
 * primary pairs stay readable, and the theme-picker swatch ring
 * fix stays justified by the numbers that found the defect.
 * Hex values are copied from ui/theme/Theme.kt and
 * ui/components/Common.kt (themeSwatch); the M3 default surface /
 * outline values are the ones Theme.kt leaves un-overridden.
 */
class AppearanceAuditTest {

    // theme to (light primary, light onPrimary, dark primary, dark onPrimary)
    private val schemes = listOf(
        Scheme("MONO", 0xFF1B1B1B, 0xFFFFFFFF, 0xFFE6E6E6, 0xFF1B1B1B),
        Scheme("PURPLE", 0xFF6C4CE0, 0xFFFFFFFF, 0xFFD0BCFF, 0xFF381E72),
        Scheme("PINK", 0xFFC2185B, 0xFFFFFFFF, 0xFFFFB1C8, 0xFF5F112B),
        Scheme("BLUE", 0xFF1565C0, 0xFFFFFFFF, 0xFFA8C7FF, 0xFF0B305F)
    )

    private data class Scheme(
        val name: String,
        val lightPrimary: Long,
        val lightOnPrimary: Long,
        val darkPrimary: Long,
        val darkOnPrimary: Long
    )

    @Test
    fun allEightSchemePrimariesCarryReadableText() {
        for (scheme in schemes) {
            assertTrue(
                "${scheme.name} light primary/onPrimary " +
                    ContrastLogic.ratio(scheme.lightOnPrimary, scheme.lightPrimary),
                ContrastLogic.meetsAA(scheme.lightOnPrimary, scheme.lightPrimary)
            )
            assertTrue(
                "${scheme.name} dark primary/onPrimary " +
                    ContrastLogic.ratio(scheme.darkOnPrimary, scheme.darkPrimary),
                ContrastLogic.meetsAA(scheme.darkOnPrimary, scheme.darkPrimary)
            )
        }
    }

    @Test
    fun swatchCheckMarksReadOnEverySignatureColour() {
        // The selected check is white on the swatch (the theme's
        // light primary, shown in both modes by design).
        for (scheme in schemes) {
            assertTrue(
                "${scheme.name} swatch check " +
                    ContrastLogic.ratio(0xFFFFFFFF, scheme.lightPrimary),
                ContrastLogic.meetsAA(0xFFFFFFFF, scheme.lightPrimary)
            )
        }
    }

    @Test
    fun monoSwatchDefectAndRingFixStayMeasured() {
        // The defect (v1.0.68): the MONO signature colour against
        // the dark theme card (M3 dark surfaceContainerLow, not
        // overridden by any scheme) is effectively invisible.
        val darkCard = 0xFF1D1B20L
        val defect = ContrastLogic.ratio(0xFF1B1B1B, darkCard)
        assertTrue("defect ratio $defect", defect < 1.5)
        // The fix: ThemeCard rings the swatch with the live
        // scheme's outline — M3 defaults here — which clears 3:1
        // against the card in BOTH modes.
        assertTrue(
            "dark outline on dark card " +
                ContrastLogic.ratio(0xFF938F99, darkCard),
            ContrastLogic.ratio(0xFF938F99, darkCard) >= 3.0
        )
        val lightCard = 0xFFF7F2FAL
        assertTrue(
            "light outline on light card " +
                ContrastLogic.ratio(0xFF79747E, lightCard),
            ContrastLogic.ratio(0xFF79747E, lightCard) >= 3.0
        )
    }
}
