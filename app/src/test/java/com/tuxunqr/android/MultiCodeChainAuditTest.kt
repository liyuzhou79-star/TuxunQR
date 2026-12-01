package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.FrameFlip
import com.tuxunqr.android.qr.FrameRotation
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * v1.0.145: the multi-code chain audit. The single moving
 * parts were already pinned (FreezeGeometryTest tracks
 * rotateCcwPoint against the byte rotation, DecodePointsMulti
 * pins multi centres in a raw frame); what had no pin is the
 * COMPOSITION the freeze flow actually runs — multi-decode on
 * the raw sensor frame, then the points carried through the
 * same quarter-turns and the same front-camera flip as the
 * frame bytes, in the same order, with the width/height
 * bookkeeping buildFrozenFrame does — plus the still-import
 * path's inverted-source points and single/multi parity.
 *
 * Method: after the composed transform, decode the
 * transformed bytes directly and require every marker centre
 * to land on the centre that fresh decode reports for the
 * same code. Any drift in a point mapping (a swapped axis, a
 * stale width, a flip applied before the turns) moves the
 * markers off the codes and fails here.
 */
class MultiCodeChainAuditTest {

    private val upW = 640
    private val upH = 480
    private val textA = "https://example.com/chain-a"
    private val textB = "https://example.com/chain-b"

    private fun assertNear(expected: Float, actual: Float, tol: Float, what: String) {
        assertTrue(
            "$what: expected ~$expected, got $actual",
            abs(expected - actual) <= tol
        )
    }

    private fun blitFrame(
        frame: ByteArray, w: Int, h: Int,
        matrix: BitMatrix, ox: Int, oy: Int, ink: Byte = 0
    ) {
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) {
                val px = ox + x
                val py = oy + y
                if (px in 0 until w && py in 0 until h) {
                    frame[py * w + px] = ink
                }
            }
        }
    }

    /** The upright scene: two QR codes on a 640x480 Y plane. */
    private fun uprightFrame(): ByteArray {
        val frame = ByteArray(upW * upH) { 255.toByte() }
        blitFrame(
            frame, upW, upH,
            QrCodec.encodeQrMatrix(textA, size = 200), 60, 60
        )
        blitFrame(
            frame, upW, upH,
            QrCodec.encodeQrMatrix(textB, size = 200), 380, 220
        )
        return frame
    }

    private fun rotateCcw(
        bytes: ByteArray, w: Int, h: Int, turns: Int
    ): FrameRotation.Rotated {
        var current = FrameRotation.Rotated(bytes, w, h)
        repeat(turns) {
            current = FrameRotation.rotateCounterClockwise(
                current.bytes, current.width, current.height
            )
        }
        return current
    }

    /**
     * buildFrozenFrame's transform sequence, composed from the
     * same production primitives in the same order: undo the
     * sensor rotation with counter-clockwise quarter turns
     * (points and bytes together, dimensions following each
     * turn), then the front-camera horizontal flip.
     */
    private fun freezeTransform(
        codes: List<DecodedCode>,
        yPlane: ByteArray, width: Int, height: Int,
        rotationDegrees: Int, frontCamera: Boolean
    ): Triple<List<DecodedCode>, FrameRotation.Rotated, Unit> {
        var points = codes.map { it.points }
        var bytes = yPlane
        var w = width
        var h = height
        val cwTurns = ((rotationDegrees / 90) % 4 + 4) % 4
        val ccwTurns = (4 - cwTurns) % 4
        repeat(ccwTurns) {
            val rotated = FrameRotation.rotateCounterClockwise(bytes, w, h)
            points = points.map { list ->
                list.map { (x, y) ->
                    FreezeGeometry.rotateCcwPoint(x, y, w, h, 1)
                }
            }
            bytes = rotated.bytes
            w = rotated.width
            h = rotated.height
        }
        if (frontCamera) {
            val flipped = FrameFlip.flipHorizontal(bytes, w, h)
            points = points.map { list ->
                list.map { (x, y) -> FreezeGeometry.flipX(x, w) to y }
            }
            bytes = flipped.bytes
            w = flipped.width
            h = flipped.height
        }
        val out = codes.mapIndexed { index, code ->
            if (points[index] == code.points) {
                code
            } else {
                code.copy(points = points[index])
            }
        }
        return Triple(out, FrameRotation.Rotated(bytes, w, h), Unit)
    }

    @Test
    fun freezeChainLandsMarkersOnCodesForEveryRotation() {
        val upright = uprightFrame()
        for (rotation in listOf(0, 90, 180, 270)) {
            // The sensor frame is the upright scene turned
            // clockwise by rotationDegrees.
            val sensor = rotateCcw(upright, upW, upH, (4 - rotation / 90) % 4)
            val multi = QrCodec.decodeMultipleFromYPlane(
                sensor.bytes, sensor.width, sensor.height
            )
            assertEquals(
                "rotation $rotation: both codes in the sensor frame",
                2, multi.size
            )
            val (codes, frame) = freezeTransform(
                multi, sensor.bytes, sensor.width, sensor.height,
                rotationDegrees = rotation, frontCamera = false
            )
            assertEquals(upW, frame.width)
            assertEquals(upH, frame.height)
            // Ground truth: decode the transformed bytes.
            val truth = QrCodec.decodeMultipleFromYPlane(
                frame.bytes, frame.width, frame.height
            )
            assertEquals(2, truth.size)
            val truthByText = truth.associateBy { it.text }
            for (code in codes) {
                val expected = truthByText.getValue(code.text)
                val (ax, ay) = FreezeGeometry.centerOf(
                    code.points, frame.width, frame.height
                )
                val (ex, ey) = FreezeGeometry.centerOf(
                    expected.points, frame.width, frame.height
                )
                assertNear(ex, ax, 30f, "rotation $rotation ${code.text} centre x")
                assertNear(ey, ay, 30f, "rotation $rotation ${code.text} centre y")
            }
        }
    }

    @Test
    fun freezeChainFrontCameraFlipLandsMarkersOnCodes() {
        // A front sensor's frame is the scene mirrored; the
        // freeze flip undoes the mirror for display, and the
        // points must follow the same flip. The multi list is
        // fed with sensor-space points (whichever engine found
        // them — the transform is what is pinned here), taken
        // from the mirrored frame's unmirrored twin and flipped
        // back into sensor space.
        val upright = uprightFrame()
        val mirrored = FrameFlip.flipHorizontal(upright, upW, upH)
        val twin = QrCodec.decodeMultipleFromYPlane(upright, upW, upH)
        assertEquals(2, twin.size)
        val sensorCodes = twin.map { code ->
            code.copy(
                points = code.points.map { (x, y) ->
                    FreezeGeometry.flipX(x, upW) to y
                }
            )
        }
        val (codes, frame) = freezeTransform(
            sensorCodes, mirrored.bytes, mirrored.width, mirrored.height,
            rotationDegrees = 0, frontCamera = true
        )
        val truth = QrCodec.decodeMultipleFromYPlane(
            frame.bytes, frame.width, frame.height
        )
        assertEquals(2, truth.size)
        val truthByText = truth.associateBy { it.text }
        for (code in codes) {
            val expected = truthByText.getValue(code.text)
            val (ax, ay) = FreezeGeometry.centerOf(
                code.points, frame.width, frame.height
            )
            val (ex, ey) = FreezeGeometry.centerOf(
                expected.points, frame.width, frame.height
            )
            assertNear(ex, ax, 30f, "front flip ${code.text} centre x")
            assertNear(ey, ay, 30f, "front flip ${code.text} centre y")
        }
    }

    @Test
    fun stillMultiInvertedCodePointsStayInPictureSpace() {
        val w = 1280
        val h = 720
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()
        val pixels = IntArray(w * h) { white }
        fun blit(matrix: BitMatrix, ox: Int, oy: Int, ink: Int) {
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    val px = ox + x
                    val py = oy + y
                    if (px in 0 until w && py in 0 until h) {
                        pixels[py * w + px] = ink
                    }
                }
            }
        }
        blit(QrCodec.encodeQrMatrix(textA, size = 200), 80, 80, black)
        // White-on-black code: black field, white modules — it
        // only reads through the inverted source, whose points
        // must still be reported in picture space.
        for (py in 380 until 700) for (px in 880 until 1200) {
            pixels[py * w + px] = black
        }
        blit(QrCodec.encodeQrMatrix(textB, size = 200), 940, 440, white)
        val codes = QrCodec.decodeMultipleFromPixels(pixels, w, h)
        assertEquals(2, codes.size)
        val byText = codes.associateBy { it.text }
        val (ax, ay) = FreezeGeometry.centerOf(
            byText.getValue(textA).points, w, h
        )
        assertNear(180f, ax, 40f, "plain code centre x")
        assertNear(180f, ay, 40f, "plain code centre y")
        val (bx, by) = FreezeGeometry.centerOf(
            byText.getValue(textB).points, w, h
        )
        assertNear(1040f, bx, 40f, "inverted code centre x")
        assertNear(540f, by, 40f, "inverted code centre y")
    }

    @Test
    fun singleAndMultiPathsAgreeOnSingleCodePictures() {
        val w = 1280
        val h = 720
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()
        fun picture(matrix: BitMatrix, ox: Int, oy: Int): IntArray {
            val pixels = IntArray(w * h) { white }
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) pixels[(oy + y) * w + (ox + x)] = black
            }
            return pixels
        }
        val cases = listOf(
            picture(QrCodec.encodeQrMatrix(textA, size = 240), 520, 240),
            picture(
                QrCodec.encodeBarcodeMatrix(
                    "6901234567892", BarcodeFormat.EAN_13,
                    width = 480, height = 180
                ),
                400, 270
            )
        )
        for (pixels in cases) {
            val single = QrCodec.decodeFromPixels(pixels, w, h)
            val multi = QrCodec.decodeMultipleFromPixels(pixels, w, h)
            assertEquals(1, multi.size)
            assertEquals(single?.text, multi[0].text)
            assertEquals(single?.format, multi[0].format)
        }
        // Camera side: one code in the frame, both readers
        // report the same code.
        val frame = uprightFrame()
        // Remove code B by whiting out its area.
        for (py in 220 until 420) for (px in 380 until 580) {
            frame[py * upW + px] = 255.toByte()
        }
        val singleFrame = QrCodec.decodeFromYPlane(frame, upW, upH)
        val multiFrame = QrCodec.decodeMultipleFromYPlane(frame, upW, upH)
        assertEquals(1, multiFrame.size)
        assertEquals(textA, multiFrame[0].text)
        assertEquals(singleFrame?.text, multiFrame[0].text)
    }
}
