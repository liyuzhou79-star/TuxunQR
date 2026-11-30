package com.tuxunqr.android

import com.tuxunqr.android.qr.PrintLayoutLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.0.19: printed code images fit the page, aspect kept, centred. */
class PrintLayoutLogicTest {

    @Test
    fun squareCodeOnA4ScalesUpAndCentres() {
        // A4 at 72dpi is 595x842; a 320px QR is limited by width.
        val rect = PrintLayoutLogic.fit(595, 842, 36, 320, 320)
        assertEquals(595 - 72, rect.width)
        assertEquals(rect.width, rect.height)
        assertEquals(36, rect.left)
        assertEquals((842 - rect.height) / 2, rect.top)
    }

    @Test
    fun wideBarcodeKeepsAspectAndFitsWidth() {
        val rect = PrintLayoutLogic.fit(595, 842, 36, 960, 360)
        assertEquals(595 - 72, rect.width)
        // 960x360 scaled by 523/960 keeps the 8:3 aspect.
        assertEquals((360.0 * (595 - 72) / 960).toInt(), rect.height)
        assertTrue(rect.top > 36)
    }

    @Test
    fun tallPageLimitsByHeightForTallBitmap() {
        val rect = PrintLayoutLogic.fit(400, 600, 20, 200, 800)
        assertEquals(600 - 40, rect.height)
        assertTrue(rect.width < 400 - 40)
        assertEquals((400 - rect.width) / 2, rect.left)
    }

    @Test
    fun invalidInputsGiveEmptyRect() {
        assertEquals(0, PrintLayoutLogic.fit(0, 842, 36, 320, 320).width)
        assertEquals(0, PrintLayoutLogic.fit(595, 842, 36, 0, 320).width)
        assertEquals(0, PrintLayoutLogic.fit(595, 842, 36, 320, -1).height)
    }

    @Test
    fun oversizedMarginIsClampedNotNegative() {
        val rect = PrintLayoutLogic.fit(100, 100, 500, 50, 50)
        assertTrue(rect.width >= 0)
        assertTrue(rect.height >= 0)
    }
}
