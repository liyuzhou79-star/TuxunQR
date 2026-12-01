package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.130 audit: the save path is now a standing round-trip
 * drill for every renderable format. Each case renders at the
 * production native geometry (the same numbers CodeRender
 * uses), scales to every save size through
 * [ImageSizeLogic.targetDimensions] — nearest neighbour, the
 * production filter=false rule — and must decode again through
 * the production still-image chain with identical text and
 * format. The v1.0.129 bug (square codes squeezed to 8:3 at
 * save time) survived 129 versions precisely because no drill
 * ever included the saved, scaled image; this is that drill,
 * for all formats at once.
 *
 * Measured findings pinned here:
 *  - Everything round-trips at every size, with one exception:
 *    a 20-digit ITF saved at 512 px does not come back. Its
 *    bars sit at ~2.7 px per module after the 960→512 squeeze
 *    and no verify resample survives either — a recorded
 *    floor, not a silent gap. The same code at the default
 *    1024 round-trips fine, as does a 14-digit ITF at 512
 *    (which the widened verify of this version rescues: the
 *    original floor-sampled verify copy destroyed its bars).
 *  - Bilinear scaling (what other tools may do to a saved
 *    image) is asserted for the 2D formats; the production
 *    save itself is nearest-neighbour.
 */
class SavePathRoundTripAuditTest {

    private fun scaleNearest(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt().coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt()
                    .coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    /**
     * Hand-rolled bilinear scaling, channel by channel — what a
     * smooth rescaler does to a saved image. (java.awt would do
     * this in one call on a desktop JVM, but Android unit tests
     * compile without it; the arithmetic here is the same
     * interpolation, and the drill only needs a faithful smooth
     * rescale, not a specific library's rounding.)
     */
    private fun scaleBilinear(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val fy = ((y + 0.5) * sh / dh - 0.5)
                .coerceIn(0.0, (sh - 1).toDouble())
            val y0 = fy.toInt()
            val y1 = minOf(y0 + 1, sh - 1)
            val wy = fy - y0
            for (x in 0 until dw) {
                val fx = ((x + 0.5) * sw / dw - 0.5)
                    .coerceIn(0.0, (sw - 1).toDouble())
                val x0 = fx.toInt()
                val x1 = minOf(x0 + 1, sw - 1)
                val wx = fx - x0
                var packed = 0
                for (shift in listOf(24, 16, 8, 0)) {
                    fun ch(cx: Int, cy: Int) =
                        (px[cy * sw + cx] ushr shift) and 0xFF
                    val top = ch(x0, y0) * (1 - wx) + ch(x1, y0) * wx
                    val bottom = ch(x0, y1) * (1 - wx) + ch(x1, y1) * wx
                    val v = (top * (1 - wy) + bottom * wy)
                        .toInt().coerceIn(0, 255)
                    packed = packed or (v shl shift)
                }
                out[y * dw + x] = packed
            }
        }
        return out
    }

    /** Native-geometry pixels, mirroring CodeRender's numbers. */
    private fun nativePixels(
        format: String, payload: String
    ): Triple<IntArray, Int, Int> {
        val matrix = when (format) {
            "QR_CODE" -> QrCodec.encodeQrMatrix(payload, size = 320)
            "DATA_MATRIX", "AZTEC" -> QrCodec.encodeMatrix(
                payload, BarcodeFormat.valueOf(format), 480, 480
            )
            "PDF_417" -> QrCodec.encodeMatrix(
                payload, BarcodeFormat.PDF_417, 960, 480
            )
            else -> QrCodec.encodeBarcodeMatrix(
                payload, BarcodeFormat.valueOf(format), 960, 360
            )
        }
        return Triple(
            QrCodec.matrixToPixels(matrix), matrix.width, matrix.height
        )
    }

    private data class Case(
        val format: String,
        val payload: String,
        val expectedText: String = payload,
        val expectedFormat: String = format
    )

    private val cases = listOf(
        Case("QR_CODE", "https://example.com/audit"),
        Case("DATA_MATRIX", "DataMatrix audit 123"),
        Case("AZTEC", "Aztec audit 123"),
        Case("PDF_417", "PDF417 audit 123"),
        Case("CODE_128", "Audit-128"),
        Case("CODE_39", "AUDIT-39"),
        Case("CODE_93", "AUDIT93"),
        Case("EAN_13", "9780201379624"),
        Case("EAN_8", "12345670"),
        Case("UPC_A", "036000291452"),
        Case("UPC_E", "01234505"),
        // Codabar decodes without its A–D guards (format
        // property, v1.0.84), hence the shorter expected text.
        Case("CODABAR", "A12345A", expectedText = "12345"),
        Case("ITF", "1234567890")
    )

    @Test
    fun everyFormatSurvivesEverySaveSize() {
        for (case in cases) {
            val (px, w, h) = nativePixels(case.format, case.payload)
            for (size in ImageSizeLogic.CHOICES) {
                val (tw, th) = ImageSizeLogic.targetDimensions(
                    case.format, size
                )
                val scaled = scaleNearest(px, w, h, tw, th)
                val decoded = QrCodec.decodeFromPixels(scaled, tw, th)
                assertNotNull(
                    "${case.format} at save size $size did not decode",
                    decoded
                )
                assertEquals(
                    "${case.format} text at $size",
                    case.expectedText, decoded!!.text
                )
                assertEquals(
                    "${case.format} format at $size",
                    case.expectedFormat, decoded.format
                )
            }
        }
    }

    @Test
    fun twoDFormatsAlsoSurviveBilinearScaling() {
        for (case in cases.filter {
            it.format in setOf("QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417")
        }) {
            val (px, w, h) = nativePixels(case.format, case.payload)
            for (size in ImageSizeLogic.CHOICES) {
                val (tw, th) = ImageSizeLogic.targetDimensions(
                    case.format, size
                )
                val scaled = scaleBilinear(px, w, h, tw, th)
                val decoded = QrCodec.decodeFromPixels(scaled, tw, th)
                assertNotNull(
                    "${case.format} bilinear at $size", decoded
                )
                assertEquals(case.expectedText, decoded!!.text)
            }
        }
    }

    @Test
    fun itfDensityFloorIsMeasuredAndPinned() {
        // 14 digits at 512: the first pass reads it, and the
        // widened verify (centre-sampled copies) confirms it —
        // before v1.0.130 the single floor-sampled verify copy
        // destroyed its bars and the genuine code was rejected.
        val (px14, w14, h14) = nativePixels("ITF", "12345678901234")
        val (tw, th) = ImageSizeLogic.targetDimensions("ITF", 512)
        val d14 = QrCodec.decodeFromPixels(
            scaleNearest(px14, w14, h14, tw, th), tw, th
        )
        assertNotNull("14-digit ITF at 512", d14)
        assertEquals("12345678901234", d14!!.text)
        // 20 digits at 512 is the recorded floor: the squeeze
        // leaves ~2.7 px per module and no verify geometry
        // survives. Pinned as null so a future engine change
        // that moves the floor forces a re-measure, not a
        // silent behaviour change. At 1024 it round-trips.
        val (px20, w20, h20) = nativePixels("ITF", "12345678901234567890")
        val d20small = QrCodec.decodeFromPixels(
            scaleNearest(px20, w20, h20, tw, th), tw, th
        )
        assertNull("20-digit ITF at 512 is the measured floor", d20small)
        val (bw, bh) = ImageSizeLogic.targetDimensions("ITF", 1024)
        val d20 = QrCodec.decodeFromPixels(
            scaleNearest(px20, w20, h20, bw, bh), bw, bh
        )
        assertNotNull("20-digit ITF at 1024", d20)
        assertEquals("12345678901234567890", d20!!.text)
    }

    @Test
    fun encryptedEnvelopeTextSurvivesAsQr() {
        // The third encrypted form: a TXE1 envelope carried by a
        // plain QR. The QR round-trip must return the envelope
        // text byte-identical (its meaning is unlocked later,
        // with the password).
        val envelope = SecretEnvelope.encrypt("audit secret", "pw")
        val (px, w, h) = nativePixels("QR_CODE", envelope)
        for (size in ImageSizeLogic.CHOICES) {
            val (tw, th) = ImageSizeLogic.targetDimensions("QR_CODE", size)
            val decoded = QrCodec.decodeFromPixels(
                scaleNearest(px, w, h, tw, th), tw, th
            )
            assertNotNull("envelope QR at $size", decoded)
            assertEquals(envelope, decoded!!.text)
        }
    }

    @Test
    fun noiseFormsSurviveEverySaveSize() {
        val forms = listOf(
            "noise audit".toByteArray(Charsets.UTF_8) to false,
            SecretEnvelope.encryptToBytes("audit secret", "pw") to true
        )
        for ((bytes, encrypted) in forms) {
            val grid = NoiseCode.encode(bytes, encrypted)!!
            val (px, side) = NoiseCode.renderToPixels(grid, 16)
            for (size in ImageSizeLogic.CHOICES) {
                val (tw, th) = ImageSizeLogic.targetDimensions(
                    "NOISE", size
                )
                assertEquals("noise saves square at $size", tw, th)
                val scaled = scaleNearest(px, side, side, tw, th)
                val decoded = NoiseCode.decodeFromPixels(scaled, tw, th)
                assertNotNull(
                    "noise (encrypted=$encrypted) at $size", decoded
                )
                assertTrue(bytes.contentEquals(decoded!!.payload))
                assertEquals(encrypted, decoded.encrypted)
            }
        }
    }

    @Test
    fun centreResampleSamplingIsPinned() {
        // Same contract shape as downscaleLuminance's pin: the
        // centre rule picks the pixel under each output centre.
        val src = ByteArray(16) { it.toByte() } // 4x4, values 0..15
        val half = QrCodec.resampleLuminanceCentre(src, 4, 4, 0.5)
        assertEquals(2, half.width)
        assertEquals(2, half.height)
        // Centres of the four quadrants: (1,1), (3,1), (1,3), (3,3).
        assertEquals(
            listOf(5.toByte(), 7.toByte(), 13.toByte(), 15.toByte()),
            half.bytes.toList()
        )
        // Same output dimensions as the floor rule at 0.85.
        val big = ByteArray(1280 * 720)
        val centre = QrCodec.resampleLuminanceCentre(big, 1280, 720, 0.85)
        val floor = QrCodec.downscaleLuminance(big, 1280, 720, 0.85)
        assertEquals(floor.width, centre.width)
        assertEquals(floor.height, centre.height)
    }
}
