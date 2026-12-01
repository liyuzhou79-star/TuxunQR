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
 * v1.0.132: the share exits join the standing round-trip
 * drill. Shares write the bitmap they are handed to a PNG
 * cache file losslessly (Actions.shareBitmap/shareBitmaps),
 * so the drill can model the bitmaps directly. What differs
 * per exit is the geometry, and — unlike the save path —
 * most share exits hand over the NATIVE render, never scaled:
 *
 *  1. create page, single share: the create page's own render
 *     (QR at 640, 1D at 960 x tier height, noise native),
 *     caption appended at native width;
 *  2. history code viewer share: CodeRender native (QR 320,
 *     Data Matrix / Aztec 480, PDF417 960x480, 1D 960 x tier,
 *     noise native), caption appended at native width;
 *  3. result page "same code" share: CodeRender native, no
 *     caption;
 *  4. batch per-item share: the batch card's CodeRender
 *     native, no caption, no scaling;
 *  5. batch share-all: CodeRender + scaledForSave at the
 *     user's save size — the save geometry of v1.0.130,
 *     cross-pinned here at 512 for the batch format set.
 *
 * Exits 3 and 4 share exit 2's no-caption pixels, so one
 * native no-caption table covers all three. The native QR
 * carries only a 1-module quiet zone (encodeQrMatrix
 * MARGIN=1) and fills its frame edge to edge; the v1.0.130
 * drill only ever fed the chain scaled images (>= 512), so
 * the native 1:1 case is the open question this drill closes:
 * an image TuxunQR shares must come back when the other side
 * imports it into TuxunQR.
 */
class SharePathRoundTripTest {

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

    /** CodeRender native geometry (the shared render hub). */
    private fun codeRenderPixels(
        format: String, payload: String,
        heightTier: String = ImageSizeLogic.DEFAULT_HEIGHT_TIER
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
                payload, BarcodeFormat.valueOf(format),
                ImageSizeLogic.BARCODE_NATIVE_WIDTH,
                ImageSizeLogic.nativeHeight(heightTier)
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
        Case("QR_CODE", "https://example.com/share"),
        Case("DATA_MATRIX", "DataMatrix share 123"),
        Case("AZTEC", "Aztec share 123"),
        Case("PDF_417", "PDF417 share 123"),
        Case("CODE_128", "Share-128"),
        Case("CODE_39", "SHARE-39"),
        Case("CODE_93", "SHARE93"),
        Case("EAN_13", "9780201379624"),
        Case("EAN_8", "12345670"),
        Case("UPC_A", "036000291452"),
        Case("UPC_E", "01234505"),
        Case("CODABAR", "A12345A", expectedText = "12345"),
        Case("ITF", "1234567890")
    )

    private fun assertDecodes(
        label: String, px: IntArray, w: Int, h: Int, case: Case
    ) {
        val decoded = QrCodec.decodeFromPixels(px, w, h)
        assertNotNull("$label did not decode", decoded)
        assertEquals("$label text", case.expectedText, decoded!!.text)
        assertEquals("$label format", case.expectedFormat, decoded.format)
    }

    @Test
    fun nativeSharesDecodeWithoutCaption() {
        // Exits 2 (no caption case), 3 and 4: CodeRender native
        // pixels, exactly as rendered, nothing appended.
        for (case in cases) {
            val (px, w, h) = codeRenderPixels(case.format, case.payload)
            assertDecodes(
                "${case.format} native share ${w}x$h", px, w, h, case
            )
        }
        // 1D at the two non-standard height tiers as well.
        for (tier in listOf(
            ImageSizeLogic.HEIGHT_SHORT, ImageSizeLogic.HEIGHT_TALL
        )) {
            val case = Case("CODE_128", "Tier-128")
            val (px, w, h) = codeRenderPixels(case.format, case.payload, tier)
            assertDecodes("CODE_128 native share tier $tier", px, w, h, case)
        }
    }

    @Test
    fun nativeSharesDecodeWithCaption() {
        // Exits 1 and 2 with a caption: the band is appended at
        // NATIVE width here (the save path appends it at save
        // width — v1.0.131). Exit 1's QR native is the create
        // page's own 640 render; exit 2's is CodeRender's 320.
        val ink = 0xFF1B1B1B.toInt()
        val paper = 0xFFFFFFFF.toInt()
        for (case in cases) {
            val (px, w, h) = codeRenderPixels(case.format, case.payload)
            val (captioned, totalH) = appendCaptionBand(px, w, h, ink, paper)
            assertDecodes(
                "${case.format} captioned native share ${w}x$totalH",
                captioned, w, totalH, case
            )
        }
        // Exit 1's QR: 640 native (encodeQrMatrix default size).
        val qr640 = QrCodec.encodeQrMatrix("https://example.com/share")
        val px640 = QrCodec.matrixToPixels(qr640)
        assertEquals(640, qr640.width)
        val (cap640, cap640H) = appendCaptionBand(
            px640, 640, 640, ink, paper
        )
        assertDecodes(
            "QR captioned native share 640x$cap640H",
            cap640, 640, cap640H,
            Case("QR_CODE", "https://example.com/share")
        )
        val plain640 = QrCodec.decodeFromPixels(px640, 640, 640)
        assertNotNull("QR native share 640", plain640)
        assertEquals("https://example.com/share", plain640!!.text)
    }

    @Test
    fun noiseSharesDecodeAtNativeSize() {
        // Noise exits 1 and 2 share the native render (module
        // 16 px, 4-module quiet zone), with and without caption.
        val forms = listOf(
            "noise share".toByteArray(Charsets.UTF_8) to false,
            SecretEnvelope.encryptToBytes("share secret", "pw") to true,
            // A mid-tier payload (grid 41) as well as tier 25.
            ByteArray(100) { (it % 251).toByte() } to false
        )
        for ((bytes, encrypted) in forms) {
            val grid = NoiseCode.encode(bytes, encrypted)!!
            val (px, side) = NoiseCode.renderToPixels(grid, 16)
            val plain = NoiseCode.decodeFromPixels(px, side, side)
            assertNotNull(
                "noise native share side $side (encrypted=$encrypted)",
                plain
            )
            assertTrue(bytes.contentEquals(plain!!.payload))
            assertEquals(encrypted, plain.encrypted)
            val (captioned, totalH) = appendCaptionBand(
                px, side, side, dark = 0, light = 255
            )
            val withCaption = NoiseCode.decodeFromPixels(
                captioned, side, totalH
            )
            assertNotNull(
                "noise captioned native share side $side " +
                    "(encrypted=$encrypted)",
                withCaption
            )
            assertTrue(bytes.contentEquals(withCaption!!.payload))
            assertEquals(encrypted, withCaption.encrypted)
        }
    }

    @Test
    fun batchShareAllMatchesSaveGeometryAt512() {
        // Exit 5 is the save geometry (v1.0.130's table) — one
        // cross-pin over the batch format set at the smallest
        // size so the two drills cannot drift apart silently.
        val batchCases = listOf(
            Case("QR_CODE", "https://example.com/batch"),
            Case("CODE_128", "Batch-128"),
            Case("EAN_13", "9780201379624"),
            Case("UPC_A", "036000291452"),
            Case("CODE_39", "BATCH-39"),
            Case("ITF", "1234567890"),
            Case("CODABAR", "A12345A", expectedText = "12345")
        )
        for (case in batchCases) {
            val (px, w, h) = codeRenderPixels(case.format, case.payload)
            val (tw, th) = ImageSizeLogic.targetDimensions(
                case.format, 512
            )
            val scaled = scaleNearest(px, w, h, tw, th)
            assertDecodes(
                "${case.format} batch share-all at 512",
                scaled, tw, th, case
            )
        }
    }
}
