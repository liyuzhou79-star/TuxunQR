package com.tuxunqr.android

import com.tuxunqr.android.qr.LayoutLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutLogicTest {

    @Test
    fun tierBoundaryIs600() {
        assertEquals(LayoutLogic.Tier.COMPACT, LayoutLogic.tierFor(599))
        assertEquals(LayoutLogic.Tier.WIDE, LayoutLogic.tierFor(600))
        assertEquals(LayoutLogic.Tier.WIDE, LayoutLogic.tierFor(1200))
        assertFalse(LayoutLogic.isWide(360))
        assertTrue(LayoutLogic.isWide(800))
    }

    @Test
    fun contentMaxWidthOnlyOnWide() {
        assertNull(LayoutLogic.contentMaxWidthDp(LayoutLogic.Tier.COMPACT))
        assertEquals(680, LayoutLogic.contentMaxWidthDp(LayoutLogic.Tier.WIDE))
    }

    @Test
    fun landscapeNeedsWidthOverHeight() {
        assertTrue(LayoutLogic.isLandscape(800, 360))
        assertFalse(LayoutLogic.isLandscape(360, 800))
        assertFalse(LayoutLogic.isLandscape(500, 500))
    }

    @Test
    fun portraitFrameIsUntouched() {
        assertEquals(264, LayoutLogic.scanFrameDp(264, 800, landscape = false))
        assertEquals(200, LayoutLogic.scanFrameDp(200, 300, landscape = false))
        assertEquals(320, LayoutLogic.scanFrameDp(320, 900, landscape = false))
    }

    @Test
    fun landscapeFrameShrinksToFitHeight() {
        // 360dp tall landscape window: 55% is 198, under the 264 choice.
        assertEquals(198, LayoutLogic.scanFrameDp(264, 360, landscape = true))
        // A smaller chosen frame stays as chosen.
        assertEquals(200, LayoutLogic.scanFrameDp(200, 800, landscape = true))
        // Very short windows never go below the minimum.
        assertEquals(160, LayoutLogic.scanFrameDp(264, 200, landscape = true))
        assertEquals(160, LayoutLogic.scanFrameDp(320, 100, landscape = true))
    }

    @Test
    fun portraitFrameLeftIsPlainCentring() {
        assertEquals(48, LayoutLogic.frameLeftDp(360, 264, landscape = false))
        assertEquals(268, LayoutLogic.frameLeftDp(800, 264, landscape = false))
        assertEquals(0, LayoutLogic.frameCenterOffsetDp(360, 264, landscape = false))
        assertEquals(0, LayoutLogic.frameCenterOffsetDp(800, 264, landscape = false))
    }

    @Test
    fun landscapeFrameCentresBesideTheRail() {
        // Foldable-style squarish landscape (768 wide, frame 297):
        // plain centring would end the frame at 532, deep under
        // the rail (which starts at 768-340=428); beside-rail
        // centring starts it at (768-340-297)/2 = 65.
        assertEquals(65, LayoutLogic.frameLeftDp(768, 297, landscape = true))
        // Phone landscape (854 wide, frame 211): (854-340-211)/2 = 151.
        assertEquals(151, LayoutLogic.frameLeftDp(854, 211, landscape = true))
        // The whole frame stays left of the rail in both cases.
        assertTrue(65 + 297 <= 768 - LayoutLogic.SCAN_SIDE_RAIL_DP)
        assertTrue(151 + 211 <= 854 - LayoutLogic.SCAN_SIDE_RAIL_DP)
    }

    @Test
    fun landscapeFrameLeftClampsAtZero() {
        // A frame too wide to fit beside the rail starts at the
        // window edge instead of going negative.
        assertEquals(0, LayoutLogic.frameLeftDp(640, 330, landscape = true))
        assertEquals(0, LayoutLogic.frameLeftDp(600, 400, landscape = true))
    }

    @Test
    fun landscapeCenterOffsetFollowsTheFrame() {
        // Offset = frame centre - window centre. Beside-rail
        // centring moves the centre left by half the rail width
        // (170), give or take a dp of integer rounding.
        assertEquals(-171, LayoutLogic.frameCenterOffsetDp(768, 297, landscape = true))
        assertEquals(-171, LayoutLogic.frameCenterOffsetDp(854, 211, landscape = true))
        assertEquals(-170, LayoutLogic.frameCenterOffsetDp(1200, 264, landscape = true))
    }
}
