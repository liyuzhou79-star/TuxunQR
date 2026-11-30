package com.tuxunqr.android

import com.tuxunqr.android.data.OneShotFlag
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.49: the favourites shortcut's one-shot navigation
 * request — armed by the More page, consumed exactly once by
 * the history page when it first composes.
 */
class OneShotFlagTest {

    @Test
    fun consumeWithoutRequestIsFalse() {
        val flag = OneShotFlag()
        assertFalse(flag.isPending())
        assertFalse(flag.consume())
        assertFalse(flag.isPending())
    }

    @Test
    fun requestThenConsumeIsTrueExactlyOnce() {
        val flag = OneShotFlag()
        flag.request()
        assertTrue(flag.isPending())
        assertTrue(flag.consume())
        // Consumed means cleared: a second consumer (the next
        // ordinary entry into the page) must see nothing.
        assertFalse(flag.isPending())
        assertFalse(flag.consume())
    }

    @Test
    fun doubleRequestStillBuysOnlyOneConsumption() {
        val flag = OneShotFlag()
        flag.request()
        flag.request()
        assertTrue(flag.consume())
        assertFalse(flag.consume())
    }

    @Test
    fun canBeRearmedAfterConsumption() {
        val flag = OneShotFlag()
        flag.request()
        assertTrue(flag.consume())
        flag.request()
        assertTrue(flag.consume())
        assertFalse(flag.consume())
    }

    /**
     * v1.0.61: the history bus now carries two independent flags
     * (favourites from v1.0.49, today from the home page's today
     * card). Arming or consuming one must never leak into the
     * other — each instance is its own one-shot.
     */
    @Test
    fun twoFlagsAreIndependent() {
        val favorites = OneShotFlag()
        val today = OneShotFlag()
        favorites.request()
        assertFalse(today.isPending())
        assertFalse(today.consume())
        assertTrue(favorites.consume())
        today.request()
        assertFalse(favorites.isPending())
        assertTrue(today.consume())
        assertFalse(today.consume())
    }
}
