package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.CaptionLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * v1.0.197: generation-side round-trip review. Since the engine
 * source moved in-house (.173) and the format set grew to 19,
 * every generatable format is re-verified through the exact
 * production path — encode the way CodeRender.render encodes it,
 * scale the way CodeRender.exitBitmap scales it (nearest
 * neighbour, filter=false), decode with the production Java
 * still chain (QrCodec.decodeFromPixels). The cpp engine reads
 * everything here too (desktop CLI, 93/93 files incl. the
 * rectangular-DM case below); the Java chain is what the local
 * harness can pin, and it is the fallback that must not have a
 * blind spot.
 *
 * Two real gaps found by this review, both fixed in this version:
 * 1. Data Matrix came out rectangular whenever the content fit
 *    one (e.g. "HELLO DM 123" -> 32x8), and the writer scaled
 *    the bare symbol to fill the whole canvas with zero quiet
 *    zone — the Java chain could not read that back at any save
 *    size (0/3 at 512/1024/2048; the cpp engine reads it fine).
 *    QrCodec now encodes DM at natural size, forces a square
 *    symbol, and places it centred with a guaranteed two-module
 *    quiet zone; [dataMatrixEncodesSquare] and the round trips
 *    below pin it.
 * 2. History "make another one" refills any non-QR format into a
 *    BARCODE draft, but BarcodeLogic.validate only knew six
 *    formats — EAN-8 / UPC-E / Code 93 / Data Matrix / Aztec /
 *    PDF417 refills died in validation ("不認識這個條碼格式")
 *    even though the result page's "生成同款碼" renders them
 *    fine. validate now covers all thirteen generatable formats;
 *    the create dropdown (SUPPORTED) deliberately stays at six.
 */
class Batch65GenerationRoundTripTest {

    /** Centre-sampled nearest neighbour, the same sampling
     *  Bitmap.createScaledBitmap(filter=false) performs. */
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

    /** Encode exactly the way CodeRender.render encodes [format]. */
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

    /**
     * What the reader hands back for [payload] in [format]: the
     * check digit is appended for EAN-8 / UPC-E, Codabar guards
     * are stripped by the reader — the decode is still a full
     * round trip, just spelled the reader's way.
     */
    private fun expectedDecoded(format: String, payload: String): String =
        when (format) {
            // 7 digits in, 8 digits out; an already-checked 8-digit
            // value (refill path) comes back as-is.
            "UPC_E" -> if (payload.length == 8) payload
            else payload + BarcodeLogic.upcECheckDigit(payload)
            "CODABAR" -> payload.trim('A', 'B', 'C', 'D')
            else -> payload
        }

    /** Full save path for one case: encode, save-scale, decode. */
    private fun roundTrip(format: String, payload: String, size: Int, tier: String) {
        val matrix = encodeFor(format, payload, tier)
        val native = QrCodec.matrixToPixels(matrix)
        val (tw, th) = ImageSizeLogic.targetDimensions(format, size, tier)
        val scaled = scaleNearest(native, matrix.width, matrix.height, tw, th)
        val hit = QrCodec.decodeFromPixels(scaled, tw, th)
        assertNotNull("$format $payload @ $size/$tier should decode", hit)
        assertEquals("$format $payload @ $size/$tier text", expectedDecoded(format, payload), hit!!.text)
        assertEquals("$format $payload @ $size/$tier format", format, hit.format)
    }

    private val thirteen = listOf(
        "QR_CODE" to "https://example.org/roundtrip-65",
        "DATA_MATRIX" to "DM-ENGINE-CHECK-42",
        "DATA_MATRIX" to "HELLO DM 123",
        "AZTEC" to "AZTEC-ENGINE-CHECK-42",
        "PDF_417" to "PDF417-ENGINE-CHECK-42",
        "CODE_128" to "C128-42",
        "CODE_39" to "C39-42",
        "CODE_93" to "C93-42",
        "EAN_13" to "6976198780069",
        "EAN_8" to "96385074",
        "UPC_A" to "123456789012",
        "UPC_E" to "0421000",
        "ITF" to "123456789012",
        "CODABAR" to "A123456A"
    )

    @Test
    fun allThirteenFormatsRoundTripAtAllSaveSizes() {
        for ((format, payload) in thirteen) {
            for (size in ImageSizeLogic.CHOICES) {
                roundTrip(format, payload, size, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
            }
        }
    }

    @Test
    fun oneDimensionalFormatsRoundTripAtAllHeightTiers() {
        val oneD = thirteen.filter { (format, _) ->
            ImageSizeLogic.isOneDimensional(format)
        }
        for ((format, payload) in oneD) {
            for (tier in ImageSizeLogic.HEIGHT_TIERS) {
                roundTrip(format, payload, 1024, tier)
            }
        }
    }

    /** Caption band appended below the code (CodeRender.withCaption
     *  geometry): the code's own pixels are untouched, the band only
     *  extends downward — the saved picture must still decode. */
    @Test
    fun captionedSavesStillDecode() {
        for ((format, payload) in listOf(
            "QR_CODE" to "https://example.org/roundtrip-65",
            "CODE_128" to "C128-42"
        )) {
            val matrix = encodeFor(format, payload, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
            val native = QrCodec.matrixToPixels(matrix)
            val (tw, th) = ImageSizeLogic.targetDimensions(
                format, 1024, ImageSizeLogic.DEFAULT_HEIGHT_TIER
            )
            val scaled = scaleNearest(native, matrix.width, matrix.height, tw, th)
            val caption = "標題"
            val textSize = CaptionLogic.textSizePx(tw)
            val totalH = CaptionLogic.outputHeightPx(th, tw, caption)
            val withBand = IntArray(tw * totalH) { 0xFFFFFFFF.toInt() }
            System.arraycopy(scaled, 0, withBand, 0, tw * th)
            val pad = CaptionLogic.padPx(tw)
            val glyphH = max(1, (textSize * 0.75f).roundToInt())
            val glyphW = max(2, (textSize * 0.55f).roundToInt())
            var x = pad
            while (x + glyphW <= tw - pad) {
                for (y in th + pad until minOf(th + pad + glyphH, totalH)) {
                    for (xx in x until x + glyphW) {
                        withBand[y * tw + xx] = 0xFF000000.toInt()
                    }
                }
                x += glyphW + max(2, (textSize * 0.25f).roundToInt())
            }
            val hit = QrCodec.decodeFromPixels(withBand, tw, totalH)
            assertNotNull("captioned $format should decode", hit)
            assertEquals(expectedDecoded(format, payload), hit!!.text)
            assertEquals(format, hit.format)
        }
    }

    @Test
    fun batchPlanMixedLinesRoundTrip() {
        val lines = listOf(
            "https://example.org/roundtrip-65",
            "C128-42",
            "6976198780069",
            "not a barcode !!!"
        )
        val planned = BatchGenerateLogic.plan(lines, "QR_CODE")
        assertEquals(4, planned.size)
        for (item in planned) {
            assertTrue(item is BatchGenerateLogic.Planned.Ok)
            val payload = (item as BatchGenerateLogic.Planned.Ok).payload
            roundTrip("QR_CODE", payload, 1024, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
        }
        // "!!!" is valid Code 128 (ASCII 33); an emoji is not —
        // validateCode128 only takes 32..126.
        val barcodePlanned = BatchGenerateLogic.plan(
            listOf("C128-42", "6976198780069", "😀"),
            "CODE_128"
        )
        assertEquals(3, barcodePlanned.size)
        assertTrue(barcodePlanned[0] is BatchGenerateLogic.Planned.Ok)
        assertTrue(barcodePlanned[1] is BatchGenerateLogic.Planned.Ok)
        assertTrue(barcodePlanned[2] is BatchGenerateLogic.Planned.Failed)
        for (item in barcodePlanned.filterIsInstance<BatchGenerateLogic.Planned.Ok>()) {
            roundTrip("CODE_128", item.payload, 1024, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
        }
    }

    @Test
    fun batchFiftyLinesAllDecode() {
        val lines = (1..BatchGenerateLogic.MAX_LINES).map { "batch line $it" }
        val planned = BatchGenerateLogic.plan(lines, "QR_CODE")
        assertEquals(BatchGenerateLogic.MAX_LINES, planned.size)
        assertTrue(planned.all { it is BatchGenerateLogic.Planned.Ok })
        for (item in planned.filterIsInstance<BatchGenerateLogic.Planned.Ok>()) {
            roundTrip("QR_CODE", item.payload, 512, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
        }
    }

    @Test
    fun refillValidationAcceptsAllThirteenFormats() {
        for ((format, payload) in thirteen) {
            if (format == "QR_CODE") continue
            val draft = RecreateLogic.draftFromPayload(payload, format)
            assertEquals("draft type for $format", "BARCODE", draft.type)
            assertEquals("draft format for $format", format, draft.barcodeFormat)
            assertEquals("draft input for $format", payload, draft.barcodeInput)
            val validated = BarcodeLogic.validate(format, payload)
            assertTrue(
                "$format refill must validate: $validated",
                validated is BarcodeValidation.Ok
            )
            val value = (validated as BarcodeValidation.Ok).value
            roundTrip(format, value, 1024, ImageSizeLogic.DEFAULT_HEIGHT_TIER)
        }
    }

    @Test
    fun ean8AndUpcECheckDigits() {
        assertEquals(
            BarcodeValidation.Ok("96385074"),
            BarcodeLogic.validate("EAN_8", "9638507")
        )
        assertEquals(
            BarcodeValidation.Ok("96385074"),
            BarcodeLogic.validate("EAN_8", "96385074")
        )
        assertTrue(BarcodeLogic.validate("EAN_8", "96385075") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("EAN_8", "96385") is BarcodeValidation.Error)
        assertEquals(7, BarcodeLogic.upcECheckDigit("0421000"))
        assertEquals(0, BarcodeLogic.upcECheckDigit("1234567"))
        assertEquals(
            BarcodeValidation.Ok("04210007"),
            BarcodeLogic.validate("UPC_E", "0421000")
        )
        assertEquals(
            BarcodeValidation.Ok("04210007"),
            BarcodeLogic.validate("UPC_E", "04210007")
        )
        assertTrue(BarcodeLogic.validate("UPC_E", "04210008") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("UPC_E", "042100") is BarcodeValidation.Error)
    }

    @Test
    fun code93KeepsCase() {
        // Unlike Code 39, Code 93's writer handles lowercase via
        // shift characters, so validation must not uppercase.
        assertEquals(
            BarcodeValidation.Ok("abc-123"),
            BarcodeLogic.validate("CODE_93", "abc-123")
        )
        assertTrue(
            BarcodeLogic.validate("CODE_93", "abc\u0001123") is BarcodeValidation.Error
        )
    }

    @Test
    fun dataMatrixEncodesSquare() {
        for (payload in listOf("HELLO DM 123", "DM-ENGINE-CHECK-42", "A")) {
            val matrix = QrCodec.encodeMatrix(
                payload, BarcodeFormat.DATA_MATRIX, 480, 480
            )
            var minX = matrix.width; var maxX = -1
            var minY = matrix.height; var maxY = -1
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }
            assertEquals(
                "DM symbol for \"$payload\" must be square",
                maxX - minX + 1, maxY - minY + 1
            )
            // A quiet zone on every side (two modules): the old
            // writer output was full-bleed (bbox == canvas),
            // which the Java chain cannot find.
            assertTrue("DM \"$payload\" needs a left quiet zone", minX > 0)
            assertTrue("DM \"$payload\" needs a right quiet zone", maxX < matrix.width - 1)
            assertTrue("DM \"$payload\" needs a top quiet zone", minY > 0)
            assertTrue("DM \"$payload\" needs a bottom quiet zone", maxY < matrix.height - 1)
        }
    }

    @Test
    fun recreatePlanStillBlocksRecognitionOnlyFormats() {
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED", "NOISE"
        )) {
            val plan = RecreateCodeLogic.plan(format, "x")
            assertTrue(
                "$format must stay blocked from recreation",
                plan is RecreateCodeLogic.Plan.Blocked
            )
        }
        for (format in thirteen.map { it.first }.distinct()) {
            val plan = RecreateCodeLogic.plan(format, thirteen.first { it.first == format }.second)
            assertTrue(
                "$format must stay renderable",
                plan is RecreateCodeLogic.Plan.Render
            )
        }
    }

    @Test
    fun validateStillRejectsGarbage() {
        assertTrue(BarcodeLogic.validate("EAN_13", "6976198780068") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("ITF", "12345") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("DATA_MATRIX", "   ") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("CODE_128", "") is BarcodeValidation.Error)
        assertTrue(BarcodeLogic.validate("MAXICODE", "x") is BarcodeValidation.Error)
    }
}
