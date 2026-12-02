package com.tuxunqr.android

import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.181: the four-theme contrast audit, round four — a
 * recomputation of the pairs the surfaces added since the
 * round-three audit (v1.0.139, DarkThemeContrastAuditTest)
 * actually exercise, in all eight schemes (four themes ×
 * light/dark), with the same WCAG formula and thresholds:
 * 4.5:1 for text, 3:1 for graphical elements.
 *
 * Hex values are copied from ui/theme/Theme.kt; roles the
 * schemes do not override carry the M3 baseline defaults
 * (surfaceContainerHigh ECE6F0 light / 2B2930 dark; onSurface,
 * onSurfaceVariant and surfaceContainerLow as in round three).
 * The AuditTest convention applies: change both places
 * together.
 *
 * Measured findings (worst scheme per pair): scan-page cards
 * on surfaceContainerHigh — onSurface 11.12, onSurfaceVariant
 * 7.63; primaryContainer cards — onSurface 7.15,
 * onPrimaryContainer 7.16; weekly-chart tertiary bars on
 * surfaceContainerLow — 5.70 against the 3.0 graphical line.
 * Everything passes with margin; this round fixes nothing.
 */
class Batch59ContrastAuditTest {

    private data class Scheme(
        val name: String,
        val onSurface: Long,
        val onSurfaceVariant: Long,
        val surfaceContainerLow: Long,
        val surfaceContainerHigh: Long,
        val primaryContainer: Long,
        val onPrimaryContainer: Long,
        val tertiary: Long
    )

    private val schemes = listOf(
        Scheme(
            "purple light", 0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA,
            0xFFECE6F0, 0xFFE7DEFF, 0xFF21005D, 0xFF984061
        ),
        Scheme(
            "purple dark", 0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20,
            0xFF2B2930, 0xFF4F378B, 0xFFEADDFF, 0xFFEFB8C8
        ),
        Scheme(
            "mono light", 0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA,
            0xFFECE6F0, 0xFFE2E2E2, 0xFF1B1B1B, 0xFF5A5A5A
        ),
        Scheme(
            "mono dark", 0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20,
            0xFF2B2930, 0xFF3A3A3A, 0xFFE6E6E6, 0xFFBDBDBD
        ),
        Scheme(
            "pink light", 0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA,
            0xFFECE6F0, 0xFFFFD9E3, 0xFF5F0F2C, 0xFF8E4585
        ),
        Scheme(
            "pink dark", 0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20,
            0xFF2B2930, 0xFF7E2749, 0xFFFFD9E3, 0xFFF2B8C6
        ),
        Scheme(
            "blue light", 0xFF1C1B1F, 0xFF49454F, 0xFFF7F2FA,
            0xFFECE6F0, 0xFFD3E4FF, 0xFF001D36, 0xFF00696D
        ),
        Scheme(
            "blue dark", 0xFFE6E1E5, 0xFFCAC4D0, 0xFF1D1B20,
            0xFF2B2930, 0xFF00468C, 0xFFD3E4FF, 0xFF7DD3FC
        )
    )

    @Test
    fun scanPageCardsReadOnSurfaceContainerHigh() {
        // The scan page's floating cards (batch bar, most-recent
        // strip, low-light prompt) and the history page's
        // multi-select bar sit on surfaceContainerHigh.
        for (s in schemes) {
            assertTrue(
                "${s.name} onSurface on surfaceContainerHigh " +
                    ContrastLogic.ratio(s.onSurface, s.surfaceContainerHigh),
                ContrastLogic.meetsAA(s.onSurface, s.surfaceContainerHigh)
            )
            assertTrue(
                "${s.name} onSurfaceVariant on surfaceContainerHigh " +
                    ContrastLogic.ratio(s.onSurfaceVariant, s.surfaceContainerHigh),
                ContrastLogic.meetsAA(s.onSurfaceVariant, s.surfaceContainerHigh)
            )
        }
    }

    @Test
    fun primaryContainerCardsReadBothWays() {
        // The encrypted-envelope unlock pane and the result
        // page's banner cards sit on primaryContainer; their
        // text is onSurface (inherited) or onPrimaryContainer.
        for (s in schemes) {
            assertTrue(
                "${s.name} onSurface on primaryContainer " +
                    ContrastLogic.ratio(s.onSurface, s.primaryContainer),
                ContrastLogic.meetsAA(s.onSurface, s.primaryContainer)
            )
            assertTrue(
                "${s.name} onPrimaryContainer on primaryContainer " +
                    ContrastLogic.ratio(s.onPrimaryContainer, s.primaryContainer),
                ContrastLogic.meetsAA(s.onPrimaryContainer, s.primaryContainer)
            )
        }
    }

    @Test
    fun tertiaryChartBarsClearTheGraphicalLine() {
        // The weekly chart's "create" bars are tertiary on the
        // stats card's surfaceContainerLow — a graphical element,
        // so the 3:1 line applies, not the text line.
        for (s in schemes) {
            assertTrue(
                "${s.name} tertiary on surfaceContainerLow " +
                    ContrastLogic.ratio(s.tertiary, s.surfaceContainerLow),
                ContrastLogic.ratio(s.tertiary, s.surfaceContainerLow) >= 3.0
            )
        }
    }
}
