package com.tuxunqr.android.ui.theme

import kotlin.math.pow

/**
 * WCAG contrast maths for the theme audit: relative luminance and
 * contrast ratio over opaque ARGB colours, exactly as WCAG 2.x
 * defines them. Pure JVM so the four themes' text/background pairs
 * can be asserted in unit tests instead of eyeballed.
 */
object ContrastLogic {

    /** WCAG AA threshold for normal text. */
    const val AA_NORMAL_TEXT = 4.5

    fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    fun ratio(foreground: Long, background: Long): Double {
        val lf = relativeLuminance(foreground)
        val lb = relativeLuminance(background)
        val hi = maxOf(lf, lb)
        val lo = minOf(lf, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    fun meetsAA(foreground: Long, background: Long): Boolean =
        ratio(foreground, background) >= AA_NORMAL_TEXT
}
