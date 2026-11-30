package com.tuxunqr.android

import com.tuxunqr.android.qr.ShareLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareLogicTest {

    @Test
    fun cleanTextTrimsAndRejectsBlank() {
        assertEquals("hello", ShareLogic.cleanText("  hello  "))
        assertNull(ShareLogic.cleanText(null))
        assertNull(ShareLogic.cleanText(""))
        assertNull(ShareLogic.cleanText("   \n  "))
    }

    @Test
    fun cleanTextTruncatesVeryLongShares() {
        val long = "a".repeat(ShareLogic.MAX_TEXT_LENGTH + 500)
        val cleaned = ShareLogic.cleanText(long)
        assertEquals(ShareLogic.MAX_TEXT_LENGTH, cleaned!!.length)
    }

    @Test
    fun imageBeatsTextWhenBothArrive() {
        assertEquals(
            ShareLogic.Kind.IMAGE,
            ShareLogic.resolve(hasImage = true, cleanedText = "words")
        )
        assertEquals(
            ShareLogic.Kind.IMAGE,
            ShareLogic.resolve(hasImage = true, cleanedText = null)
        )
    }

    @Test
    fun textOnlyAndEmptyShares() {
        assertEquals(
            ShareLogic.Kind.TEXT,
            ShareLogic.resolve(hasImage = false, cleanedText = "words")
        )
        assertEquals(
            ShareLogic.Kind.NONE,
            ShareLogic.resolve(hasImage = false, cleanedText = null)
        )
    }
}
