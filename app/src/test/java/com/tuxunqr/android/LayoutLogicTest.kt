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
}
