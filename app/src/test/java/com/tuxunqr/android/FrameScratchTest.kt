package com.tuxunqr.android

import androidx.camera.core.ImageProxy
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrCodec
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.117: the decode scratch contract. decodeFrame decodes
 * into one reusable Y-plane scratch; only hit frames and
 * explicitly retained frames own a private copy. These tests
 * pin the three ownership rules against the production entry
 * point (the local zxing-cpp stub is inert, so the Java chain
 * does the decoding — the scratch logic is engine-agnostic).
 */
class FrameScratchTest {

    private class FakePlane(
        override val buffer: ByteBuffer,
        override val rowStride: Int,
        override val pixelStride: Int
    ) : ImageProxy.Plane

    private class FakeInfo(
        override val rotationDegrees: Int = 0
    ) : ImageProxy.ImageInfo

    private class FakeImage(
        private val yBytes: ByteArray,
        override val width: Int,
        override val height: Int,
        rowStride: Int = width,
        pixelStride: Int = 1
    ) : ImageProxy {
        override val planes: Array<ImageProxy.Plane> = run {
            val buf = ByteBuffer.allocate(rowStride * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    buf.put(
                        y * rowStride + x * pixelStride,
                        yBytes[y * width + x]
                    )
                }
            }
            buf.position(0)
            arrayOf(FakePlane(buf, rowStride, pixelStride))
        }
        override val imageInfo: ImageProxy.ImageInfo = FakeInfo()
        override fun close() {}
    }

    private fun qrFrame(text: String): Triple<ByteArray, Int, Int> {
        val matrix = QrCodec.encodeQrMatrix(text, size = 116)
        val scale = 3
        val w = matrix.width * scale
        val h = matrix.height * scale
        val bytes = ByteArray(w * h) { -1 }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) {
                for (dy in 0 until scale) for (dx in 0 until scale) {
                    bytes[(y * scale + dy) * w + x * scale + dx] = 0
                }
            }
        }
        return Triple(bytes, w, h)
    }

    @Test
    fun hitFrameOwnsItsPixelsAcrossLaterFrames() {
        val (bytesA, w, h) = qrFrame("scratch-hit")
        val captureA = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(bytesA, w, h), frameIndex = 1L, retainFrame = false
        )
        assertNotNull(captureA)
        assertEquals("scratch-hit", captureA!!.code?.text)
        val snapshot = captureA.yPlane.copyOf()
        // A later, different frame runs through the scratch.
        val blank = ByteArray(w * h) { 96 }
        val captureB = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(blank, w, h), frameIndex = 2L, retainFrame = false
        )
        assertNull(captureB?.code)
        assertTrue(
            "hit capture must not be overwritten by later frames",
            snapshot.contentEquals(captureA.yPlane)
        )
        assertNotSame(captureA.yPlane, captureB!!.yPlane)
    }

    @Test
    fun missFramesShareTheScratchUnlessRetained() {
        val w = 200
        val h = 200
        val dark = ByteArray(w * h) { 40 }
        val light = ByteArray(w * h) { -1 }
        val miss1 = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(dark, w, h), frameIndex = 1L, retainFrame = false
        )!!
        val miss2 = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(light, w, h), frameIndex = 2L, retainFrame = false
        )!!
        assertNull(miss1.code)
        assertNull(miss2.code)
        assertSame(
            "unretained miss frames must reuse the one scratch array",
            miss1.yPlane, miss2.yPlane
        )
        // The scratch now holds the LATEST frame's content.
        assertEquals(-1, miss1.yPlane[0].toInt())

        val retained = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(dark, w, h), frameIndex = 3L, retainFrame = true
        )!!
        assertNotSame(retained.yPlane, miss1.yPlane)
        val after = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(light, w, h), frameIndex = 4L, retainFrame = false
        )!!
        assertEquals(40, retained.yPlane[0].toInt())
        assertSame(miss1.yPlane, after.yPlane)
    }

    @Test
    fun pixelStrideTwoStillDecodes() {
        val (bytes, w, h) = qrFrame("scratch-stride")
        val capture = QrAndroid.decodeImageProxyWithFrame(
            FakeImage(bytes, w, h, rowStride = w * 2, pixelStride = 2),
            frameIndex = 1L, retainFrame = false
        )
        assertEquals("scratch-stride", capture?.code?.text)
    }
}
