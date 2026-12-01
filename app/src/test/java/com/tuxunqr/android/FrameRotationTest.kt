package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * v1.0.85: byte-level Y-plane rotation for the camera path.
 * The end-to-end case is the regression pin for the latent bug
 * it fixes: PlanarYUVLuminanceSource.rotateCounterClockwise()
 * always throws in ZXing core 3.5.3 (the base implementation
 * is never overridden), so the ROTATED attempt used to die on
 * every full-plan frame and take CENTER_CROP and INVERTED down
 * with it. Rotating bytes and decoding the sideways barcode is
 * exactly what the camera path does now.
 */
class FrameRotationTest {

    @Test
    fun rotatesASmallPlaneCounterClockwise() {
        // 3x2 plane, rows: 0 1 2 / 3 4 5
        val src = byteArrayOf(0, 1, 2, 3, 4, 5)
        val out = FrameRotation.rotateCounterClockwise(src, 3, 2)
        assertEquals(2, out.width)
        assertEquals(3, out.height)
        // CCW: the old right column becomes the new top row.
        assertArrayEquals(byteArrayOf(2, 5, 1, 4, 0, 3), out.bytes)
    }

    @Test
    fun fourTurnsComeBackToTheOriginal() {
        val src = ByteArray(6 * 4) { it.toByte() }
        var cur = FrameRotation.Rotated(src, 6, 4)
        repeat(4) {
            cur = FrameRotation.rotateCounterClockwise(cur.bytes, cur.width, cur.height)
        }
        assertEquals(6, cur.width)
        assertEquals(4, cur.height)
        assertArrayEquals(src, cur.bytes)
    }

    @Test
    fun malformedBufferComesBackUnchanged() {
        val src = byteArrayOf(1, 2, 3)
        val out = FrameRotation.rotateCounterClockwise(src, 3, 2)
        assertEquals(3, out.width)
        assertEquals(2, out.height)
        assertArrayEquals(src, out.bytes)
    }

    @Test
    fun sidewaysBarcodeDecodesThroughByteRotation() {
        val matrix = QrCodec.encodeBarcodeMatrix("6901234567892", BarcodeFormat.EAN_13)
        val w = matrix.width
        val h = matrix.height
        val upright = ByteArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (matrix[x, y]) 0 else -1
        }
        // Put the code on its side, as a rotated camera frame
        // would deliver it.
        val sideways = FrameRotation.rotateCounterClockwise(upright, w, h)

        // Mirror the camera ROTATED attempt: keep turning the
        // bytes counter-clockwise and try to decode each time.
        val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.TRY_HARDER to true,
                    DecodeHintType.POSSIBLE_FORMATS to listOf(
                        BarcodeFormat.EAN_13, BarcodeFormat.QR_CODE
                    )
                )
            )
        }
        var rotated = sideways
        var text: String? = null
        repeat(3) {
            rotated = FrameRotation.rotateCounterClockwise(
                rotated.bytes, rotated.width, rotated.height
            )
            if (text == null) {
                text = try {
                    val source = PlanarYUVLuminanceSource(
                        rotated.bytes, rotated.width, rotated.height,
                        0, 0, rotated.width, rotated.height, false
                    )
                    reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
                } catch (e: Exception) {
                    null
                } finally {
                    reader.reset()
                }
            }
        }
        assertNotNull("sideways EAN-13 must decode after byte rotation", text)
        assertEquals("6901234567892", text)
    }
}
