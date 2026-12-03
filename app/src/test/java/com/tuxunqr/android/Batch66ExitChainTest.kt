package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.200: generation-side drill re-pinning and save-chain
 * review. The v1.0.197 bench decoded 2048 saves at full 2048,
 * but a real import first bilinear-downscales them to 1600
 * (QrAndroid.decodeBitmap / decodeBitmapMulti, maxDim=1600) —
 * that step was never exercised. The batch-66 bench
 * (ImportScaleBench + desktop cpp CLI) closes it: 33/33 on
 * both engines, captioned QR included. This test pins the
 * geometry the chain depends on, so a drift in any of the
 * three pure tables fails here first:
 *
 * 1. [ImageSizeLogic.targetDimensions] — every generatable
 *    format at every save size (and every 1D height tier).
 * 2. [CaptionLogic] — the caption band only ever extends the
 *    picture downward; the 2048 numbers match the bench's
 *    measured band (295 px).
 * 3. [ImportScaleLogic.importSize] — the import downscale
 *    arithmetic, extracted from the two inline copies in
 *    QrAndroid so both entry points share one function.
 * 4. One end-to-end pin: a 2048 save, bilinear-downscaled to
 *    the import size, still decodes on the Java chain (QR,
 *    Data Matrix, and the thinnest 1D tier).
 *
 * The exit matrix itself (save / share / print on the four
 * surfaces) is UI wiring and is audited by code reading, as
 * in v1.0.183 / v1.0.198: all fourteen call sites go through
 * CodeRender.exitBitmap; print never carries a caption; the
 * size is the user's saveSize choice where a picker exists
 * (create single + batch) and the fixed DEFAULT_SIZE 1024
 * where none exists (history viewer + result-page recreate).
 */
class Batch66ExitChainTest {

    private val generatable2d = listOf("QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417")
    private val generatable1d = listOf(
        "CODE_128", "CODE_39", "CODE_93",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E", "ITF", "CODABAR"
    )

    @Test
    fun squareFormatsStaySquareAtAllSizes() {
        for (format in listOf("QR_CODE", "DATA_MATRIX", "AZTEC", "NOISE")) {
            for (size in ImageSizeLogic.CHOICES) {
                assertEquals(format, size to size, ImageSizeLogic.targetDimensions(format, size))
            }
        }
    }

    @Test
    fun pdf417KeepsTwoToOneAtAllSizes() {
        for (size in ImageSizeLogic.CHOICES) {
            assertEquals(size to size / 2, ImageSizeLogic.targetDimensions("PDF_417", size))
        }
    }

    @Test
    fun oneDimensionalHeightsFollowTierAtAllSizes() {
        // native heights 240 / 360 / 600 at width 960:
        // SHORT = size/4, STANDARD = 3*size/8, TALL = 5*size/8.
        val expected = mapOf(
            512 to mapOf("SHORT" to 128, "STANDARD" to 192, "TALL" to 320),
            1024 to mapOf("SHORT" to 256, "STANDARD" to 384, "TALL" to 640),
            2048 to mapOf("SHORT" to 512, "STANDARD" to 768, "TALL" to 1280)
        )
        for (format in generatable1d) {
            for (size in ImageSizeLogic.CHOICES) {
                for (tier in ImageSizeLogic.HEIGHT_TIERS) {
                    assertEquals(
                        "$format $size $tier",
                        size to expected.getValue(size).getValue(tier),
                        ImageSizeLogic.targetDimensions(format, size, tier)
                    )
                }
            }
        }
    }

    @Test
    fun captionBandOnlyExtendsDownward() {
        // 2048-wide picture: text 96 (clamped), pad 85,
        // band 125 + 170 = 295 — the same numbers the bench
        // measured for the captioned QR case.
        assertEquals(96f, CaptionLogic.textSizePx(2048), 0.001f)
        assertEquals(85, CaptionLogic.padPx(2048))
        assertEquals(295, CaptionLogic.bandHeightPx(2048, 96f))
        assertEquals(2048 + 295, CaptionLogic.outputHeightPx(2048, 2048, "測試標題"))
        assertEquals(2048, CaptionLogic.outputHeightPx(2048, 2048, "   "))
        assertEquals(2048, CaptionLogic.outputHeightPx(2048, 2048, ""))
        assertEquals("測試標題", CaptionLogic.normalize("  測試標題  "))
        assertTrue(CaptionLogic.hasCaption("測試標題"))
        assertTrue(!CaptionLogic.hasCaption("   "))
    }

    @Test
    fun importSizeCapsLongestSideAt1600() {
        assertEquals(1600 to 1600, ImportScaleLogic.importSize(2048, 2048))
        assertEquals(1600 to 800, ImportScaleLogic.importSize(2048, 1024))
        assertEquals(1600 to 400, ImportScaleLogic.importSize(2048, 512))
        assertEquals(1600 to 600, ImportScaleLogic.importSize(2048, 768))
        assertEquals(1600 to 1000, ImportScaleLogic.importSize(2048, 1280))
        // Captioned 2048 QR: the band makes the height the
        // longest side, so the code itself lands at 1398 wide.
        assertEquals(1398 to 1600, ImportScaleLogic.importSize(2048, 2048 + 295))
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(4096, 3072))
        assertEquals(1600 to 899, ImportScaleLogic.importSize(1601, 900))
        assertEquals(1600 to 1600, ImportScaleLogic.importSize(1600, 1600))
        assertEquals(1024 to 1024, ImportScaleLogic.importSize(1024, 1024))
        assertEquals(512 to 768, ImportScaleLogic.importSize(512, 768))
        assertEquals(0 to 0, ImportScaleLogic.importSize(0, 0))
    }

    /** Centre-sampled nearest neighbour, the same sampling
     *  Bitmap.createScaledBitmap(filter=false) performs. */
    private fun scaleNearest(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt().coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt().coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    /** Bilinear resample, the sampling
     *  Bitmap.createScaledBitmap(filter=true) performs. */
    private fun scaleBilinear(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh - 0.5).coerceIn(0.0, (sh - 1).toDouble())
            val y0 = sy.toInt().coerceIn(0, sh - 1)
            val y1 = (y0 + 1).coerceIn(0, sh - 1)
            val fy = sy - y0
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw - 0.5).coerceIn(0.0, (sw - 1).toDouble())
                val x0 = sx.toInt().coerceIn(0, sw - 1)
                val x1 = (x0 + 1).coerceIn(0, sw - 1)
                val fx = sx - x0
                val v00 = (px[y0 * sw + x0] and 0xFF).toDouble()
                val v10 = (px[y0 * sw + x1] and 0xFF).toDouble()
                val v01 = (px[y1 * sw + x0] and 0xFF).toDouble()
                val v11 = (px[y1 * sw + x1] and 0xFF).toDouble()
                val v = (v00 * (1 - fx) + v10 * fx) * (1 - fy) +
                    (v01 * (1 - fx) + v11 * fx) * fy
                out[y * dw + x] = v.toInt().coerceIn(0, 255)
            }
        }
        return out
    }

    private fun encodeFor(format: String, payload: String, tier: String) =
        when (format) {
            "QR_CODE" -> QrCodec.encodeQrMatrix(
                payload, size = 320, ecLevel = ErrorCorrectionLevel.M
            )
            "DATA_MATRIX", "AZTEC" -> QrCodec.encodeMatrix(
                payload, BarcodeFormat.valueOf(format), 480, 480
            )
            "PDF_417" -> QrCodec.encodeMatrix(
                payload, BarcodeFormat.valueOf(format), 960, 480
            )
            else -> QrCodec.encodeBarcodeMatrix(
                payload, BarcodeFormat.valueOf(format),
                ImageSizeLogic.BARCODE_NATIVE_WIDTH,
                ImageSizeLogic.nativeHeight(tier)
            )
        }

    /** A 2048 save, bilinear-downscaled to the import size,
     *  still decodes — the step the v1.0.197 bench skipped. */
    @Test
    fun save2048StillDecodesAfterImportDownscale() {
        val cases = listOf(
            Triple("QR_CODE", "https://example.org/roundtrip-65", "STANDARD"),
            Triple("DATA_MATRIX", "HELLO DM 123", "STANDARD"),
            Triple("CODE_128", "C128-42", "SHORT")
        )
        for ((format, payload, tier) in cases) {
            val matrix = encodeFor(format, payload, tier)
            val nativePx = QrCodec.matrixToPixels(matrix)
            val (tw, th) = ImageSizeLogic.targetDimensions(format, 2048, tier)
            val saved = scaleNearest(nativePx, matrix.width, matrix.height, tw, th)
            val (iw, ih) = ImportScaleLogic.importSize(tw, th)
            val imported = scaleBilinear(saved, tw, th, iw, ih)
            val hit = QrCodec.decodeFromPixels(imported, iw, ih)
            assertNotNull("$format $tier after 2048->$iw x $ih", hit)
            assertEquals(payload, hit!!.text)
            assertEquals(format, hit.format)
        }
    }
}
