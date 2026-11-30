package com.tuxunqr.android

import com.tuxunqr.android.qr.BatchShareLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.58: batch share-all plan. */
class BatchShareLogicTest {

    @Test
    fun emptyBatchCannotShare() {
        assertFalse(BatchShareLogic.canShare(0))
        assertTrue(BatchShareLogic.fileNames(0, 123L).isEmpty())
        assertTrue(BatchShareLogic.fileNames(-1, 123L).isEmpty())
    }

    @Test
    fun fileNamesAreSequencedAndShareTheSingleSharePrefix() {
        assertTrue(BatchShareLogic.canShare(3))
        assertEquals(
            listOf("tuxunqr-123-1.png", "tuxunqr-123-2.png", "tuxunqr-123-3.png"),
            BatchShareLogic.fileNames(3, 123L)
        )
        // Same family as Actions.shareBitmap's "tuxunqr-<millis>.png".
        assertTrue(BatchShareLogic.fileNames(1, 999L).single().startsWith("tuxunqr-"))
    }
}
