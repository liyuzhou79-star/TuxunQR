package com.tuxunqr.android

import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.FreezeGeometry
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * v1.0.102: freeze-frame geometry. The point transforms are
 * pinned against the byte transforms they mirror — a bright
 * pixel carried through FrameRotation must land where
 * rotateCcwPoint says it lands.
 */
class FreezeGeometryTest {

    private fun assertPoint(
        expected: Pair<Float, Float>,
        actual: Pair<Float, Float>,
        tol: Float = 0.01f
    ) {
        assertEquals("x", expected.first.toDouble(), actual.first.toDouble(), tol.toDouble())
        assertEquals("y", expected.second.toDouble(), actual.second.toDouble(), tol.toDouble())
    }

    @Test
    fun centerOfAveragesPointsAndFallsBackToFrameCentre() {
        val c = FreezeGeometry.centerOf(
            listOf(100f to 100f, 300f to 100f, 300f to 300f, 100f to 300f),
            frameWidth = 1280, frameHeight = 720
        )
        assertPoint(200f to 200f, c)
        assertPoint(
            640f to 360f,
            FreezeGeometry.centerOf(emptyList(), frameWidth = 1280, frameHeight = 720)
        )
    }

    @Test
    fun cropFillMappingCoversAndCentres() {
        // Square image into a 2:1 container: scale 2, vertical
        // overflow cropped symmetrically.
        assertPoint(
            100f to 50f,
            FreezeGeometry.imageToContainer(50f, 50f, 100, 100, 200f, 100f)
        )
        assertPoint(
            0f to -50f,
            FreezeGeometry.imageToContainer(0f, 0f, 100, 100, 200f, 100f)
        )
        // A landscape frame on a portrait phone: the centre of
        // the frame is the centre of the screen.
        assertPoint(
            540f to 1200f,
            FreezeGeometry.imageToContainer(640f, 360f, 1280, 720, 1080f, 2400f)
        )
    }

    @Test
    fun rotateCcwPointTracksTheByteRotation() {
        // 6x4 plane, one bright pixel at (5, 1).
        val w = 6
        val h = 4
        val src = ByteArray(w * h) { 10 }
        src[1 * w + 5] = 99
        // Per-turn-count verification against the rotated bytes:
        for (turns in 1..3) {
            var b = src
            var dw = w
            var dh = h
            repeat(turns) {
                val r = FrameRotation.rotateCounterClockwise(b, dw, dh)
                b = r.bytes
                dw = r.width
                dh = r.height
            }
            val brightIndex = b.indexOf(99.toByte())
            val bx = brightIndex % dw
            val by = brightIndex / dw
            // Compare pixel CENTRES: the continuous transform
            // maps the source pixel's centre (5.5, 1.5) onto the
            // destination pixel's centre exactly.
            val predicted = FreezeGeometry.rotateCcwPoint(5.5f, 1.5f, w, h, turns)
            assertEquals("turns=$turns x", bx + 0.5f, predicted.first, 0.01f)
            assertEquals("turns=$turns y", by + 0.5f, predicted.second, 0.01f)
        }
    }

    @Test
    fun unrotateIsTheExactInverseOfRotate() {
        val samples = listOf(0f to 0f, 100f to 40f, 1279f to 719f, 640f to 360f)
        for (turns in 1..3) {
            for ((x, y) in samples) {
                val rotated = FreezeGeometry.rotateCcwPoint(x, y, 1280, 720, turns)
                // Dims after that many turns:
                val (rw, rh) = if (turns % 2 == 1) 720 to 1280 else 1280 to 720
                val back = FreezeGeometry.unrotateCcwPoint(
                    rotated.first, rotated.second, rw, rh, turns
                )
                assertPoint(x to y, back, tol = 0.5f)
            }
        }
    }

    @Test
    fun markerDescriptionsDistinguishCodes() {
        // v1.0.118: markers must not all announce the same label.
        assertEquals(
            "第 1 個碼，共 3 個，QR 碼，已選",
            FreezeGeometry.markerContentDescription(0, 3, "QR 碼", true)
        )
        assertEquals(
            "第 2 個碼，共 3 個，EAN-13",
            FreezeGeometry.markerContentDescription(1, 3, "EAN-13", false)
        )
        assertEquals(
            "這個碼，QR 碼，已選",
            FreezeGeometry.markerContentDescription(0, 1, "QR 碼", true)
        )
        val labels = (0 until 3).map {
            FreezeGeometry.markerContentDescription(it, 3, "QR 碼", it == 0)
        }
        assertEquals(3, labels.toSet().size)
    }

    @Test
    fun flipXMirrors() {
        assertEquals(0f, FreezeGeometry.flipX(1280f, 1280), 0.01f)
        assertEquals(880f, FreezeGeometry.flipX(400f, 1280), 0.01f)
        assertEquals(
            400f,
            FreezeGeometry.flipX(FreezeGeometry.flipX(400f, 1280), 1280),
            0.01f
        )
    }
}
