package com.tuxunqr.android

import com.google.zxing.BarcodeFormat
import com.google.zxing.common.BitMatrix
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.QrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/**
 * v1.0.143: the still-image multi-code pass behind the gallery
 * import picker — every code in one picture, with positions,
 * under the still chain's burden of proof for 1D codes (a 1D
 * hit must reappear under a resampled geometry, v1.0.101).
 */
class GalleryMultiImportTest {

    private val w = 1280
    private val h = 720

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    private fun blankImage(): IntArray = IntArray(w * h) { white }

    private fun blit(
        pixels: IntArray,
        matrix: BitMatrix,
        ox: Int,
        oy: Int,
        scale: Int = 1,
        ink: Int = black
    ) {
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y]) for (dy in 0 until scale) {
                for (dx in 0 until scale) {
                    val px = ox + x * scale + dx
                    val py = oy + y * scale + dy
                    if (px in 0 until w && py in 0 until h) {
                        pixels[py * w + px] = ink
                    }
                }
            }
        }
    }

    private fun fillRect(
        pixels: IntArray,
        ox: Int,
        oy: Int,
        rw: Int,
        rh: Int,
        ink: Int
    ) {
        for (py in oy until oy + rh) for (px in ox until ox + rw) {
            if (px in 0 until w && py in 0 until h) {
                pixels[py * w + px] = ink
            }
        }
    }

    private fun addNoise(pixels: IntArray, rnd: Random) {
        for (i in pixels.indices step 7) {
            val g = pixels[i] and 0xFF
            val v = (g + rnd.nextInt(-5, 6)).coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
    }

    private fun assertNear(expected: Float, actual: Float, tol: Float, what: String) {
        assertTrue(
            "$what: expected ~$expected, got $actual",
            abs(expected - actual) <= tol
        )
    }

    private fun threeCodePicture(): IntArray {
        val pixels = blankImage()
        val qrA = QrCodec.encodeQrMatrix("https://example.com/left", size = 200)
        val qrB = QrCodec.encodeQrMatrix("https://example.com/right", size = 200)
        val ean = QrCodec.encodeBarcodeMatrix(
            "6901234567892", BarcodeFormat.EAN_13, width = 480, height = 180
        )
        blit(pixels, qrA, 80, 80) // centre (180, 180)
        blit(pixels, qrB, 1000, 80) // centre (1100, 180)
        blit(pixels, ean, 400, 460) // centre (640, 550)
        addNoise(pixels, Random(5))
        return pixels
    }

    @Test
    fun threeCodesInOnePictureAllFoundWithPositions() {
        val codes = QrCodec.decodeMultipleFromPixels(threeCodePicture(), w, h)
        assertEquals(
            "expected 3 codes, got ${codes.map { it.text to it.format }}",
            3, codes.size
        )
        val byText = codes.associateBy { it.text }
        val a = byText.getValue("https://example.com/left")
        val b = byText.getValue("https://example.com/right")
        val ean = byText.getValue("6901234567892")
        assertEquals("QR_CODE", a.format)
        assertEquals("QR_CODE", b.format)
        assertEquals("EAN_13", ean.format)
        val (ax, ay) = FreezeGeometry.centerOf(a.points, w, h)
        assertNear(180f, ax, 40f, "left QR centre x")
        assertNear(180f, ay, 40f, "left QR centre y")
        val (bx, by) = FreezeGeometry.centerOf(b.points, w, h)
        assertNear(1100f, bx, 40f, "right QR centre x")
        assertNear(180f, by, 40f, "right QR centre y")
        val (ex, ey) = FreezeGeometry.centerOf(ean.points, w, h)
        assertNear(640f, ex, 60f, "EAN centre x")
        // 1D points sit on the decoded row, not the visual
        // centre: allow the full half-height in y.
        assertNear(550f, ey, 200f, "EAN centre y")
    }

    @Test
    fun singleCodePictureReturnsExactlyThatCode() {
        val pixels = blankImage()
        val qr = QrCodec.encodeQrMatrix("https://example.com/only", size = 240)
        blit(pixels, qr, 520, 240)
        addNoise(pixels, Random(5))
        val codes = QrCodec.decodeMultipleFromPixels(pixels, w, h)
        assertEquals(1, codes.size)
        assertEquals("https://example.com/only", codes[0].text)
        assertEquals("QR_CODE", codes[0].format)
        // Parity with the single-code still entry: same picture,
        // same code.
        val single = QrCodec.decodeFromPixels(pixels, w, h)
        assertEquals(codes[0].text, single?.text)
        assertEquals(codes[0].format, single?.format)
    }

    @Test
    fun invertedQrInMultiPictureIsFound() {
        val pixels = blankImage()
        val plain = QrCodec.encodeQrMatrix("https://example.com/plain", size = 200)
        blit(pixels, plain, 80, 80)
        // A white-on-black QR on its own black patch.
        fillRect(pixels, 520, 60, 240, 240, black)
        val inverted = QrCodec.encodeQrMatrix("https://example.com/inverted", size = 200)
        blit(pixels, inverted, 540, 80, ink = white)
        val codes = QrCodec.decodeMultipleFromPixels(pixels, w, h)
        val texts = codes.map { it.text }.toSet()
        assertTrue("plain missing: $texts", "https://example.com/plain" in texts)
        assertTrue("inverted missing: $texts", "https://example.com/inverted" in texts)
    }

    @Test
    fun sameCodeTwiceInOnePictureCollapsesToOne() {
        val pixels = blankImage()
        val qr = QrCodec.encodeQrMatrix("https://example.com/twins", size = 200)
        blit(pixels, qr, 80, 80)
        blit(pixels, qr, 1000, 80)
        val codes = QrCodec.decodeMultipleFromPixels(pixels, w, h)
        assertEquals(
            "twins must collapse, got ${codes.map { it.text }}",
            1, codes.size
        )
        assertEquals("https://example.com/twins", codes[0].text)
    }

    @Test
    fun plainStripesYieldNoOneDimensionalFake() {
        // Horizontal blind stripes: the classic 1D-bait texture.
        // Whatever the multi pass makes of them, no 1D format may
        // come out — the resample verification is the gate.
        val pixels = blankImage()
        for (py in 0 until h) {
            if ((py / 3) % 2 == 0) {
                for (px in 0 until w) pixels[py * w + px] = black
            }
        }
        val codes = QrCodec.decodeMultipleFromPixels(pixels, w, h)
        val oneDimensional = codes.filter {
            it.format in setOf(
                "EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128",
                "CODE_39", "CODE_93", "ITF", "CODABAR"
            )
        }
        assertTrue(
            "stripes faked 1D codes: ${oneDimensional.map { it.text to it.format }}",
            oneDimensional.isEmpty()
        )
    }

    @Test
    fun fitMappingLetterboxesWideAndTallImages() {
        // Wide image in a portrait container: scaled by width,
        // centred vertically.
        val (cx, cy) = FreezeGeometry.imageToContainerFit(
            640f, 360f, 1280, 720, 360f, 640f
        )
        assertNear(180f, cx, 0.01f, "wide centre x")
        assertNear(320f, cy, 0.01f, "wide centre y")
        val (ox, oy) = FreezeGeometry.imageToContainerFit(
            0f, 0f, 1280, 720, 360f, 640f
        )
        assertNear(0f, ox, 0.01f, "wide origin x")
        assertNear(218.75f, oy, 0.01f, "wide origin y")
        // Tall image in the same container: scaled by height
        // would overflow width, so width rules and it centres.
        val (tx, ty) = FreezeGeometry.imageToContainerFit(
            360f, 640f, 720, 1280, 360f, 640f
        )
        assertNear(180f, tx, 0.01f, "tall centre x")
        assertNear(320f, ty, 0.01f, "tall centre y")
        // Square image in a wide-short container: height rules.
        val (sx, sy) = FreezeGeometry.imageToContainerFit(
            50f, 50f, 100, 100, 400f, 200f
        )
        assertNear(200f, sx, 0.01f, "square centre x")
        assertNear(100f, sy, 0.01f, "square centre y")
    }
}
