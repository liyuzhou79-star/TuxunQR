package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin
import kotlin.random.Random

/**
 * v1.0.115: the engine-era decode-chain drill. Batch 37 swapped
 * the primary engine (zxing-cpp) and kept the Java chain as the
 * fallback; this drill pins the era's load-bearing facts end to
 * end through the production functions:
 *
 *  - The format sets are exactly the app's, in both places
 *    that request formats — the Java hint source
 *    ([QrCodec.appFormats], single-sourced in v1.0.115 from
 *    two hand-copied lists) and the cpp engine's request set.
 *    Since v1.0.170 the app set is 16: the Java chain carries
 *    14 of them, and the cpp set adds MICRO_QR_CODE and
 *    RMQR_CODE, which the Java library has no readers for.
 *    The cpp core CAN read more (GS1 DataBar is the standing
 *    example from the v1.0.113 texture rerun); the app does
 *    not ask, so those formats stay out — and since v1.0.170
 *    there is hard evidence for why DataBar must stay out:
 *    the pinned wrapper's JNI name table cannot carry the
 *    variant formats its readers return (docs/FORMAT_
 *    COVERAGE.md). The exact relationship pinned here is
 *    what keeps them out.
 *  - All 13 formats still decode through the still-image chain
 *    ([QrCodec.decodeFromPixels] — the function every still
 *    path funnels into after the cpp attempt), which on this
 *    JVM is the Java chain carrying the decode alone (the cpp
 *    stub is inert here by design; the cpp side's own hit
 *    rates are the v1.0.112 desktop measurements).
 *  - The batch-33 texture families stay silent through the
 *    still-image chain too (the camera side of that drill is
 *    TextureFalsePositiveDrillTest; this is its pixel twin).
 */
class EngineEraChainDrillTest {

    /** The Java chain's 14 (v1.0.170: MaxiCode joined). */
    private val expectedJava14 = setOf(
        "QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417", "MAXICODE",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
    )

    /** The cpp-only pair: no Java reader, no Java enum. */
    private val cppOnlyPair = setOf("MICRO_QR_CODE", "RMQR_CODE")

    @Test
    fun formatSetsAreExactlyTheAppSixteen() {
        // The Java side's single source.
        assertEquals(14, QrCodec.appFormats.size)
        assertEquals(
            expectedJava14,
            QrCodec.appFormats.map { it.name }.toSet()
        )
        // The cpp engine's request set, in app vocabulary:
        // the Java 14 plus exactly the cpp-only pair.
        assertEquals(
            expectedJava14 + cppOnlyPair,
            ZxingCppEngine.requestedFormatNames
        )
        // The formats the app must never ask for (a sneaked-in
        // enum would surface here under its raw name via the
        // mapping fallthrough). DataBar's three wrapper names
        // stay banned on the v1.0.170 JNI evidence: its
        // readers return variant formats (DataBarOmni /
        // DataBarStk / DataBarExpStk) the pinned wrapper's
        // JNI table cannot name, so one ordinary supermarket
        // code would fail the whole native read and latch the
        // primary engine off. DX Film Edge misread a clean
        // official sample and has no scene in this app.
        for (banned in listOf(
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "DX_FILM_EDGE"
        )) {
            assertTrue(
                "$banned must not be requested",
                banned !in ZxingCppEngine.requestedFormatNames
            )
            assertTrue(
                "$banned must not be in the Java set",
                banned !in QrCodec.appFormats.map { it.name }.toSet()
            )
        }
    }

    @Test
    fun allJavaFormatsDecodeThroughThePixelChain() {
        // format -> (payload to encode, expected decoded text)
        val cases = mutableListOf<Triple<BarcodeFormat, String, String>>()
        cases += Triple(BarcodeFormat.QR_CODE, "https://example.com/era-drill", "https://example.com/era-drill")
        cases += Triple(BarcodeFormat.DATA_MATRIX, "ERA-DRILL-DM", "ERA-DRILL-DM")
        cases += Triple(BarcodeFormat.AZTEC, "ERA-DRILL-AZTEC", "ERA-DRILL-AZTEC")
        cases += Triple(BarcodeFormat.PDF_417, "ERA-DRILL-PDF417", "ERA-DRILL-PDF417")
        cases += Triple(BarcodeFormat.EAN_13, "6901234567892", "6901234567892")
        cases += Triple(BarcodeFormat.EAN_8, "12345670", "12345670")
        cases += Triple(BarcodeFormat.UPC_A, "036000291452", "036000291452")
        cases += Triple(BarcodeFormat.CODE_128, "Era-128", "Era-128")
        cases += Triple(BarcodeFormat.CODE_39, "ERA-39", "ERA-39")
        cases += Triple(BarcodeFormat.CODE_93, "ERA-93", "ERA-93")
        cases += Triple(BarcodeFormat.ITF, "1234567890", "1234567890")
        // The Codabar reader strips the A guards (the format's own rule).
        cases += Triple(BarcodeFormat.CODABAR, "A12345A", "12345")
        for ((format, payload, expected) in cases) {
            val matrix = when (format) {
                BarcodeFormat.QR_CODE ->
                    QrCodec.encodeQrMatrix(payload, size = 320)
                BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC ->
                    QrCodec.encodeMatrix(payload, format, 320, 320)
                BarcodeFormat.PDF_417 ->
                    QrCodec.encodeMatrix(payload, format, 640, 320)
                else ->
                    QrCodec.encodeBarcodeMatrix(payload, format)
            }
            val scale = if (format == BarcodeFormat.PDF_417) 2 else 3
            val framed = framedPixels(matrix, scale)
            val hit = QrCodec.decodeFromPixels(
                framed,
                (matrix.width + 8) * scale,
                (matrix.height + 8) * scale
            )
            assertNotNull("$format must decode through the pixel chain", hit)
            assertEquals("$format text", expected, hit!!.text)
            assertEquals("$format format", format.name, hit.format)
        }
        // UPC-E separately, with the sample the v1.0.101 pixel
        // drill pinned (04210007, check digit included).
        val upce = QrCodec.encodeBarcodeMatrix(
            "04210007", BarcodeFormat.UPC_E
        )
        val hit = QrCodec.decodeFromPixels(
            framedPixels(upce, 1), upce.width + 8, upce.height + 8
        )
        assertNotNull("UPC_E must decode through the pixel chain", hit)
        assertEquals("UPC_E", hit!!.format)
        assertEquals("04210007", hit.text)
    }


    /**
     * Render [matrix] scaled onto a white canvas with a quiet
     * margin — the still-image shape real photos have (the
     * bare-matrix render is borderless, and Data Matrix in
     * particular will not read without its quiet zone; the
     * v1.0.101 pixel drill established this framing).
     */
    private fun framedPixels(
        matrix: com.google.zxing.common.BitMatrix,
        scale: Int
    ): IntArray {
        val marginModules = 4
        val w = (matrix.width + 2 * marginModules) * scale
        val h = (matrix.height + 2 * marginModules) * scale
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    for (dy in 0 until scale) {
                        for (dx in 0 until scale) {
                            pixels[
                                ((y + marginModules) * scale + dy) * w +
                                    (x + marginModules) * scale + dx
                            ] = 0xFF000000.toInt()
                        }
                    }
                }
            }
        }
        return pixels
    }

    // ---------- texture families: silent through the pixel chain ----------

    private val side = 480
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun argbFrame(fill: (Int, Int) -> Boolean): IntArray =
        IntArray(side * side) { i ->
            if (fill(i % side, i / side)) black else white
        }

    @Test
    fun textureFamiliesStaySilentThroughThePixelChain() {
        val families = linkedMapOf<String, IntArray>()
        // Equal vertical stripes (blinds).
        families["stripes"] = argbFrame { x, _ -> (x / 8) % 2 == 0 }
        // Tile grid, both axes.
        families["grid"] = argbFrame { x, y ->
            (x / 24) % 2 == 0 || (y / 24) % 2 == 0
        }
        // Perspective stripes: bars widen as x grows (tiles receding).
        families["perspective"] = argbFrame { x, _ ->
            var acc = 0
            var w = 4
            var xx = x
            var dark = false
            while (xx >= 0) {
                if (xx < w) {
                    dark = ((acc) % 2 == 0)
                    break
                }
                xx -= w
                acc++
                w += 2
            }
            dark
        }
        // Wavy light and shadow (smooth greys, no hard code edges).
        families["waves"] = IntArray(side * side) { i ->
            val x = i % side
            val y = i / side
            val v = (150 + 80 * sin(x / 22.0) * sin(y / 26.0)).toInt()
                .coerceIn(0, 255)
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        // Random block noise.
        val rnd = Random(42)
        val blocks = BooleanArray((side / 6) * (side / 6)) { rnd.nextBoolean() }
        families["noise"] = argbFrame { x, y ->
            blocks[(y / 6) * (side / 6) + (x / 6)]
        }
        for ((name, pixels) in families) {
            assertNull(
                "texture family $name must not decode",
                QrCodec.decodeFromPixels(pixels, side, side)
            )
        }
    }
}
