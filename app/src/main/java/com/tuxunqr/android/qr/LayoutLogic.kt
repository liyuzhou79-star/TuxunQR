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

    /** Width of the scan page's landscape side rail (controls). */
    const val SCAN_SIDE_RAIL_DP = 340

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

    /**
     * Left edge of the scan frame, in dp. Portrait centres the
     * frame in the window, exactly as always. Landscape centres
     * it in the space left of the side rail instead: the rail
     * exists so the controls never cover the frame (v1.0.33),
     * but on squarish landscape windows (foldables, tablets,
     * landscape split-screen) the height-shrunk frame is wide
     * enough that plain centring pushes its right edge under
     * the rail (v1.0.185). Clamped at 0 — a frame too wide to
     * fit beside the rail starts at the window's left edge
     * rather than off-screen.
     */
    fun frameLeftDp(windowWidthDp: Int, frameDp: Int, landscape: Boolean): Int {
        if (!landscape) return (windowWidthDp - frameDp) / 2
        return ((windowWidthDp - SCAN_SIDE_RAIL_DP - frameDp) / 2)
            .coerceAtLeast(0)
    }

    /**
     * Horizontal distance from the window centre to the frame
     * centre, in dp (negative = left of centre; always 0 in
     * portrait). Elements anchored to the window centre that
     * belong to the frame — the success check, the caption
     * under the frame, the no-hit hint pill — shift by this so
     * they stay on the frame in landscape.
     */
    fun frameCenterOffsetDp(
        windowWidthDp: Int,
        frameDp: Int,
        landscape: Boolean
    ): Int {
        if (!landscape) return 0
        return frameLeftDp(windowWidthDp, frameDp, landscape = true) +
            frameDp / 2 - windowWidthDp / 2
    }
}
