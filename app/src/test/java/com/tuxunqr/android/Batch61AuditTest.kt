package com.tuxunqr.android

import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.qr.LayoutLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 61 audit (v1.0.187): re-verify the two batches' fixes as a
 * whole in the final tree. The .185 frame geometry is pure logic,
 * so its invariants are pinned here with a sweep; the .186 motion
 * fixes live in the UI layer the local loop cannot compile, so they
 * are re-verified by code reading (see CHECKPOINT.md) rather than
 * by a test that would only pretend to cover them.
 */
class Batch61AuditTest {

    @Test
    fun landscapeFrameNeverSlidesUnderTheSideRail() {
        // Every window width a landscape window can be, every
        // frame size the picker can produce: whenever the frame
        // fits in the space left of the 340dp side rail, the
        // frame's right edge must end at or before the rail's
        // left edge; when it cannot fit, the left edge clamps
        // to 0 instead of going negative.
        for (width in 400..1600 step 16) {
            for (frame in listOf(160, 200, 211, 264, 297, 320)) {
                val left = LayoutLogic.frameLeftDp(width, frame, landscape = true)
                val usable = width - LayoutLogic.SCAN_SIDE_RAIL_DP
                if (usable - frame >= 0) {
                    assertTrue(
                        "width=$width frame=$frame left=$left",
                        left + frame <= width - LayoutLogic.SCAN_SIDE_RAIL_DP
                    )
                } else {
                    assertEquals("width=$width frame=$frame", 0, left)
                }
            }
        }
    }

    @Test
    fun landscapeFrameCenterOffsetIsHalfTheRail() {
        // The frame's centre sits half a rail left of the window
        // centre whenever the frame fits; the rounding error is
        // at most one dp either way.
        for (width in 400..1600 step 16) {
            for (frame in listOf(160, 200, 264, 297)) {
                val usable = width - LayoutLogic.SCAN_SIDE_RAIL_DP
                if (usable - frame >= 0) {
                    val offset = LayoutLogic.frameCenterOffsetDp(width, frame, landscape = true)
                    assertTrue(
                        "width=$width frame=$frame offset=$offset",
                        offset in -171..-169
                    )
                }
            }
        }
    }

    @Test
    fun guideAndFaqCountsUnchangedByBatch61() {
        // Batch 61 changed no user-facing copy; the two
        // documents still hold the counts the last audit
        // recorded, and neither promises anything about
        // landscape layout or motion that the batch could
        // have made stale (checked by reading, pinned here).
        assertEquals(25, FeatureGuide.GROUPS.sumOf { it.entries.size })
        // 15 through batch 62; the v1.0.193 audit added one
        // clipboard entry, so the count is now 16.
        assertEquals(16, Faq.ENTRIES.size)
    }
}
