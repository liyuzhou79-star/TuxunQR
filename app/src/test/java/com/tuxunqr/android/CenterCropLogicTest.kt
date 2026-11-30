package com.tuxunqr.android

import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.tuxunqr.android.qr.CenterCropLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CenterCropLogicTest {

    @Test
    fun landscapeFrameCropsTheCenteredSquare() {
        val rect = CenterCropLogic.centerRect(1280, 720)
        assertEquals(CenterCropLogic.Rect(460, 180, 360, 360), rect)
    }

    @Test
    fun portraitFrameCropsTheCenteredSquare() {
        val rect = CenterCropLogic.centerRect(720, 1280)
        assertEquals(CenterCropLogic.Rect(180, 460, 360, 360), rect)
    }

    @Test
    fun oddSizesStayInsideAndRoughlyCentered() {
        val rect = CenterCropLogic.centerRect(1279, 719)
        assertTrue(rect.left >= 0 && rect.top >= 0)
        assertTrue(rect.left + rect.width <= 1279)
        assertTrue(rect.top + rect.height <= 719)
        // Centered to within one pixel on each axis.
        assertTrue(kotlin.math.abs((1279 - rect.width) / 2 - rect.left) <= 1)
        assertTrue(kotlin.math.abs((719 - rect.height) / 2 - rect.top) <= 1)
    }

    @Test
    fun tinyFramesFallBackToTheFullFrame() {
        assertEquals(
            CenterCropLogic.Rect(0, 0, 4, 4),
            CenterCropLogic.centerRect(4, 4)
        )
        assertEquals(
            CenterCropLogic.Rect(0, 0, 6, 100),
            CenterCropLogic.centerRect(6, 100)
        )
    }

    @Test
    fun fractionIsClampedAndRectAlwaysInside() {
        val full = CenterCropLogic.centerRect(800, 600, fraction = 2.0)
        assertEquals(CenterCropLogic.Rect(100, 0, 600, 600), full)
        val small = CenterCropLogic.centerRect(800, 600, fraction = 0.0)
        assertEquals(60, small.width)
        for ((w, h) in listOf(1 to 1, 17 to 9, 333 to 999, 1920 to 1080)) {
            val r = CenterCropLogic.centerRect(w, h)
            assertTrue("rect escapes ${w}x$h", r.left >= 0 && r.top >= 0)
            assertTrue("rect escapes ${w}x$h", r.left + r.width <= w)
            assertTrue("rect escapes ${w}x$h", r.top + r.height <= h)
            assertTrue(r.width >= 1 && r.height >= 1)
        }
    }

    /**
     * A small code placed at the centre of a big frame decodes
     * from the centre-crop source with the original text, and
     * the crop rect fully covers where the code was placed.
     */
    @Test
    fun croppedSourceDecodesACenteredSmallCode() {
        val text = "https://example.com/far"
        val matrix = QrCodec.encodeQrMatrix(text, size = 120)
        val scale = 2
        val frameW = 1280
        val frameH = 720
        val codeW = matrix.width * scale
        val codeH = matrix.height * scale
        val originX = (frameW - codeW) / 2
        val originY = (frameH - codeH) / 2
        val bytes = ByteArray(frameW * frameH) { 0xFF.toByte() }
        for (my in 0 until matrix.height) {
            for (mx in 0 until matrix.width) {
                if (!matrix[mx, my]) continue
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        bytes[(originY + my * scale + dy) * frameW +
                            originX + mx * scale + dx] = 0
                    }
                }
            }
        }
        val rect = CenterCropLogic.centerRect(frameW, frameH)
        assertTrue(rect.left <= originX && rect.top <= originY)
        assertTrue(rect.left + rect.width >= originX + codeW)
        assertTrue(rect.top + rect.height >= originY + codeH)

        val source = PlanarYUVLuminanceSource(
            bytes, frameW, frameH, rect.left, rect.top, rect.width, rect.height, false
        )
        val reader = MultiFormatReader().apply {
            setHints(mapOf(com.google.zxing.DecodeHintType.TRY_HARDER to true))
        }
        val result = reader.decodeWithState(
            BinaryBitmap(HybridBinarizer(source))
        )
        assertEquals(text, result.text)
    }
}
