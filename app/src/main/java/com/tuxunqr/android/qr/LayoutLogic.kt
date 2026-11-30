package com.tuxunqr.android.qr

/**
 * Window-width layout tiers, in one place. Portrait / narrow
 * windows keep the original layout exactly; wide windows centre
 * list pages at a readable width, give the create page two
 * columns, and move the scan controls to the side in landscape.
 */
object LayoutLogic {

    enum class Tier { COMPACT, WIDE }

    /** Material window-size breakpoint: 600dp and up is wide. */
    const val WIDE_MIN_WIDTH_DP = 600

    /** List pages stop stretching past this width on wide screens. */
    const val WIDE_CONTENT_MAX_DP = 680

    /** The scan frame never shrinks below this in landscape. */
    const val LANDSCAPE_FRAME_MIN_DP = 160

    fun tierFor(widthDp: Int): Tier =
        if (widthDp >= WIDE_MIN_WIDTH_DP) Tier.WIDE else Tier.COMPACT

    fun isWide(widthDp: Int): Boolean = tierFor(widthDp) == Tier.WIDE

    /** Max content width for list pages; null means "no limit". */
    fun contentMaxWidthDp(tier: Tier): Int? = when (tier) {
        Tier.COMPACT -> null
        Tier.WIDE -> WIDE_CONTENT_MAX_DP
    }

    fun isLandscape(widthDp: Int, heightDp: Int): Boolean = widthDp > heightDp

    /**
     * Effective scan-frame size. In landscape the frame also has
     * to fit the short window height, so it shrinks to at most
     * 55% of the height (never below the minimum, never above
     * the user's chosen viewfinder size). Portrait returns the
     * chosen size untouched.
     */
    fun scanFrameDp(viewfinderDp: Int, heightDp: Int, landscape: Boolean): Int {
        if (!landscape) return viewfinderDp
        val byHeight = (heightDp * 55 / 100).coerceAtLeast(LANDSCAPE_FRAME_MIN_DP)
        return minOf(viewfinderDp, byHeight)
    }
}
