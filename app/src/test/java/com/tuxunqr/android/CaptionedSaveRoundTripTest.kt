package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * v1.0.131: the captioned save path joins the standing
 * round-trip drill. The save flow scales the code to
 * [ImageSizeLogic.targetDimensions] first and appends the
 * caption band below it afterwards (CodeRender.withCaption,
 * geometry entirely from [CaptionLogic]): the code's own
 * pixels are untouched, the band only extends the image
 * downward. What was never verified before this version is
 * that the production still-image chain still reads the code
 * once the picture is taller than the code — above all the
 * noise code, whose locator expects the code roughly centred
 * while the band pushes its centre up by half the band.
 *
 * The band is modelled pixel-faithfully: white, with a row of
 * segmented dark blocks standing in for the glyphs (a full
 * 40-character caption ellipsizes to nearly the whole layout
 * width, so the blocks span pad-to-pad; glyph body height is
 * ~0.75 of the type size, starting one pad below the code —
 * the StaticLayout ink box, near enough for a decoder drill).
 */
class CaptionedSaveRoundTripTest {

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
     * Append the caption band exactly where withCaption puts
     * it: total height from [CaptionLogic.outputHeightPx],
     * ink starting one pad below the code. [dark]/[light] are
     * in the caller's pixel encoding (ARGB or grayscale).
     */
    private fun appendCaptionBand(
        px: IntArray, w: Int, h: Int, dark: Int, light: Int
    ): Pair<IntArray, Int> {
        val caption = "標題" // geometry depends on width only
        val textSize = CaptionLogic.textSizePx(w)
        val totalH = CaptionLogic.outputHeightPx(h, w, caption)
        assertEquals(
            "band arithmetic", h + CaptionLogic.bandHeightPx(w, textSize),
            totalH
        )
        val out = IntArray(w * totalH) { light }
        System.arraycopy(px, 0, out, 0, w * h)
        val pad = CaptionLogic.padPx(w)
        val glyphH = max(1, (textSize * 0.75f).roundToInt())
        val glyphW = max(2, (textSize * 0.55f).roundToInt())
        val gap = max(2, (textSize * 0.25f).roundToInt())
        var x = pad
        val endX = w - pad
        val yStart = h + pad
        while (x + glyphW <= endX) {
            for (y in yStart until minOf(yStart + glyphH, totalH)) {
                for (xx in x until x + glyphW) {
                    out[y * w + xx] = dark
                }
            }
            x += glyphW + gap
        }
        return out to totalH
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
        Case("QR_CODE", "https://example.com/captioned"),
        Case("DATA_MATRIX", "DataMatrix caption 123"),
        Case("AZTEC", "Aztec caption 123"),
        Case("PDF_417", "PDF417 caption 123"),
        Case("CODE_128", "Caption-128"),
        Case("CODE_39", "CAPTION-39"),
        Case("CODE_93", "CAPTION93"),
        Case("EAN_13", "9780201379624"),
        Case("EAN_8", "12345670"),
        Case("UPC_A", "036000291452"),
        Case("UPC_E", "01234505"),
        Case("CODABAR", "A12345A", expectedText = "12345"),
        Case("ITF", "1234567890")
    )

    @Test
    fun captionedSavesSurviveEverySize() {
        val ink = 0xFF1B1B1B.toInt() // withCaption's text colour
        val paper = 0xFFFFFFFF.toInt()
        for (case in cases) {
            val (px, w, h) = nativePixels(case.format, case.payload)
            for (size in ImageSizeLogic.CHOICES) {
                val (tw, th) = ImageSizeLogic.targetDimensions(
                    case.format, size
                )
                val scaled = scaleNearest(px, w, h, tw, th)
                val (captioned, totalH) = appendCaptionBand(
                    scaled, tw, th, ink, paper
                )
                val decoded = QrCodec.decodeFromPixels(
                    captioned, tw, totalH
                )
                assertNotNull(
                    "${case.format} captioned at save size $size " +
                        "did not decode",
                    decoded
                )
                assertEquals(
                    "${case.format} captioned text at $size",
                    case.expectedText, decoded!!.text
                )
                assertEquals(
                    "${case.format} captioned format at $size",
                    case.expectedFormat, decoded.format
                )
            }
        }
    }

    @Test
    fun captionedNoiseSavesSurviveEverySize() {
        val forms = listOf(
            "noise caption".toByteArray(Charsets.UTF_8) to false,
            SecretEnvelope.encryptToBytes("caption secret", "pw") to true
        )
        for ((bytes, encrypted) in forms) {
            val grid = NoiseCode.encode(bytes, encrypted)!!
            val (px, side) = NoiseCode.renderToPixels(grid, 16)
            for (size in ImageSizeLogic.CHOICES) {
                val (tw, th) = ImageSizeLogic.targetDimensions(
                    "NOISE", size
                )
                val scaled = scaleNearest(px, side, side, tw, th)
                val (captioned, totalH) = appendCaptionBand(
                    scaled, tw, th, dark = 0, light = 255
                )
                val decoded = NoiseCode.decodeFromPixels(
                    captioned, tw, totalH
                )
                assertNotNull(
                    "noise captioned (encrypted=$encrypted) at $size",
                    decoded
                )
                assertTrue(bytes.contentEquals(decoded!!.payload))
                assertEquals(encrypted, decoded.encrypted)
            }
        }
    }

    @Test
    fun blankCaptionKeepsPlainSaveGeometry() {
        // The no-caption regression pin: an empty or whitespace
        // caption must leave the saved image exactly the plain
        // v1.0.130 geometry — same height, no band.
        for (w in ImageSizeLogic.CHOICES) {
            assertEquals(w, CaptionLogic.outputHeightPx(w, w, ""))
            assertEquals(w, CaptionLogic.outputHeightPx(w, w, "   "))
            assertTrue(
                CaptionLogic.outputHeightPx(w, w, "題") > w
            )
        }
    }
}
