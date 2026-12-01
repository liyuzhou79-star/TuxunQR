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
 * v1.0.133 audit: exit geometry is unified behind
 * CodeRender.exitBitmap — native render, scaled to
 * [ImageSizeLogic.targetDimensions] at the page's save size
 * (or [ImageSizeLogic.DEFAULT_SIZE] where the page has no
 * size choice), caption band appended last. Before this
 * version several share/print exits handed over the native
 * render instead (QR at 320/640, barcodes at 960 wide),
 * a second, privately-decided geometry.
 *
 * The unification invariant is arithmetic: every size an
 * exit can now produce is one of [ImageSizeLogic.CHOICES]
 * (user sizes) or DEFAULT_SIZE, and DEFAULT_SIZE is itself
 * a member of CHOICES — so the unified exits can only ever
 * emit geometries the v1.0.130/.131 drills already proved.
 * This test pins that invariant and re-runs the decode proof
 * at the unified geometry for every format, plain and
 * captioned, so the claim does not rest on transitivity.
 */
class ExitGeometryAuditTest {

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

    /** Same caption-band model as the captioned-save drill. */
    private fun appendCaptionBand(
        px: IntArray, w: Int, h: Int, dark: Int, light: Int
    ): Pair<IntArray, Int> {
        val textSize = CaptionLogic.textSizePx(w)
        val totalH = CaptionLogic.outputHeightPx(h, w, "標題")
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
        Case("QR_CODE", "https://example.com/exit"),
        Case("DATA_MATRIX", "DataMatrix exit 123"),
        Case("AZTEC", "Aztec exit 123"),
        Case("PDF_417", "PDF417 exit 123"),
        Case("CODE_128", "Exit-128"),
        Case("CODE_39", "EXIT-39"),
        Case("CODE_93", "EXIT93"),
        Case("EAN_13", "9780201379624"),
        Case("EAN_8", "12345670"),
        Case("UPC_A", "036000291452"),
        Case("UPC_E", "01234505"),
        Case("CODABAR", "A12345A", expectedText = "12345"),
        Case("ITF", "1234567890")
    )

    @Test
    fun unifiedExitSizesStayInsideTheDrilledSet() {
        // The invariant the unification rests on: pages either
        // offer CHOICES or fall back to DEFAULT_SIZE, and the
        // default is one of the choices — no exit can emit a
        // size the save drills never covered.
        assertTrue(
            ImageSizeLogic.DEFAULT_SIZE in ImageSizeLogic.CHOICES
        )
        assertEquals(
            ImageSizeLogic.DEFAULT_SIZE,
            ImageSizeLogic.normalize(ImageSizeLogic.DEFAULT_SIZE)
        )
        for (size in ImageSizeLogic.CHOICES) {
            assertEquals(size, ImageSizeLogic.normalize(size))
        }
    }

    @Test
    fun unifiedExitGeometryDecodesForEveryFormat() {
        // exitBitmap's arithmetic, modelled: native -> nearest
        // scale to targetDimensions at DEFAULT_SIZE (the size
        // the no-choice pages — code viewer, result same-code —
        // now share at), plain and captioned.
        val ink = 0xFF1B1B1B.toInt()
        val paper = 0xFFFFFFFF.toInt()
        for (case in cases) {
            val (px, w, h) = nativePixels(case.format, case.payload)
            val (tw, th) = ImageSizeLogic.targetDimensions(
                case.format, ImageSizeLogic.DEFAULT_SIZE
            )
            val scaled = scaleNearest(px, w, h, tw, th)
            val plain = QrCodec.decodeFromPixels(scaled, tw, th)
            assertNotNull("${case.format} unified plain", plain)
            assertEquals(case.expectedText, plain!!.text)
            assertEquals(case.expectedFormat, plain.format)
            val (captioned, totalH) = appendCaptionBand(
                scaled, tw, th, ink, paper
            )
            val withCaption = QrCodec.decodeFromPixels(
                captioned, tw, totalH
            )
            assertNotNull("${case.format} unified captioned", withCaption)
            assertEquals(case.expectedText, withCaption!!.text)
            assertEquals(case.expectedFormat, withCaption.format)
        }
    }

    @Test
    fun unifiedNoiseGeometryDecodes() {
        val forms = listOf(
            "noise exit".toByteArray(Charsets.UTF_8) to false,
            SecretEnvelope.encryptToBytes("exit secret", "pw") to true
        )
        for ((bytes, encrypted) in forms) {
            val grid = NoiseCode.encode(bytes, encrypted)!!
            val (px, side) = NoiseCode.renderToPixels(grid, 16)
            val (tw, th) = ImageSizeLogic.targetDimensions(
                "NOISE", ImageSizeLogic.DEFAULT_SIZE
            )
            val scaled = scaleNearest(px, side, side, tw, th)
            val plain = NoiseCode.decodeFromPixels(scaled, tw, th)
            assertNotNull("noise unified plain", plain)
            assertTrue(bytes.contentEquals(plain!!.payload))
            val (captioned, totalH) = appendCaptionBand(
                scaled, tw, th, dark = 0, light = 255
            )
            val withCaption = NoiseCode.decodeFromPixels(
                captioned, tw, totalH
            )
            assertNotNull("noise unified captioned", withCaption)
            assertTrue(bytes.contentEquals(withCaption!!.payload))
            assertEquals(encrypted, withCaption.encrypted)
        }
    }
}
