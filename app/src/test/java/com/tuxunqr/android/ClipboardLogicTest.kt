package com.tuxunqr.android

import com.tuxunqr.android.qr.ClipboardLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardLogicTest {

    @Test
    fun imageBeatsTextWhenBothPresent() {
        assertEquals(
            ClipboardLogic.Kind.IMAGE,
            ClipboardLogic.kindFor(hasImage = true, hasText = true)
        )
        assertEquals(
            ClipboardLogic.Kind.IMAGE,
            ClipboardLogic.kindFor(hasImage = true, hasText = false)
        )
    }

    @Test
    fun textOnlyKeepsCreateRouting() {
        assertEquals(
            ClipboardLogic.Kind.TEXT,
            ClipboardLogic.kindFor(hasImage = false, hasText = true)
        )
    }

    @Test
    fun emptyClipboardIsNone() {
        assertEquals(
            ClipboardLogic.Kind.NONE,
            ClipboardLogic.kindFor(hasImage = false, hasText = false)
        )
    }

    @Test
    fun labelsCoverEveryKind() {
        assertEquals("識別剪貼板裡的圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE))
        assertEquals("從剪貼板製作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT))
        for (kind in ClipboardLogic.Kind.entries) {
            assertTrue(ClipboardLogic.labelFor(kind).isNotBlank())
        }
        assertTrue(ClipboardLogic.MSG_NO_CODE.isNotBlank())
        assertTrue(ClipboardLogic.MSG_UNREADABLE.isNotBlank())
    }
}
